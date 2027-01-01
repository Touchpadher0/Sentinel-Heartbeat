package com.sentinelhelper;

/**
 * Counts kills and the time spent fighting. The clock starts with the first hit and
 * pauses while there has been no recent activity, or while tracking is suspended.
 */
class KillTracker
{
	private int kills;
	private int shards;
	private long lootValue;
	private long activeMillis;
	private long lastActivity = -1;
	private long lastUpdate = -1;

	void activity(long now)
	{
		if (lastUpdate < 0)
		{
			lastUpdate = now;
		}
		lastActivity = now;
	}

	void kill(long now)
	{
		activity(now);
		kills++;
	}

	void loot(long value)
	{
		lootValue += value;
	}

	void shard(int quantity)
	{
		shards += quantity;
	}

	/**
	 * Advance the clock. Called every game tick while in Darkmeyer.
	 */
	void update(long now, long idleTimeoutMillis)
	{
		if (lastActivity < 0)
		{
			return;
		}

		if (now - lastActivity > idleTimeoutMillis)
		{
			suspend();
			return;
		}

		activeMillis += now - lastUpdate;
		lastUpdate = now;
	}

	/**
	 * Stop the clock until the next activity.
	 */
	void suspend()
	{
		lastActivity = -1;
		lastUpdate = -1;
	}

	void reset()
	{
		kills = 0;
		shards = 0;
		lootValue = 0;
		activeMillis = 0;
		suspend();
	}

	boolean isRunning()
	{
		return lastActivity >= 0;
	}

	int getKills()
	{
		return kills;
	}

	int getShards()
	{
		return shards;
	}

	long getLootValue()
	{
		return lootValue;
	}

	long getGpPerHour()
	{
		return activeMillis <= 0 ? 0 : Math.round(lootValue * 3_600_000.0 / activeMillis);
	}

	long getActiveMillis()
	{
		return activeMillis;
	}

	int getKillsPerHour()
	{
		return activeMillis <= 0 ? 0 : (int) Math.round(kills * 3_600_000.0 / activeMillis);
	}
}
