package com.sentinelhelper;

/**
 * The parts of a saved Loot Tracker record that are needed here.
 */
class LootTrackerRecord
{
	String name;
	int kills;
	// Alternating item id and quantity
	int[] drops;

	int quantityOf(int itemId)
	{
		if (drops != null)
		{
			for (int i = 0; i + 1 < drops.length; i += 2)
			{
				if (drops[i] == itemId)
				{
					return drops[i + 1];
				}
			}
		}
		return 0;
	}
}
