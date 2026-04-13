package com.ibm.webmethods.is.statemgmt.cloudstreams;

import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

import com.wm.app.b2b.client.ServiceException;
import com.wm.data.IData;
import com.wm.data.IDataFactory;
import com.ibm.webmethods.is.statemgmt.JobCollectionManager;
import com.ibm.webmethods.is.statemgmt.JobCoordinator;
import com.softwareag.util.IDataMap;

public class AquirerForAllCSListeners extends JobCollectionManager<ListenerAquirer> {
	
	public AquirerForAllCSListeners(ProviderConnectionFactory<ListenerAquirer> connectionFactory, String instanceName) throws URISyntaxException, ServiceException {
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

			IData registeredProvidersList[] = new IDataMap(ListenerAquirer.invokeService(ListenerKeys.CS_CONNECTORS_PATH, ListenerKeys.CS_CONNECTORS_SVC, IDataFactory.create()))
					.getAsIDataArray(ListenerKeys.CS_CONNECTORS_RESULT);
			
			int i = 0;
			
			for (IData a: registeredProvidersList) {
										
				IDataMap map = new IDataMap(a);
				
				String id = (String) map.get(ListenerKeys.CS_CONNECTORS_RESULT_ID);
				String name = (String) map.get(ListenerKeys.CS_CONNECTORS_RESULT_NAME);
				boolean isEnabled = map.get(ListenerKeys.CS_CONNECTORS_RESULT_STATE).equals(ListenerKeys.CS_CONNECTORS_RESULT_STATE_ENABLED);

				if (isEnabled) {
					
					System.out.println("looking for listeners for " + id);

					IDataMap input = new IDataMap();
					input.put(ListenerKeys.CS_LISTENERS_LIST_INPUT, id);
					
					IData listeners[] = new IDataMap(ListenerAquirer.invokeService(ListenerKeys.CS_LISTENERS_PATH, ListenerKeys.CS_LISTENERS_LIST_SVC, input.getIData()))
							.getAsIDataArray(ListenerKeys.CS_LISTENERS_LIST_RESULT);
				
					for (IData l : listeners) {
						listenerJobs.add(new ListenerAquirer(i++, new IDataMap(l), name));
					}
				}
			}
			
			return listenerJobs;
		} catch (Exception e) {
			throw new ServiceException(e);
		}
	}
}
