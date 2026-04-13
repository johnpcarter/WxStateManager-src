package com.ibm.webmethods.is.statemgmt;

import com.wm.app.b2b.client.ServiceException;
import com.wm.app.b2b.server.ServerAPI;

public abstract class JobCoordinator<T extends com.ibm.webmethods.is.statemgmt.Aquirer> {

	protected String instanceName;
	protected String taskName;
	protected T aquirer;
	
	protected JobCoordinator(String instanceName, T aquirer) {
		this.instanceName = instanceName;
		this.aquirer = aquirer;
		this.taskName = aquirer.getName();
	}
	
	public String getId() {
		return this.aquirer.getId();
	}

	public T getAquirer() {
		return this.aquirer;
	}
	
	@Override
	public void finalize() {
		try {
			System.out.println("Release Job Coordinator for " + this.getId());
			
			this.release();
		} catch (ServiceException e) {
			e.printStackTrace();
			ServerAPI.logError(e);
		}	
	}	
	
	public boolean verifyOwnership() {
		
		boolean isOwner = aquirer.isOwner();
		boolean isEnabledNow = aquirer.recheckSourceForIsEnabled();
		
		boolean didChange = false;
		
		if (isEnabledNow && !isOwner) {
			// not allowed, must disable
			
			System.out.println("!!!!!!!!!!!!!!!!!!!!!!!!! is enabled but must disable as we are not the owner "  + this.taskName + "' instance " + this.instanceName);

			aquirer.disable();
			
			didChange = true;
		} else if (!isEnabledNow && isOwner) {
			// pod has suspended the job, we need to release ownership so that another pod can take over
			
			System.out.println("!!!!!!!!!!!!!!!!!! is disabled and we were owner, must release ownership so another pod can take over" + this.taskName + "' instance " + this.instanceName);

			releaseRole();
			didChange = true;
		}
		
		return didChange;
	}
	
	public abstract boolean aquire() throws ServiceException;

	public abstract void release() throws ServiceException;

	public abstract boolean releaseRole();

}