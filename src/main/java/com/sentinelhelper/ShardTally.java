package com.sentinelhelper;

/**
 * Lifetime sentinel kills and blood shards for one account. Saved as json in the account's RuneLite profile.
 */
class ShardTally
{
	static final int SHARD_RATE = 1500;

	private int kills;
	private int shards;
	private int sinceShard;
	// False when shards were imported, as the Loot Tracker doesn't record when they dropped.
	private boolean streakKnown = true;

	void kill(int shardsReceived)
	{
		kills++;
		if (shardsReceived > 0)
		{
			shards += shardsReceived;
			sinceShard = 0;
			streakKnown = true;
		}
		else
		{
			sinceShard++;
		}
	}

	/**
	 * Bring in counts from the Loot Tracker. Never lowers a count, so it is safe to repeat.
	 */
	void merge(int otherKills, int otherShards)
	{
		if (otherShards > shards)
		{
			shards = otherShards;
			streakKnown = false;
			sinceShard = 0;
		}
		else if (otherKills > kills && shards == 0)
		{
			sinceShard = otherKills;
		}
		kills = Math.max(kills, otherKills);
	}

	int getKills()
	{
		return kills;
	}

	int getShards()
	{
		return shards;
	}

	int getSinceShard()
	{
		return sinceShard;
	}

	boolean isStreakKnown()
	{
		return streakKnown;
	}

	/**
	 * Chance of at least one shard in this many kills.
	 */
	static double chanceWithin(int attempts)
	{
		return 1 - Math.pow(1 - 1.0 / SHARD_RATE, attempts);
	}
}
