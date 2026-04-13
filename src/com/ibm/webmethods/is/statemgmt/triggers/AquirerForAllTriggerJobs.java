package com.ibm.webmethods.is.statemgmt.triggers;

import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

import com.wm.app.b2b.client.ServiceException;
import com.wm.data.IData;
import com.wm.data.IDataFactory;
import com.ibm.webmethods.is.statemgmt.JobCollectionManager;
import com.ibm.webmethods.is.statemgmt.JobCoordinator;
import com.softwareag.util.IDataMap;

public class AquirerForAllTriggerJobs  extends JobCollectionManager<TriggerAquirer> {
	
	public AquirerForAllTriggerJobs(ProviderConnectionFactory<TriggerAquirer> connectionFactory, String instanceName) throws URISyntaxException, ServiceException {
		super(connectionFactory, instanceName);
	}
		
	public String getRole() {
		return TriggerKeys.ROLE;
	}

	@Override
	protected JobCoordinator<TriggerAquirer> aquire(TriggerAquirer job) throws ServiceException {
		
		JobCoordinator<TriggerAquirer> l = this.factory.getJobCoordinator(instanceName, job);			
		
		l.aquire();
	
		return l;
	}

	@Override
	protected List<TriggerAquirer> getWmJobs() throws ServiceException {
		
		try {
			ArrayList<TriggerAquirer> triggerJobs = new ArrayList<TriggerAquirer>();

			IData jmsTriggers[] = new IDataMap(TriggerAquirer.invokeService(TriggerKeys.LIST_JMS_PATH, TriggerKeys.LIST_SVC, IDataFactory.create()))
					.getAsIDataArray(TriggerKeys.LIST_JMS_SVC_RESULT);
			
			IData umTriggers[] = new IDataMap(TriggerAquirer.invokeService(TriggerKeys.LIST_UM_PATH, TriggerKeys.LIST_SVC, IDataFactory.create()))
					.getAsIDataArray(TriggerKeys.LIST_UM_SVC_RESULT);
			
				
			int i = 0;
			
			if (triggerJobs != null) {
				for (IData t : jmsTriggers) {
					triggerJobs.add(new TriggerAquirer(i++, new IDataMap(t)));
				}
			}
			
			if (umTriggers != null) {	 
				for (IData t : umTriggers) {
					triggerJobs.add(new TriggerAquirer(i++, new IDataMap(t)));
				}
			}
			
			return triggerJobs;
		} catch (Exception e) {
			throw new ServiceException(e);
		}
	}
}
