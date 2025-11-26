package com.ibm.webmethods.is.statemgmt;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.terracottatech.store.coordination.ClusteredCoordinator;
import com.terracottatech.store.coordination.Listener;
import com.terracottatech.store.coordination.Coordinator;
import com.terracottatech.store.coordination.Role;
import com.terracottatech.store.coordination.RoleViolationException;

import com.wm.app.b2b.client.ServiceException;
import com.wm.app.b2b.server.ServerAPI;
import com.wm.data.IData;

public class JobCoordinator<T extends com.ibm.webmethods.is.statemgmt.JobCoordinator.Aquirer> {
	
	public interface Aquirer {
		public String getId();
		public String getName();
		public String getType();
		public String getRole();
		public boolean isOwner();
		public boolean isEnabled();
		public boolean recheckSourceForIsEnabled();
		public Boolean enable();
		public void disable();
		public IData toIData();
	}
	
	private URI terracottaServer;
	private String group;
	private String instanceName;
	private T aquirer;
	private Listener listener;
	private Role role;
	private Coordinator coordinator;
	
	public JobCoordinator(URI terracottaServer, String group, String instanceName, T  aquirer) {
	
		this.terracottaServer = terracottaServer;
		this.group = group;
		this.instanceName = instanceName;
		this.aquirer = aquirer;
	}
	
	public String getId() {
		
		return this.aquirer.getId();
	}

	public boolean aquire() throws ServiceException {
		
		//URI clusterUri = URI.create("terracotta://localhost:9410");

		// Create an executor for handling reconnection tasks
		ExecutorService executor = Executors.newFixedThreadPool(1, Thread::new);

		try {
		  // Create a coordinator listener to receive notifications
		  listener = new Listener() {
			  
			  public void roleAcquiredBy(String role, String name) {
				  
				  if (!name.equals(instanceName)) {
					  System.out.println("role acquired by someone else, must release " + role + ", " + name);
					  
					  releaseRole();
				  }
			  }
			  
			  public void roleRelinquishedBy(String role, String name) {
				  
				  if (!name.equals(instanceName)) {
						 System.out.println("role relinquished by someone else, need to try and aquire " + role + ", " + name);

					  tryToAquireRole(coordinator);
				  }
			  }
		  };

		  System.out.println("Connecting to " + terracottaServer + " for " + group + " and instance " + instanceName);
		  
		  coordinator = ClusteredCoordinator.coordinator(terracottaServer, group, instanceName, executor)
			      .withListener(listener)
			      .withConnectionTimeout(2500, TimeUnit.MILLISECONDS)
			      .build();
		  
		 System.out.println("connection established!");
		 
		 tryToAquireRole(coordinator);
		  
		} catch (Exception e) {
			e.printStackTrace();
			throw new ServiceException(e);
		}
		
		return role != null;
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
	
	public void release() throws ServiceException {
	
		try {
			
			System.out.println("releasing ownership for '" + this.group + "' instance " + this.instanceName);

			this.releaseRole();
			
			System.out.println("leaving coordination group '" + this.group + "' instance " + this.instanceName);

			if (this.coordinator != null)
				coordinator.close();
		} catch (IOException e) {
			throw new ServiceException(e);
		}
	}
	
	public boolean releaseRole() {
		
		if (role != null) {
			System.out.println("releasing ownership in coordination group '" + this.group + "' instance " + this.instanceName);

			role.close();
			
			return true;
		} else {
			return false;
		}	
	}

	public boolean verifyOwnership() {
	
		boolean isOwner = aquirer.isOwner();
		boolean isEnabledNow = aquirer.recheckSourceForIsEnabled();
		
		boolean didChange = false;
		
		if (isEnabledNow && !isOwner) {
			// not allowed, must disable
			
			System.out.println("!!!!!!!!!!!!!!!!!!!!!!!!! is enabled but must disable as we are not the owner "  + this.group + "' instance " + this.instanceName);

			aquirer.disable();
			
			didChange = true;
		} else if (!isEnabledNow && isOwner) {
			// pod has suspended the job, we need to release ownership so that another pod can take over
			
			System.out.println("!!!!!!!!!!!!!!!!!! is disabled and we were owner, must release ownership so another pod can take over" + this.group + "' instance " + this.instanceName);

			releaseRole();
			didChange = true;
		}
		
		return didChange;
	}
	
	private void tryToAquireRole(Coordinator coordinator) {
		
		Optional<Role> optionalRole = coordinator.tryAcquireRole(aquirer.getRole());		  

		System.out.println("attempting to capture ownership in coordination group '" + this.group + "' instance " + this.instanceName);

		// set to disabled by default, and only enable if we get ownership!
		if (aquirer.isEnabled())
			aquirer.disable();
		
 		optionalRole.ifPresent(role -> {

 			this.role = role;
 			
		    // Execute a task as the role holder with a lease time
		    	
				try {
					if (!role.execute(() -> {
						
						System.out.println("********** captured ownership in coordination group '" + this.group + "' instance " + this.instanceName);

					    return aquirer.enable();
					}, Duration.ofSeconds(10))) {
					
						System.out.println("********** failed to aquire ownership in coordination group '" + this.group + "' instance " + this.instanceName);
						this.releaseRole();
					}					
				} catch (RoleViolationException | ExecutionException e) {
					
					ServerAPI.logError(new ServiceException("Failed to aquire role in coordination group '" + this.group + "' instance " + this.instanceName + "due to error " + e.getLocalizedMessage()));
					releaseRole();
				}	
		});
	}

}
