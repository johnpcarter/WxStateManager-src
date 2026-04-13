package com.ibm.webmethods.is.statemgmt.cloudstreams;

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
	private String type;
	private boolean isEnabled = false;
	
	private boolean isOwner = false;
	
	ListenerAquirer(int seq, IDataMap idata, String type) {

		this.id = idata.getAsString(ListenerKeys.CS_LISTENERS_LIST_RESULT_NAME);
		this.name = this.id + "_" + seq;
		this.type = type;
		this.isEnabled = this.queryCurrentListenerState();
		
		System.out.println("got cs listener " + id + ", " + this.isEnabled);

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
	
	@Override 
	public boolean recheckSourceForIsEnabled() {
		
		boolean isEnabled = false;
		
		this.isEnabled = this.queryCurrentListenerState();
			
		if (!isEnabled && this.isOwner) {
			this.isOwner = false;
		}
		
		return isEnabled;
	}
	
	private boolean queryCurrentListenerState() {
		
		boolean isEnabled = false;
		
		IDataMap input = new IDataMap();
		input.put(ListenerKeys.CS_LISTENERS_LIST_INPUT, this.id);
		
		try {
			isEnabled = new IDataMap(ListenerAquirer.invokeService(ListenerKeys.CS_LISTENERS_PATH, ListenerKeys.CS_LISTENER_QUERY_SVC, input.getIData()))
					.getAsString(ListenerKeys.CS_LISTENER_QUERY_SVC_RESULT).equals(ListenerKeys.CS_LISTENER_QUERY_SVC_RESULT_ENABLED);
		} catch (Exception e) {
			ServerAPI.logError(e);
		}
		
		return isEnabled;
	}

	@Override
	public Boolean enable() {
		
		IDataMap map = new IDataMap();
		
		map.put(ListenerKeys.CS_LISTENER_ENABLE_SVC_INPUT, this.id);
			
		try{
			IData result = invokeService(ListenerKeys.CS_LISTENER_PATH, ListenerKeys.CS_LISTENER_ENABLE_SVC, map.getIData());
			
			if (new IDataMap(result).getAsString(ListenerKeys.CS_LISTENER_SVC_RESULT).equals("")) {
				
				this.isEnabled = true;
				this.isOwner = true;
				
				System.out.println("********* has been enabled: " + id);
			} else {
				// TODO: failed
				
				return false;
			}
			

		} catch( Exception e){
			ServerAPI.logError(e);
			return false;
		}

		return true;
	}

	@Override
	public void disable() {
		
		IDataMap map = new IDataMap();
		
		map.put(ListenerKeys.CS_LISTENER_ENABLE_SVC_INPUT, this.id);
			
		try{
			IData result = invokeService(ListenerKeys.CS_LISTENER_PATH, ListenerKeys.CS_LISTENER_DISABLE_SVC, map.getIData());
			
			if (new IDataMap(result).getAsString(ListenerKeys.CS_LISTENER_SVC_RESULT).equals("")) {
				
				this.isEnabled = true;
				this.isOwner = true;
				
				System.out.println("********* has been enabled: " + id);
			} else {
				// TODO: failed
				
			}
			

		} catch( Exception e){
			ServerAPI.logError(e);
		}
	}
	
	@Override
	public IData toIData() {
		IDataMap props = new IDataMap();

		props.put("name", this.id);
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
}
