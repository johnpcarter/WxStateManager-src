package com.ibm.webmethods.is.statemgmt.scheduler;

public interface SchedulerKeys {

	static final String ROLE = "com.wm.is.scheduler";
	
	static final String SVC_PATH = "wm.server.schedule";
	static final String LIST_SVC = "getUserTaskList";
	static final String SUSPEND_SVC = "suspendUserTask";
	static final String ENABLE_SVC = "wakeupUserTask";

	static final String SCHEDULER_LIST_TASKS = "tasks";
	static final String SCHEDULER_LIST_EXTTASKS = "extTasks";

	static final String SCHEDULER_NAME = "name";
	static final String SCHEDULER_ID = "oid";
	static final String SCHEDULER_TYPE = "type";
	static final String SCHEDULER_ISENABLED = "execState";
	
	static final String SCHEDULER_ISENABLED_TRUE = "ready";
	static final String SCHEDULER_COMPLEX_TYPE = "complex";
	static final String SCHEDULER_REPEAT_TYPE = "repeat";
	
	static final String EXEC_USER = "Administrator";
}
