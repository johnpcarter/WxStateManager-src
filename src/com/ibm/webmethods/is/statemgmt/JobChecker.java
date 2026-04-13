package com.ibm.webmethods.is.statemgmt;

import java.util.HashMap;

public class JobChecker implements Runnable {

	public interface JobCheckerDelegate {
		void checkJobsStatus();
	}
	
	private static String ENV_VAR_STATE_CHECK_INTERVAL = "WM_STATEMGR_CHECKER_INTERVAL";

	public static JobChecker instance = new JobChecker();
	
	private HashMap<String, JobCheckerDelegate> delegates = new HashMap<String, JobCheckerDelegate>();
	private Thread runner;
	private long checkInterval;
	private boolean stopped = false;
	
	public JobChecker() {
		
		String checkInterval = (String) System.getenv(ENV_VAR_STATE_CHECK_INTERVAL);

		if (checkInterval != null) {
			System.out.println(">>>>>>>>>>>>> Setting up thread to check for scheduled jobs every " + checkInterval + "ms");

			try { 
				long checkIntervalLong = Long.parseLong(checkInterval);
			
				this.checkInterval = checkIntervalLong;
				runner = new Thread(this);
				runner.start();
			
			} catch (Exception e) {
			
				System.out.println(">>>>>>>>>>>>> No value set for " + ENV_VAR_STATE_CHECK_INTERVAL + " : Will not check for changes in local changes for schedulers, liisteners and triggers");
			}
		}
		
	}
	
	@Override
	public void finalize() {
		this.stopped = true;
	}
	
	public void addJobDelegate(String id, JobCheckerDelegate delegate) {
		
		this.delegates.put(id, delegate);
	}
	
	public void removeobDelegate(String id) {
		
		this.delegates.remove(id);
	}

	@Override
	public void run() {
		
		// TODO Auto-generated method stub
		
		while (!stopped) {
			try {
				Thread.sleep(checkInterval);
				
				System.out.println(">>>>>>>>>>>>> Thread checker for jobs");
				
				for (String k : delegates.keySet()) {
					System.out.println(">>>>>>>>>>>>> checking for " + k);

					this.delegates.get(k).checkJobsStatus();
				}
				
			} catch (InterruptedException e) {
				stopped = true;
			}
		}
	}

}
