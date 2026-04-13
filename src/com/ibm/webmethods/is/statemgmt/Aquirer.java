package com.ibm.webmethods.is.statemgmt;

import com.wm.data.IData;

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
