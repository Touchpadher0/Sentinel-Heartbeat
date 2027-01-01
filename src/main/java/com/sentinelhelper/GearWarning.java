package com.sentinelhelper;

public enum GearWarning
{
	OFF("Off"),
	WEARING("When wearing full set"),
	NOT_WEARING("When not wearing full set");

	private final String label;

	GearWarning(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
