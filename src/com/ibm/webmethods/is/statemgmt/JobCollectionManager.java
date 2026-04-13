package com.ibm.webmethods.is.statemgmt;

import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

import com.wm.app.b2b.client.ServiceException;
import com.wm.app.b2b.server.ServerAPI;
import com.wm.data.IData;

import com.ibm.webmethods.is.statemgmt.JobChecker.JobCheckerDelegate;

public abstract class JobCollectionManager<T extends com.ibm.webmethods.is.statemgmt.Aquirer> implements JobCheckerDelegate {
	
	public static abstract class ProviderConnectionFactory<T extends com.ibm.webmethods.is.statemgmt.Aquirer> {
		
		public enum ProviderType {
		    teraccottadb, redis, ignite;
		}
		
		protected ProviderType type;
		protected String[] addresses;
		
		
		public ProviderType getType() {
			return type;
		}
		
		public String getEndPointAddress() {
			return addresses[0];
		}

		public String[] getEndPointAddresses() {
			return addresses;
		}
		
		public abstract JobCoordinator<T> getJobCoordinator(String instanceName, T job) throws ServiceException;
	}
	
	protected ProviderConnectionFactory<T> factory;
	protected String instanceName;
	
	private List<JobCoordinator<T>> coordinators = new ArrayList<JobCoordinator<T>>();
	
	public JobCollectionManager(ProviderConnectionFactory<T> factory, String instanceName) throws URISyntaxException, ServiceException {
		
		this.factory = factory;
		this.instanceName = instanceName;
		
		collectJobs();
		
		JobChecker.instance.addJobDelegate(getRole(), this);
	}
	
	@Override
	public void finalize() {
		release();
	}
	
	public List<IData> getManagedJobs() {
		
		ArrayList<IData> out = new ArrayList<IData>();
		
		for (JobCoordinator<T> l : this.coordinators) {
			out.add(l.getAquirer().toIData());
		}
		
		return out;
	}
	
	public void release() {
		
		System.out.println("Releasing collection manager for " + this.getRole());

		for (JobCoordinator<T> c : this.coordinators) {
			try {
				c.release();
				c = null;
			} catch (ServiceException e) {
				ServerAPI.logError(e);
			}
		}
		
		this.coordinators.clear();
	}
		
	public void checkJobsStatus() {
		
		for (JobCoordinator<T> l : this.coordinators) {
			
			System.out.println("checking if job is still enabled " + this.instanceName + " for " + l.getId());

			l.verifyOwnership();
		}
		
		// check for any new schedulers that may have been added
		
		try {
			this.collectJobs();
		} catch (ServiceException e) {
			e.printStackTrace();
			ServerAPI.logError(e);
		}
	}
	
	private void collectJobs() throws ServiceException {
		
		List<T> jobs = getWmJobs();
		
		for (T job : jobs) {
						
			if ((job.getType().equalsIgnoreCase("repeat") || job.getType().equalsIgnoreCase("complex")) && notYetCollected(job.getId())) {
				
				try {
					System.out.println("Adding coordinator for " + this.instanceName + " and job " + job.getId());
				
					JobCoordinator<T> l = aquire(job);
				
					coordinators.add(l);
				} catch (Exception e) {
					e.printStackTrace();
					ServerAPI.logError(e);
				}
			}
		}
	}
	
	private boolean notYetCollected(String oid) {
		
		boolean found = false;
		for (JobCoordinator<T> l : this.coordinators) {
			if (l.getId().equals(oid)) {
				found = true;
				break;
			}
		}
		
		return !found;
	}
	
	public abstract String getRole();
	
	protected abstract JobCoordinator<T> aquire(T job) throws ServiceException;

	protected abstract List<T> getWmJobs() throws ServiceException;
}
