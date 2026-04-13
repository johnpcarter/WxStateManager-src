package com.ibm.webmethods.is.statemgmt.connectors;

import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

import com.wm.app.b2b.client.ServiceException;
import com.wm.data.IData;
import com.wm.data.IDataFactory;
import com.ibm.webmethods.is.statemgmt.JobCollectionManager;
import com.ibm.webmethods.is.statemgmt.JobCoordinator;
import com.softwareag.util.IDataMap;

public class AquirerForAllARTListeners extends JobCollectionManager<ListenerAquirer> {
	
	public AquirerForAllARTListeners(ProviderConnectionFactory<ListenerAquirer> connectionFactory, String instanceName) throws URISyntaxException, ServiceException {
		super(connectionFactory, instanceName);
	}
		
	public String getRole() {
		return ListenerKeys.ROLE;
	}

	@Override
	protected JobCoordinator<ListenerAquirer> aquire(ListenerAquirer job) throws ServiceException {
		
		JobCoordinator<ListenerAquirer> l = this.factory.getJobCoordinator(instanceName, job);			
		
		l.aquire();
	
		return l;
	}

	@Override
	protected List<ListenerAquirer> getWmJobs() throws ServiceException {
		
		try {
			ArrayList<ListenerAquirer> listenerJobs = new ArrayList<ListenerAquirer>();

			IData registeredAdapterList[] = new IDataMap(ListenerAquirer.invokeService(ListenerKeys.ART_PATH, ListenerKeys.GET_ADAPTER_TYPES, IDataFactory.create()))
					.getAsIDataArray(ListenerKeys.ADAPTER_TYPES_RESULT);
			
			int i = 0;
			
			for (IData a: registeredAdapterList) {
								
				String adapterType = (String) new IDataMap(a).get(ListenerKeys.ADAPTER_TYPES_RESULT_NAME);
				
				IDataMap input = new IDataMap();
				input.put(ListenerKeys.ADAPTER_TYPES_RESULT_NAME, adapterType);
				
				System.out.println("Checking for polling notifications for " + adapterType);
				
				IData listeners[] = new IDataMap(ListenerAquirer.invokeService(ListenerKeys.ADAPTER_NOTIFICATIONS_PATH, ListenerKeys.ADAPTER_NOTIFICATIONS_POLLING_LIST, input.getIData())).getAsIDataArray(ListenerKeys.ADAPTER_NOTIFICATIONS_LIST_RESULTS);
			
				if (listeners != null) {
					for (IData l : listeners) {
												
						listenerJobs.add(new ListenerAquirer(i++, new IDataMap(l), "poller", adapterType));
					}
				}
				
				System.out.println("Checking for notifications for " + adapterType);

				listeners = new IDataMap(ListenerAquirer.invokeService(ListenerKeys.ADAPTER_NOTIFICATIONS_PATH, ListenerKeys.ADAPTER_NOTIFICATIONS_NOTIFICATIONS_LIST, input.getIData())).getAsIDataArray(ListenerKeys.ADAPTER_NOTIFICATIONS_LIST_RESULTS);
				
				if (listeners != null) {
					for (IData l : listeners) {
						listenerJobs.add(new ListenerAquirer(i++, new IDataMap(l), "notification", adapterType));
					}
				}
				
				listeners = new IDataMap(ListenerAquirer.invokeService(ListenerKeys.ADAPTER_LISTENERS_PATH, ListenerKeys.ADAPTER_LISTENERS_LIST, input.getIData())).getAsIDataArray(ListenerKeys.ADAPTER_LISTENERS_LIST_RESULT);
				
				System.out.println("Checking for listeners for " + adapterType);

				if (listeners != null) {
					for (IData l : listeners) {
						listenerJobs.add(new ListenerAquirer(i++, new IDataMap(l), "listener", adapterType));
					}
				}
			}
			
			return listenerJobs;
		} catch (Exception e) {
			throw new ServiceException(e);
		}
	}
}
