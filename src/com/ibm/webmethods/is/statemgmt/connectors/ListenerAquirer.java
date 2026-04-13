package com.ibm.webmethods.is.statemgmt.connectors;

import com.ibm.webmethods.is.statemgmt.Aquirer;

import com.softwareag.util.IDataMap;
import com.wm.app.b2b.server.ISRuntimeException;
import com.wm.app.b2b.server.InvokeState;
import com.wm.app.b2b.server.ServerAPI;
import com.wm.app.b2b.server.Service;
import com.wm.app.b2b.server.ServiceException;
import com.wm.app.b2b.server.Session;
import com.wm.app.b2b.server.User;
import com.wm.app.b2b.server.UserManager;
import com.wm.data.IData;
import com.wm.app.b2b.server.UnknownServiceException;

public class ListenerAquirer implements Aquirer {

	private String id;
	private String name;
	private String packageName;
	private String adapterType;
	
	private String type;
	private boolean isEnabled = false;
	
	private boolean isOwner = false;
	
	ListenerAquirer(int seq, IDataMap idata, String type, String adapterType) {

		String name = idata.getAsString(ListenerKeys.ADAPTER_LISTENER_NAME);
		this.type = type;
		this.packageName = idata.getAsString(ListenerKeys.ADAPTER_LISTENER_PACKAGE);
		this.adapterType = adapterType;
		
		if (name == null) {
			name = idata.getAsString(ListenerKeys.ADAPTER_LISTENER_NAME_ALT);
		}
		
		this.isEnabled = this.queryCurrentListenerState();
		
		this.id = name;
		this.name = this.id + "_" + seq;
		
		System.out.println("got listener " + id + " of type " + adapterType);
	}
	
	@Override
	public String getId() {
		return id;
	}
	
	@Override
	public String getRole() {
		return ListenerKeys.ROLE;
	}
	
	@Override
	public String getName() {
		return name;
	}

	@Override
	public String getType() {
		return type;
	}
	
	@Override
	public boolean isOwner() {
		return isOwner;
	}
	
	@Override
	public boolean isEnabled() {
		return isEnabled;
	}
	
	public String getPackage() {
		return this.packageName;
	}
	
	public String getAdapterType() {
		return adapterType;
	}
	
	@Override 
	public boolean recheckSourceForIsEnabled() {
		
		boolean isEnabled = false;
		
		this.isEnabled = this.queryCurrentListenerState();
			
		if (!isEnabled && this.isOwner) {
			this.isOwner = false;
		}
		
		return isEnabled;
	}
	
	@Override
	public Boolean enable() {
		
		if (this.type.equals("listener")) {
			return this.enableListener();
		} else {
			return this.enableNotification();
		}
	}

	@Override
	public void disable() {
		
		if (this.type.equals("listener")) {
			this.disableListener();
		} else {
			this.disableNotification();
		}
	}
	
	protected Boolean enableNotification() {
		
		IDataMap map = new IDataMap();
		
		map.put(ListenerKeys.ADAPTER_NOTIFICATION_INPUT, this.id);
	
		try{
			if (this.type.equals("polling"))
				invokeService(ListenerKeys.ADAPTER_NOTIFICATIONS_PATH, ListenerKeys.ADAPTER_ENABLE_POLLING_SVC, map.getIData());
			else
				invokeService(ListenerKeys.ADAPTER_NOTIFICATIONS_PATH, ListenerKeys.ADAPTER_ENABLE_NOTIFICATION_SVC, map.getIData());

			this.isEnabled = true;
			this.isOwner = true;
			
			System.out.println("********* has been enabled: " + id);

		} catch( Exception e){
			ServerAPI.logError(e);
			return false;
		}

		return true;
	}
	
	protected Boolean disableNotification() {
		
		IDataMap map = new IDataMap();
		
		map.put(ListenerKeys.ADAPTER_NOTIFICATION_INPUT, this.id);
	
		try{
			if (this.type.equals("polling"))
				invokeService(ListenerKeys.ADAPTER_NOTIFICATIONS_PATH, ListenerKeys.ADAPTER_DISABLE_POLLING_SVC, map.getIData());
			else
				invokeService(ListenerKeys.ADAPTER_NOTIFICATIONS_PATH, ListenerKeys.ADAPTER_DISABLE_NOTIFICATION_SVC, map.getIData());

			this.isEnabled = false;
			this.isOwner = false;
			
			System.out.println("********* has been disabled: " + id);

		} catch( Exception e){
			ServerAPI.logError(e);
			return false;
		}

		return true;
	}
	
