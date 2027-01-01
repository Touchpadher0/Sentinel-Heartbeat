package com.sentinelhelper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Map;
import net.runelite.api.Skill;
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
			t.drop(2_000);
		}
		assertEquals(10, t.getKills());
		assertEquals(600_000, t.getActiveMillis());
		assertEquals(60, t.getKillsPerHour());
		assertEquals(50_000, t.getGp(GpSource.LOOTED));
		assertEquals(20_000, t.getGp(GpSource.DROPPED));
		assertEquals(300_000, t.getGpPerHour(GpSource.LOOTED));
		t.reset();
		assertEquals(0, t.getGpPerHour(GpSource.LOOTED));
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

	@Test
	public void repotReminder()
	{
		BoostTracker b = new BoostTracker();
		assertFalse("never potted", b.update(boosts(0, 0), 0));
		assertFalse(b.update(boosts(19, 19), 0));
		assertFalse(b.update(boosts(1, 2), 0));
		assertTrue("first skill wears off", b.update(boosts(0, 1), 0));
		assertFalse("second skill does not repeat the alert", b.update(boosts(0, 0), 0));
		assertTrue(b.isExpired());
		assertFalse(b.update(boosts(19, 19), 0));
		assertFalse("repotting clears it", b.isExpired());
		assertTrue("divine potion ends at once", b.update(boosts(0, 0), 0));

		b.reset();
		b.update(boosts(6, 6), 5);
		assertTrue("early reminder", b.update(boosts(5, 5), 5));
	}

	@Test
	public void shardOdds()
	{
		assertEquals(0.632, ShardTally.chanceWithin(1500), 0.001);
		ShardTally s = new ShardTally();
		s.merge(900, 0);
		s.kill(0);
		assertEquals(901, s.getSinceShard());
		s.merge(900, 0);
		assertEquals("repeat import changes nothing", 901, s.getKills());
		s.kill(1);
		assertEquals(0, s.getSinceShard());
		assertEquals(902, s.getKills());

		ShardTally had = new ShardTally();
		had.merge(4000, 3);
		assertFalse("import can't say when the last shard was", had.isStreakKnown());
		assertEquals(0, had.getSinceShard());
	}

	@Test
	public void showsOnlyWhileFighting()
	{
		long t = 1_000_000_000L;
		ActivityWatch a = new ActivityWatch();
		assertFalse("just visiting", a.isFighting(t));
		a.updateWeapon(true, t);
		assertTrue("weapon on", a.isFighting(t + 3_600_000));
		a.pickpocket(t + 1_000);
		assertFalse("pickpocketing with the weapon still on", a.isFighting(t + 2_000));
		a.hitSentinel(t + 3_000);
		assertTrue("back to fighting", a.isFighting(t + 4_000));
		a.pickpocket(t + 5_000);
		a.updateWeapon(false, t + 6_000);
		a.updateWeapon(true, t + 7_000);
		assertTrue("re-equipping the weapon", a.isFighting(t + 8_000));
		a.updateWeapon(false, t + 9_000);
		assertFalse("weapon off and no recent hits", a.isFighting(t + 400_000));
	}

	@Test
	public void countsOnlyWhatIsPickedUp()
	{
		long t = 1_000_000_000L;
		int rune = 565;
		WorldPoint here = new WorldPoint(3600, 3360, 0);
		WorldPoint there = new WorldPoint(3604, 3360, 0);
		LootWatch w = new LootWatch();
		w.update(Map.of(rune, 100), t);

		w.click(rune, t);
		assertTrue("clicked, still walking", w.update(Map.of(rune, 100), t).isEmpty());
		w.despawn(rune, 20, there);
		assertEquals("picked up", Map.of(rune, 20), w.update(Map.of(rune, 120), t));
		assertTrue("not counted twice", w.update(Map.of(rune, 140), t).isEmpty());

		w.despawn(rune, 20, there);
		assertTrue("someone else took it", w.update(Map.of(rune, 140), t).isEmpty());
		w.update(Map.of(rune, 140), t);
		assertTrue("withdrawn from the bank", w.update(Map.of(rune, 500), t).isEmpty());

		w.spawn(rune, 500, here, true);
		w.update(Map.of(), t);
		w.click(rune, t);
		w.despawn(rune, 500, here);
		assertTrue("own drop picked back up", w.update(Map.of(rune, 500), t).isEmpty());

		w.click(rune, t);
		w.despawn(rune, 5, here);
		assertEquals("new loot on the same tile", Map.of(rune, 5), w.update(Map.of(rune, 505), t));

		w.despawn(4151, 1, there);
		assertTrue("gained without clicking it", w.update(Map.of(rune, 505, 4151, 1), t).isEmpty());
	}

	private static Map<Skill, Integer> boosts(int attack, int strength)
	{
		return Map.of(Skill.ATTACK, attack, Skill.STRENGTH, strength);
	}
}
