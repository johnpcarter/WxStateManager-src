package com.ibm.webmethods.is.statemgmt.scheduler;

import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

import com.ibm.webmethods.is.statemgmt.JobCollectionManager;
import com.ibm.webmethods.is.statemgmt.JobCoordinator;
import com.softwareag.util.IDataMap;
import com.wm.app.b2b.client.ServiceException;
import com.wm.data.IData;
import com.wm.data.IDataFactory;

public class AquirerForAllSchedulers extends JobCollectionManager<SchedulerAquirer> {
	
	public AquirerForAllSchedulers(String terracottaServer, String instanceName)
			throws URISyntaxException, ServiceException {
		super(terracottaServer, instanceName);
		// TODO Auto-generated constructor stub
	}

	public String getRole() {
		return SchedulerKeys.ROLE;
	}
	
	protected JobCoordinator<SchedulerAquirer> aquire(SchedulerAquirer job) throws ServiceException {
		
		JobCoordinator<SchedulerAquirer> l = new JobCoordinator<SchedulerAquirer>(terracottaServer, job.getName(), instanceName, job);
		
		l.aquire();
	
		return l;
	}
	
	
	protected List<SchedulerAquirer> getWmJobs() throws ServiceException {
		
		try {
			ArrayList<SchedulerAquirer> scheduledJobs = new ArrayList<SchedulerAquirer>();

			IDataMap output  = new IDataMap(SchedulerAquirer.invokeService(SchedulerKeys.SVC_PATH, SchedulerKeys.LIST_SVC, IDataFactory.create()));
			
			IData tasks[] = output.getAsIDataArray(SchedulerKeys.SCHEDULER_LIST_TASKS);
			IData extTasks[] = output.getAsIDataArray(SchedulerKeys.SCHEDULER_LIST_EXTTASKS);
				
			int i = 0;
			
			if (tasks != null) {
				for (IData t : tasks) {
					scheduledJobs.add(new SchedulerAquirer(i++, new IDataMap(t)));
				}
			}
			
			if (extTasks != null) {	 
				for (IData t : extTasks) {
					scheduledJobs.add(new SchedulerAquirer(i++, new IDataMap(t)));
				}
			}
			
			return scheduledJobs;
		} catch (Exception e) {
			throw new ServiceException(e);
		}
	}
}
