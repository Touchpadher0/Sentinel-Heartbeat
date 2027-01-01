package com.sentinelhelper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class LogicTest
{
	private static final long TIMEOUT = 120_000;

	@Test
	public void killsPerHour()
	{
		KillTracker t = new KillTracker();
		t.activity(1_000);
		for (int i = 1; i <= 10; i++)
		{
			long now = 1_000 + i * 60_000L;
			t.update(now, TIMEOUT);
			t.kill(now);
			t.loot(5_000);
		}
		assertEquals(10, t.getKills());
		assertEquals(600_000, t.getActiveMillis());
		assertEquals(60, t.getKillsPerHour());
		assertEquals(50_000, t.getLootValue());
		assertEquals(300_000, t.getGpPerHour());
		t.reset();
		assertEquals(0, t.getGpPerHour());
	}

	@Test
	public void clockPausesWhenIdleOrAway()
	{
		KillTracker t = new KillTracker();
		t.kill(0);
		t.update(60_000, TIMEOUT);
		t.update(500_000, TIMEOUT);
		assertFalse(t.isRunning());
		assertEquals(60_000, t.getActiveMillis());

		t.activity(1_000_000);
		t.update(1_010_000, TIMEOUT);
		t.suspend();
		t.activity(9_000_000);
		t.update(9_010_000, TIMEOUT);
		assertEquals(80_000, t.getActiveMillis());
	}

	@Test
	public void pulsesStayInRange()
	{
		double max = 0;
		for (int bpm = 30; bpm <= 90; bpm++)
		{
			for (long ms = 0; ms < 5_000; ms += 5)
			{
				double h = Pulse.heartbeat(ms, bpm);
				double f = Pulse.fade(ms);
				assertTrue(h >= 0 && h <= 1 && f >= 0 && f <= 1);
				max = Math.max(max, h);
			}
		}
		assertTrue(max > 0.95);
	}

	@Test
	public void darkmeyerBounds()
	{
		assertTrue(SentinelHelperPlugin.isInDarkmeyer(new WorldPoint(3592, 3337, 0)));
		assertTrue(SentinelHelperPlugin.isInDarkmeyer(new WorldPoint(3604, 3326, 0)));
		assertFalse(SentinelHelperPlugin.isInDarkmeyer(new WorldPoint(3604, 3280, 0)));
		assertFalse(SentinelHelperPlugin.isInDarkmeyer(new WorldPoint(3222, 3218, 0)));
	}
}
