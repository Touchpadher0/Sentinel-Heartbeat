package com.sentinelhelper;

public enum GpSource
{
	LOOTED("What I loot"),
	DROPPED("My kills' drops");

	private final String label;

	GpSource(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
