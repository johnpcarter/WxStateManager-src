package com.ibm.webmethods.is.statemgmt.triggers;

public interface TriggerKeys {

	static final String ROLE = "com.wm.is.triggers";
	
	static final String LIST_SVC = "getTriggerReport";

	static final String LIST_JMS_PATH = "wm.server.jms"; 
	static final String LIST_JMS_SVC_RESULT = "triggerDataList";
	
	static final String LIST_UM_PATH = "wm.server.triggers";
	static final String LIST_UM_SVC_RESULT = "triggers";
			
	static final String LIST_JMS_SVC_NAME = "node_nsName";
	static final String LIST_JMS_SVC_TYPE = "trigger_type";
	static final String LIST_JMS_SVC_TRIGGER = "trigger";
	static final String LIST_JMS_SVC_TRIGGER_STATUS = "enabled";
	
	static final String LIST_UM_SVC_NAME = "name";
	static final String LIST_UM_SVC_TRIGGER = "retrievalStatus";
	static final String LIST_UM_SVC_TRIGGER_STATE = "state";
	static final String LIST_UM_SVC_TRIGGER_STATE_VALUE = "active";

	static final String SVC_PATH = "pub.trigger";	
	static final String ENABLE_UM_SVC = "enableTriggers";
	static final String ENABLE_JMS_SVC = "enableJMSTriggers";
	static final String ENABLE_EVENT_SVC = "enableEventTriggers";
	static final String SUSPEND_UM_SVC = "disableTriggers";
	static final String SUSPEND_JMS_SVC = "disableJMSTriggers";
	static final String SUSPEND_EVENT_SVC = "disableEventsTriggers";

	static final String INPUT_SVC = "triggerNameList";
	static final String EXEC_USER = "Administrator";

	static final String LIST_SVC_TYPE_JMS = "jms-trigger";
	static final String LIST_SVC_TYPE_UM = "broker-trigger";
	
	static final String TRIGGER_NAME = "name";
	static final String TRIGGER_ISENABLED = "enabled";
	static final String TRIGGER_ISENABLED_TRUE = "true";
}
