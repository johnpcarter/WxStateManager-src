package com.ibm.webmethods.is.statemgmt.triggers;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

import com.ibm.webmethods.is.statemgmt.JobChecker.JobCheckerDelegate;
import com.ibm.webmethods.is.statemgmt.scheduler.SchedulerAquirer;
import com.wm.app.b2b.client.ServiceException;
import com.ibm.webmethods.is.statemgmt.JobCollectionManager;
import com.ibm.webmethods.is.statemgmt.JobCoordinator;

public class AquirerForAllTriggerJobs  extends JobCollectionManager<SchedulerAquirer> {
	
	public AquirerForAllTriggerJobs(String terracottaServer, String instanceName) throws URISyntaxException, ServiceException {
		super(terracottaServer, instanceName);
	}

	private URI terracottaServer;
	private String instanceName;
	
	private List<JobCoordinator<TriggerAquirer>> coordinators = new ArrayList<JobCoordinator<TriggerAquirer>>();
	
	public String getRole() {
		return TriggerKeys.ROLE;
	}

	@Override
	protected JobCoordinator<SchedulerAquirer> aquire(SchedulerAquirer job) throws ServiceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	protected List<SchedulerAquirer> getWmJobs() throws ServiceException {
		// TODO Auto-generated method stub
		return null;
	}
}
