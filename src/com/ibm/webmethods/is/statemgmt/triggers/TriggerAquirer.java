package com.ibm.webmethods.is.statemgmt.triggers;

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
import com.wm.data.IDataFactory;
import com.wm.app.b2b.server.UnknownServiceException;

public class TriggerAquirer implements Aquirer {

	private String id;
	private String name;
	private String type;
	private boolean isEnabled = false;
	
	private boolean isOwner = false;
	
	TriggerAquirer(int seq, IDataMap idata) {
		
		String name = (String) idata.get(TriggerKeys.LIST_JMS_SVC_NAME);
		
		if (name == null) {
			name = (String) idata.get(TriggerKeys.LIST_UM_SVC_NAME);
		}
		this.id = name;
		this.name = this.id + "_" + seq;
		this.type = (String) idata.get(TriggerKeys.LIST_JMS_SVC_TYPE);
		
		if (type == null) {
			this.type = "wm";
			this.isEnabled = (boolean) idata.getAsIDataMap(TriggerKeys.LIST_UM_SVC_TRIGGER).get(TriggerKeys.LIST_UM_SVC_TRIGGER_STATE).equals(TriggerKeys.LIST_UM_SVC_TRIGGER_STATE_VALUE);

		} else {
			// JMS
			this.isEnabled = (boolean) idata.getAsIDataMap(TriggerKeys.LIST_JMS_SVC_TRIGGER).get(TriggerKeys.LIST_JMS_SVC_TRIGGER_STATUS);
		}
	}
	
	@Override
	public String getId() {
		return id;
	}
	
	@Override
	public String getRole() {
		return TriggerKeys.ROLE;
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
		IDataMap found = findTriggerJob();
		
		if (found != null) {
			if (type.equals("wm")) {
				this.isEnabled = (boolean) found.getAsIDataMap(TriggerKeys.LIST_UM_SVC_TRIGGER).get(TriggerKeys.LIST_UM_SVC_TRIGGER_STATE).equals(TriggerKeys.LIST_UM_SVC_TRIGGER_STATE_VALUE);

			} else {
				this.isEnabled = (boolean) found.getAsIDataMap(TriggerKeys.LIST_JMS_SVC_TRIGGER).get(TriggerKeys.LIST_JMS_SVC_TRIGGER_STATUS);
			}
			
			if (!isEnabled && this.isOwner) {
				this.isOwner = false;
			}
		}
		
		return isEnabled;
	}
	
	@Override
	public Boolean enable() {
		
		IDataMap map = new IDataMap();
		String[] values = {this.id};
		map.put(TriggerKeys.INPUT_SVC, values );
	
		try{
			if (this.type.equals(TriggerKeys.LIST_SVC_TYPE_JMS)) {
				invokeService(TriggerKeys.SVC_PATH, TriggerKeys.ENABLE_JMS_SVC, map.getIData());
			} else if (this.type.equals("wm")) {
				invokeService(TriggerKeys.SVC_PATH, TriggerKeys.ENABLE_UM_SVC, map.getIData());
			} else {
				invokeService(TriggerKeys.SVC_PATH, TriggerKeys.ENABLE_EVENT_SVC, map.getIData());
			}			
			
			this.isEnabled = true;
			this.isOwner = true;
			
			System.out.println("********* has been enabled: " + id);

		}catch( Exception e){
			ServerAPI.logError(e);
			return false;
		}

		return true;
	}

	@Override
	public void disable() {
		
		IDataMap map = new IDataMap();
		String[] values = {this.id};
		map.put(TriggerKeys.INPUT_SVC, values );
	
		try{			
			if (this.type.equals(TriggerKeys.LIST_SVC_TYPE_JMS)) {
				invokeService(TriggerKeys.SVC_PATH, TriggerKeys.SUSPEND_JMS_SVC, map.getIData());
			} else if (this.type.equals("wm")) {
				invokeService(TriggerKeys.SVC_PATH, TriggerKeys.SUSPEND_UM_SVC, map.getIData());
			} else {
				invokeService(TriggerKeys.SVC_PATH, TriggerKeys.SUSPEND_EVENT_SVC, map.getIData());
			}
			
			this.isEnabled = false;
			this.isOwner = false;
			
			System.out.println("********* has been disabled: " + id);

		}catch( Exception e){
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

    		 setInvokeStateFor(UserManager.getUser(TriggerKeys.EXEC_USER));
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
    		session = new Session(TriggerKeys.ROLE);
    	
    	InvokeState state = InvokeState.getCurrentState();
    	if (state == null)
    	{
    		state = new InvokeState();
    		InvokeState.setCurrentState(state);
    	}
    	
		state.setSession(session);
		InvokeState.setCurrentUser(user);
    }
	
	private IDataMap findTriggerJob() {
		
		IDataMap found = null;

		try{
			IData[] triggers = null;
			
			if (this.type == "wm") {
				triggers = new IDataMap(invokeService(TriggerKeys.SVC_PATH, TriggerKeys.LIST_SVC, IDataFactory.create())).getAsIDataArray(TriggerKeys.LIST_JMS_SVC_RESULT);
			} else {
				triggers = new IDataMap(TriggerAquirer.invokeService(TriggerKeys.LIST_UM_PATH, TriggerKeys.LIST_SVC, IDataFactory.create())).getAsIDataArray(TriggerKeys.LIST_UM_SVC_RESULT);
			}
			
			for (IData t : triggers) {
				found = new IDataMap(t);
				
				String name = (String) found.get(TriggerKeys.LIST_JMS_SVC_NAME);
				
				if (name == null) {
					name = (String) found.get(TriggerKeys.LIST_UM_SVC_NAME);
				}
				
				if (name.equals(this.id)) {
					break;
				} else {
					found = null;
				}
			}			
		}catch( Exception e){
			ServerAPI.logError(e);
		}
		
		return found;
	}
}
