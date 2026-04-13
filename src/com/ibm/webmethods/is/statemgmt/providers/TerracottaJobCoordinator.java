package com.ibm.webmethods.is.statemgmt.providers;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.ibm.webmethods.is.statemgmt.JobCoordinator;
import com.ibm.webmethods.is.statemgmt.JobCollectionManager.ProviderConnectionFactory;
import com.terracottatech.store.coordination.ClusteredCoordinator;
import com.terracottatech.store.coordination.Listener;
import com.terracottatech.store.coordination.Coordinator;
import com.terracottatech.store.coordination.Role;
import com.terracottatech.store.coordination.RoleViolationException;

import com.wm.app.b2b.client.ServiceException;
import com.wm.app.b2b.server.ServerAPI;

public class TerracottaJobCoordinator<T extends com.ibm.webmethods.is.statemgmt.Aquirer> extends JobCoordinator<T> {
	
	public static class TerracottaProvider<T extends com.ibm.webmethods.is.statemgmt.Aquirer> extends ProviderConnectionFactory<T> {

		public TerracottaProvider(String endpoint) {
			this.type = ProviderType.teraccottadb;
			this.addresses = new String[1];
			this.addresses[0] = endpoint;
		}
		
		@Override
		public JobCoordinator<T> getJobCoordinator(String instanceName, T job) throws ServiceException {
			try {
				return new TerracottaJobCoordinator<T>(this, instanceName, job);
			} catch (URISyntaxException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
				throw new ServiceException();
			}
		}
	}
	
	private URI terracottaServer;
	private Coordinator coordinator; // represents connector to tc for the specific task
	private Role role; // only aquired if we get ownership
	
	
	public TerracottaJobCoordinator(ProviderConnectionFactory<T> factory, String instanceName, T aquirer) throws URISyntaxException {
	
		super(instanceName, aquirer);
		this.terracottaServer = new URI(factory.getEndPointAddress());
	}
	
	@Override
	public boolean aquire() throws ServiceException {
		
		try {
		 
			System.out.println("Connecting to " + this.terracottaServer + " for instance " + instanceName);
			//URI clusterUri = URI.create("terracotta://localhost:9410");

			coordinator = ClusteredCoordinator.coordinator(this.terracottaServer, aquirer.getName(), instanceName, Executors.newFixedThreadPool(1, Thread::new))
				      .withConnectionTimeout(2500, TimeUnit.MILLISECONDS)
				      .withListener(new Listener() {
						  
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
					  })
				      .build();
		  
		  
			System.out.println("connection established!");
		 
			tryToAquireRole(coordinator);
		  
		} catch (Exception e) {
			e.printStackTrace();
			throw new ServiceException(e);
		}
		
		return role != null;
	}
	
	@Override
	public void release() throws ServiceException {
		
		try {
			
			System.out.println("releasing ownership for '" + this.taskName + "' instance " + this.instanceName);

			this.releaseRole();
			
			System.out.println("leaving coordination group '" + this.taskName + "' instance " + this.instanceName);

			if (this.coordinator != null)
				coordinator.close();
		} catch (IOException e) {
			throw new ServiceException(e);
		}
	}
	
	@Override
	public boolean releaseRole() {
		
		if (role != null) {
			System.out.println("releasing ownership in coordination group '" + this.taskName + "' instance " + this.instanceName);

			role.close();
			
			return true;
		} else {
			return false;
		}	
	}
	
	private void tryToAquireRole(Coordinator coordinator) {
		
		Optional<Role> optionalRole = coordinator.tryAcquireRole(aquirer.getRole());		  

		System.out.println("attempting to capture ownership in coordination group '" + this.taskName + "' instance " + this.instanceName);

		// set to disabled by default, and only enable if we get ownership!
		if (aquirer.isEnabled())
			aquirer.disable();
		
 		optionalRole.ifPresent(role -> {

 			this.role = role;
 			
		    // Execute a task as the role holder with a lease time
		    	
				try {
					if (!role.execute(() -> {
						
						System.out.println("********** captured ownership in coordination group '" + this.taskName + "' instance " + this.instanceName);

					    return aquirer.enable();
					}, Duration.ofSeconds(10))) {
					
						System.out.println("********** failed to aquire ownership in coordination group '" + this.taskName + "' instance " + this.instanceName);
						this.releaseRole();
					}					
				} catch (RoleViolationException | ExecutionException e) {
					
					ServerAPI.logError(new ServiceException("Failed to aquire role in coordination group '" + this.taskName + "' instance " + this.instanceName + "due to error " + e.getLocalizedMessage()));
					releaseRole();
				}	
		});
	}

}
