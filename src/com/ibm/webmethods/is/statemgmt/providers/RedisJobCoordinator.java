package com.ibm.webmethods.is.statemgmt.providers;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.params.SetParams;

import com.ibm.webmethods.is.statemgmt.JobCoordinator;
import com.ibm.webmethods.is.statemgmt.JobCollectionManager.ProviderConnectionFactory;
import com.wm.app.b2b.client.ServiceException;
import com.wm.app.b2b.server.ServerAPI;

public class RedisJobCoordinator<T extends com.ibm.webmethods.is.statemgmt.Aquirer> extends JobCoordinator<T> {

	public static class RedisProvider<T extends com.ibm.webmethods.is.statemgmt.Aquirer> extends ProviderConnectionFactory<T> {

		private int redisPort = 6379;
		private Jedis client = null;
		
		public RedisProvider(String endpoint, int port) {
			
			this.type = ProviderType.redis;
			this.addresses = new String[1];
			this.addresses[0] = endpoint;
			
			if (port > 0)
				this.redisPort = port;
		}
		
		@Override
		public JobCoordinator<T> getJobCoordinator(String instanceName, T job) throws ServiceException {
			
			connect();
			return new RedisJobCoordinator<T>(client, instanceName, job);
		}
		
		private synchronized void connect() {
			
			if (client == null)
				client = new Jedis(this.getEndPointAddress(), this.redisPort);
		}
	}

	private Jedis client = null;
	private long ttl = 10000;
	private long retryInterval = 30000;
	private long refreshInterval = 60000;
	
	private boolean stopped = false;
	private Thread _runner = null;
	
	public RedisJobCoordinator(Jedis client, String instanceName, T aquirer) {
		
		super(instanceName, aquirer);		
		this.client = client;
	}
	
	@Override
	public boolean aquire() {
	
		boolean didAquire = false;
		if (tryAcquireLock()) {
			this.aquirer.enable();
			didAquire = true;
		} else {
			this.aquirer.disable();
		}
		
		// try to get it later
		
		_runner = new Thread() {
						
			@Override
			public void run() {
				
				while (!stopped) {
					
					if (aquirer.isOwner()) {
						if (!refreshAndCheckLock()) {
							// ownership has been claimed elsewhere
							aquirer.disable();
						}
					} else { // not owner, try to claim it
						if (tryAcquireLock()) {
							// got it
							aquirer.enable();
						} 
					}
					
					pause(aquirer.isEnabled());
				}
			}
		};
					
		_runner.start();
					
		return didAquire;
	}

	@Override
	public void release() throws ServiceException {
		releaseRole();
		client.close(); // automatically releases all resources
	}

	@Override
	public boolean releaseRole() { 
		stopped = true;
		return releaseLock();
	}
	
	private boolean tryAcquireLock() {
		
		boolean success = false;
		
		try {
			success =  "OK".equals(client.set(
	            taskName, 
	            instanceName, 
	            SetParams.setParams().nx().ex(30) // NX + EX 30 seconds
	        ));
		} catch (Exception e) {
			// failed to connect, report error and return false i.e. disable by default
			ServerAPI.logError(e);
		}
		
		return success;
	}

	private boolean  refreshAndCheckLock() {
		String current = client.get(taskName);
		if (instanceName.equals(current)) {
			client.expire(taskName, ttl); // refresh TTL
			System.out.println("Refreshed lock TTL for pod " + instanceName);
			
			return true;
		} else {
			return false;
		}
	}

	private boolean releaseLock() {
		String current = client.get(taskName);
		if (instanceName.equals(current)) {
			client.del(taskName);
			return true;
		} else {
			return false;
		}
	}
	
	private void pause(boolean isOwner) {
		if (isOwner) {
			pauseForRefresh();
		} else {
			pauseForRetry();
		}
	}
	
	private void pauseForRetry() {
		
		try {
			Thread.sleep(retryInterval * 1000L);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	
	private void pauseForRefresh() {
		
		try {
			Thread.sleep(refreshInterval * 1000L);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	
}
