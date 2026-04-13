package com.ibm.webmethods.is.statemgmt.cloudstreams;

public interface ListenerKeys {

	static final String ROLE = "com.wm.cloudstreams.listener";
	static final String EXEC_USER = "Administrator";
	
	static final String CS_CONNECTORS_PATH = "wm.cloudstreams.connector.lifecycle.ui";
	
	static final String CS_CONNECTORS_SVC = "listAll";
	static final String CS_CONNECTORS_RESULT = "connectorList";
	
	static final String CS_CONNECTORS_RESULT_ID = "id";
	static final String CS_CONNECTORS_RESULT_NAME = "name";
	static final String CS_CONNECTORS_RESULT_STATE = "state";
	static final String CS_CONNECTORS_RESULT_STATE_ENABLED = "enabled";
	
	static final String CS_LISTENERS_PATH = "wm.cloudstreams.listener";
	static final String CS_LISTENERS_LIST_SVC = "list";
	static final String CS_LISTENERS_LIST_INPUT = "connectorID";
	static final String CS_LISTENERS_LIST_RESULT = "listeners";
	
	static final String CS_LISTENERS_LIST_RESULT_NAME = "listenerConnectionAlias";
	
	static final String CS_LISTENER_PATH = "pub.cloudstreams.admin.listener";
	static final String CS_LISTENER_QUERY_SVC = "queryListenerState";
	static final String CS_LISTENER_ENABLE_SVC = "enable";
	static final String CS_LISTENER_DISABLE_SVC = "disable";

	static final String CS_LISTENER_ENABLE_SVC_INPUT = "listenerAlias";
	static final String CS_LISTENER_SVC_RESULT = "status";
	static final String CS_LISTENER_QUERY_SVC_RESULT = "listenerState";
	static final String CS_LISTENER_QUERY_SVC_RESULT_ENABLED = "enabled";
}