	protected Boolean enableListener() {
		
		IDataMap map = new IDataMap();
		
		map.put(ListenerKeys.ADAPTER_NOTIFICATION_INPUT, this.id);
	
		try{
			invokeService(ListenerKeys.ADAPTER_NOTIFICATIONS_PATH, ListenerKeys.ADAPTER_ENABLE_NOTIFICATION_SVC, map.getIData());

			this.isEnabled = true;
			this.isOwner = true;
			
			System.out.println("********* has been enabled: " + id);

		} catch( Exception e){
			ServerAPI.logError(e);
			return false;
		}

		return true;
	}
	
	protected Boolean disableListener() {
		
		IDataMap map = new IDataMap();
		
		map.put(ListenerKeys.ADAPTER_NOTIFICATION_INPUT, this.id);
	
		try{
			
			invokeService(ListenerKeys.ADAPTER_NOTIFICATIONS_PATH, ListenerKeys.ADAPTER_DISABLE_NOTIFICATION_SVC, map.getIData());

			this.isEnabled = false;
			this.isOwner = false;
			
			System.out.println("********* has been disabled: " + id);

		} catch( Exception e){
			ServerAPI.logError(e);
			return false;
		}

		return true;
	}
	
	@Override
	public IData toIData() {
		IDataMap props = new IDataMap();

		props.put("name", this.id);
		props.put("package", this.packageName);
		props.put("type", this.type);
		props.put("isOwner", this.isOwner);
		props.put("isEnabled", this.isEnabled);
		
		return props.getIData();
	}
	
	protected static IData invokeService(String ns, String svc, IData input) throws UnknownServiceException, ServiceException 
    {
    	 try 
         {
 // Bug in wm, means that if we try to invoke services outside of service-pool we get a null pointer
 // exception. Following if fixes the problem by ensuring we have session and user assigned.

    		 setInvokeStateFor(UserManager.getUser(ListenerKeys.EXEC_USER));
    		 return Service.doInvoke(ns, svc, input);
         }  catch(RuntimeException e) {
    		 throw new ISRuntimeException(e);	// make sure adapter based runtime exceptions are propagated without wrapping
    	 } catch (Exception e) {
             throw new ServiceException(e);	// some other type of service occurred
         }
    }   
	
	protected static void setInvokeStateFor(User user)
    {
    	Session session = Service.getSession();
    	
    	if (session == null)
    		session = new Session(ListenerKeys.ROLE);
    	
    	InvokeState state = InvokeState.getCurrentState();
    	if (state == null)
    	{
    		state = new InvokeState();
    		InvokeState.setCurrentState(state);
    	}
    	
		state.setSession(session);
		InvokeState.setCurrentUser(user);
    }
	
	private boolean queryCurrentListenerState() {
		
		boolean enabled = false;
		 
		try {
						
			if (this.type.equals("listener")) {
				
				IDataMap input = new IDataMap();
				input.put(ListenerKeys.ADAPTER_LISTENER_INPUT, this.id);
			
				enabled = new IDataMap(invokeService(ListenerKeys.ADAPTER_LISTENERS_PATH, ListenerKeys.ADAPTER_LISTENER_STATE_QUERY_SVC, input.getIData()))
					.getAsString(ListenerKeys.ADAPTER_NOTIFICATIONS_LISTENER_STATE_QUERY_RESULT).equals(ListenerKeys.ADAPTER_NOTIFICATIONS_NOTIFICATION_STATE_QUERY_RESULT_ENABLED);

				
			} else {
				
				IDataMap input = new IDataMap();
				input.put(ListenerKeys.ADAPTER_NOTIFICATION_INPUT, this.id);
			
				IDataMap response = null;
				
				if (this.type.equals("polling")) {
					
					response = new IDataMap(invokeService(ListenerKeys.ADAPTER_NOTIFICATIONS_PATH, ListenerKeys.ADAPTER_NOTIFICATIONS_POLLING_STATE_QUERY_SVC, input.getIData()));
							
				} else {
					response = new IDataMap(invokeService(ListenerKeys.ADAPTER_NOTIFICATIONS_PATH, ListenerKeys.ADAPTER_NOTIFICATIONS_NOTIFICATION_STATE_QUERY_SVC, input.getIData()));		
				}
				
				enabled = response.getAsString(ListenerKeys.ADAPTER_NOTIFICATIONS_NOTIFICATION_STATE_QUERY_RESULT).equals(ListenerKeys.ADAPTER_NOTIFICATIONS_NOTIFICATION_STATE_QUERY_RESULT_ENABLED);

			}		
		}catch( Exception e){
			ServerAPI.logError(e);
		}
		
		return enabled;
	}
}
