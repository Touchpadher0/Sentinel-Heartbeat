package com.sentinelhelper;

public enum PriceType
{
	GRAND_EXCHANGE("Grand Exchange"),
	HIGH_ALCHEMY("High alchemy");

	private final String label;

	PriceType(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
