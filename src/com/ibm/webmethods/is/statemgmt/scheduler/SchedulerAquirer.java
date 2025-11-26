package com.ibm.webmethods.is.statemgmt.scheduler;

import java.util.Map;

import com.ibm.webmethods.is.statemgmt.JobCoordinator.Aquirer;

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

public class SchedulerAquirer implements Aquirer {

	private String id;
	private String name;
	private String type;
	private boolean isComplexType;
	private boolean isEnabled;
	
	private boolean isOwner = false;
	
	SchedulerAquirer(int seq, Map<String, Object> idata) {
		
		this.name = (String) idata.get(SchedulerKeys.SCHEDULER_NAME) + "_" + seq;
		this.id = (String) idata.get(SchedulerKeys.SCHEDULER_ID);
		this.type = (String) idata.get(SchedulerKeys.SCHEDULER_TYPE);
		this.isEnabled = idata.get(SchedulerKeys.SCHEDULER_ISENABLED).equals(SchedulerKeys.SCHEDULER_ISENABLED_TRUE);
		this.isComplexType = this.type.equals(SchedulerKeys.SCHEDULER_COMPLEX_TYPE) ? true : false;		
	}
	
	@Override
	public String getId() {
		return id;
	}
	
	@Override
	public String getName() {
		return name;
	}
	
	@Override
	public String getRole() {
		return SchedulerKeys.ROLE;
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
		
		Map<String, Object> found = findScheduledJob();
		
		if (found != null) {
			isEnabled = found.get(SchedulerKeys.SCHEDULER_ISENABLED).equals(SchedulerKeys.SCHEDULER_ISENABLED_TRUE);
		
			if (!isEnabled && this.isOwner) {
				System.out.println("********* has been disabled, so we must flag isOwner to false");
				this.isOwner = false;
			}
		}
				
		return isEnabled;
	}
	
	@Override
	public Boolean enable() {
		
		IDataMap map = new IDataMap();
		map.put(SchedulerKeys.SCHEDULER_ID, this.id);
	
		try{
			invokeService(SchedulerKeys.SVC_PATH, SchedulerKeys.ENABLE_SVC, map.getIData());
			
			System.out.println("********* has been enabled: " + id);

			this.isEnabled = true;
			this.isOwner = true;
		}catch( Exception e){
			ServerAPI.logError(e);
			return false;
		}

		return true;
	}

	@Override
	public void disable() {
		
		IDataMap map = new IDataMap();
		map.put(SchedulerKeys.SCHEDULER_ID, this.id);
	
		try{
			this.isEnabled = false;
			this.isOwner = false;
			invokeService(SchedulerKeys.SVC_PATH, SchedulerKeys.SUSPEND_SVC, map.getIData());
			
			System.out.println("********* has been disabled: " + id);

		}catch( Exception e){
			ServerAPI.logError(e);
		}
	}
	
	@Override
	public IData toIData() {
		IDataMap props = new IDataMap();

		props.put(SchedulerKeys.SCHEDULER_ID, this.id);
		props.put(SchedulerKeys.SCHEDULER_NAME, this.name);
		props.put(SchedulerKeys.SCHEDULER_TYPE, this.isComplexType ? SchedulerKeys.SCHEDULER_COMPLEX_TYPE : SchedulerKeys.SCHEDULER_REPEAT_TYPE);
		props.put("isOwner", this.isOwner);
		props.put(SchedulerKeys.SCHEDULER_ISENABLED, this.isEnabled);
		
		return props.getIData();
	}
	
	protected static IData invokeService(String ns, String svc, IData input) throws UnknownServiceException, ServiceException 
    {
    	 try 
         {
 // Bug in wm, means that if we try to invoke services outside of service-pool we get a null pointer
 // exception. Following if fixes the problem by ensuring we have session and user assigned.

    		 setInvokeStateFor(UserManager.getUser(SchedulerKeys.EXEC_USER));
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
    		session = new Session(SchedulerKeys.ROLE);
    	
    	InvokeState state = InvokeState.getCurrentState();
    	if (state == null)
    	{
    		state = new InvokeState();
    		InvokeState.setCurrentState(state);
    	}
    	
		state.setSession(session);
		InvokeState.setCurrentUser(user);
    }
	
	private Map<String, Object> findScheduledJob() {
		
		Map<String, Object> found = null;

		try{
			Map<String, Object> results = new IDataMap(invokeService(SchedulerKeys.SVC_PATH, SchedulerKeys.LIST_SVC, IDataFactory.create()));
			
			IData[] tasks = null;
			
			if (isComplexType) {
				tasks = (IData[]) results.get(SchedulerKeys.SCHEDULER_LIST_EXTTASKS);
			} else {
				tasks = (IData[]) results.get(SchedulerKeys.SCHEDULER_LIST_TASKS);
			}
			
			
			for (IData t : tasks) {
				found = new IDataMap(t);
				
				if (found.get(SchedulerKeys.SCHEDULER_ID).equals(this.id)) {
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
