package com.ibm.webmethods.is.statemgmt.providers;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

import org.apache.ignite.client.IgniteClient;
import org.apache.ignite.client.RetryLimitPolicy;
import org.apache.ignite.tx.Transaction;

import com.ibm.webmethods.is.statemgmt.JobCoordinator;
import com.ibm.webmethods.is.statemgmt.JobCollectionManager.ProviderConnectionFactory;
import com.ibm.webmethods.is.statemgmt.JobCollectionManager.ProviderConnectionFactory.ProviderType;
import com.wm.app.b2b.client.ServiceException;

public class IgniteJobCoordinator<T extends com.ibm.webmethods.is.statemgmt.Aquirer> extends JobCoordinator<T> {

	public static class IgniteProvider<T extends com.ibm.webmethods.is.statemgmt.Aquirer> extends ProviderConnectionFactory<T> {

		 private int timeoutInSeconds;
		 private long heartbeatIntervalInMilliseconds;
		 private int retryCount;
		
		private IgniteClient client = null;
		
		public IgniteProvider(String[] addresses, int timeoutInSeconds, long heartbeatIntervalInMilliseconds, int retryCount) {
			
			this.type = ProviderType.ignite;
			this.addresses = addresses;
			this.timeoutInSeconds = timeoutInSeconds;
			this.heartbeatIntervalInMilliseconds = heartbeatIntervalInMilliseconds;
			this.retryCount = retryCount;
		}
		
		@Override
		public JobCoordinator<T> getJobCoordinator(String instanceName, T job) throws ServiceException {
			
			connect();
			return new IgniteJobCoordinator<T>(client, instanceName, job);
		}
		
		private synchronized void connect() {
			
			if (client == null) {
				RetryLimitPolicy retryPolicy = new RetryLimitPolicy();
				retryPolicy.retryLimit(this.retryCount);
			
				client = IgniteClient.builder()
				    .addresses(this.getEndPointAddresses()) // e.g. localhost:10800
				    .connectTimeout(this.timeoutInSeconds)
				    .heartbeatInterval(this.heartbeatIntervalInMilliseconds) // ms
				    .retryPolicy(retryPolicy)
				    //.username(user)
				    //.password(password)
				    .build();
		
				this.createOwnershipTable();
			}
		}
		
		private void createOwnershipTable() {
			 // 1️⃣ Create ownership table dynamically if it doesn't exist
			
			if (client != null) {
				Transaction tx = client.transactions().begin();

				client.sql().execute(tx,
						"CREATE TABLE IF NOT EXISTS singleton_task_owner (" +
								"task_name VARCHAR PRIMARY KEY, " +
								"owner_id VARCHAR, " +
								"last_updated TIMESTAMP)",
								new Object[]{}
						);
				tx.commit();
		    	System.out.println("********** created task owner table");
			}
		}
	}
	
	private int pollIntervalSeconds = 30;
	private int ownerTimeoutInSeconds = 30;
	
	private IgniteClient client;
	private boolean stopped = false;
	private Thread _runner = null;
	
	public IgniteJobCoordinator(IgniteClient client, String instanceName, T aquirer) {
		
		super(instanceName, aquirer);
		
		this.client = client;
	}
	
	@Override
	public boolean aquire() {
	
		boolean isOwner = attemptToClaim();
		
		_runner = new Thread() {
			
			@Override
			public
			void run() {

				while (!stopped) {
					
					try {
					if (aquirer.isOwner()) {
						heartbeat();
						TimeUnit.SECONDS.sleep(ownerTimeoutInSeconds);
					} else {
						attemptToClaim();
						TimeUnit.SECONDS.sleep(pollIntervalSeconds);
					}
					} catch (InterruptedException e) {
						
					}
				}
			}
		};
		
		_runner.start();
		
		return isOwner;
	}

	@Override
	public void release() throws ServiceException {
		releaseRole();
		((IgniteClient) client).close(); // automatically releases all resources
	}

	@Override
	public boolean releaseRole() {
		    
		stopped = true;

		Transaction tx = null;
		try {
			tx = client.transactions().begin();

		    client.sql().execute(tx,
		    		"UPDATE singleton_task_owner SET owner_id = NULL, last_updated = ? WHERE owner_id = ? and task_name = ?",
		            Instant.now(), instanceName, taskName
		        );

		    tx.commit();
		    System.out.println("Released ownership of the task.");
		    
		    return true;
		 } catch (Exception e) {
			 if (tx != null) tx.rollback();
			 	e.printStackTrace();
			 
			return false;
		}
	}
	
	private boolean attemptToClaim() {
	
		Transaction tx = client.transactions().begin();
		// 2️⃣ Attempt to claim ownership
        var rs = client.sql().execute(tx,
                "SELECT owner_id, last_updated FROM singleton_task_owner WHERE task_name = ?",
                "my-cron-task"
        );

        boolean canClaim = false;

        if (!rs.hasNext()) { // no rows, insert
            client.sql().execute(tx,
                    "INSERT INTO singleton_task_owner(task_name, owner_id, last_updated) VALUES (?, ?, ?)",
                    taskName, instanceName, Instant.now()
            );
            canClaim = true;
        } else {
        	// Fetch the first row
            var row = rs.next();
            String currentOwner = row.value(0) != null ? row.value(0).toString() : null;
            Instant lastUpdated = row.value(1);
            boolean staleOwner = lastUpdated == null ||
                    Instant.now().minusSeconds(ownerTimeoutInSeconds).isAfter(lastUpdated);

            if (!staleOwner || currentOwner == null || currentOwner.isEmpty()) {
                client.sql().execute(tx,
                        "UPDATE singleton_task_owner SET owner_id = ?, last_updated = ? WHERE task_name = ?",
                        instanceName, Instant.now(), "my-cron-task"
                );
                canClaim = true;
            }
        }
        
        if (canClaim) {
            this.aquirer.enable();
        } else {
            this.aquirer.disable();
        }
        
        // Commit transaction
        tx.commit();
        
        return canClaim;
	}
	
	private void heartbeat() {
	        
		Transaction tx = client.transactions().begin();
	    client.sql().execute(tx,
	    		"UPDATE singleton_task_owner SET last_updated = ? WHERE owner_id = ? and task_name = ?",
	            Instant.now(), this.instanceName, this.taskName
	    		);
	    tx.commit();
	}
}
