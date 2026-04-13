package com.ibm.webmethods.is.statemgmt.connectors;

public interface ListenerKeys {

	static final String ROLE = "com.wm.is.listener";
	static final String EXEC_USER = "Administrator";
	
	static final String ART_PATH = "pub.art";
	static final String GET_ADAPTER_TYPES = "listRegisteredAdapters";
	static final String ADAPTER_TYPES_RESULT = "registeredAdapterList";
	static final String ADAPTER_TYPES_RESULT_NAME = "adapterTypeName";

	static final String ADAPTER_NOTIFICATIONS_PATH = "pub.art.notification";
	static final String ADAPTER_NOTIFICATIONS_POLLING_LIST = "listAdapterPollingNotifications";
	static final String ADAPTER_NOTIFICATIONS_NOTIFICATIONS_LIST = "listAdapterListenerNotifications";
	
	static final String ADAPTER_LISTENERS_PATH = "pub.art.listener";
	static final String ADAPTER_LISTENERS_LIST = "listAdapterListeners";
	static final String ADAPTER_LISTENERS_LIST_RESULT = "listenerDataList";
	
	static final String ADAPTER_NOTIFICATIONS_LIST_RESULTS = "notificationDataList";
	
	static final String ADAPTER_LISTENER_NAME = "notificationNodeName";
	static final String ADAPTER_LISTENER_PACKAGE =  "packageName";
	static final String ADAPTER_LISTENER_ENABLED = "notificationEnabled";
	
	static final String ADAPTER_LISTENER_NAME_ALT = "listenerNodeName";
	static final String ADAPTER_LISTENER_ENABLED_ALT = "listenerEnabled";
	
	static final String ADAPTER_ENABLE_POLLING_SVC = "enablePollingNotification";
	static final String ADAPTER_DISABLE_POLLING_SVC = "disablePollingNotification";
	static final String ADAPTER_ENABLE_NOTIFICATION_SVC = "enableListenerNotification";
	static final String ADAPTER_DISABLE_NOTIFICATION_SVC = "disableListenerNotification";
	
	static final String ADAPTER_NOTIFICATION_INPUT = "notificationName";
	static final String ADAPTER_LISTENER_INPUT = "listenerName";

	static final String ADAPTER_NOTIFICATIONS_POLLING_STATE_QUERY_SVC = "queryPollingNotificationState";
	static final String ADAPTER_NOTIFICATIONS_NOTIFICATION_STATE_QUERY_SVC = "queryPollingNotificationState";
	static final String ADAPTER_LISTENER_STATE_QUERY_SVC = "queryListenerState";
	
	static final String ADAPTER_NOTIFICATIONS_LISTENER_STATE_QUERY_RESULT = "listenerState";

	static final String ADAPTER_NOTIFICATIONS_NOTIFICATION_STATE_QUERY_RESULT = "notificationState";
	static final String ADAPTER_NOTIFICATIONS_NOTIFICATION_STATE_QUERY_RESULT_ENABLED = "enabled";
	
}
