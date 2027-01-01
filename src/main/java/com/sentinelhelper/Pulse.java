package com.sentinelhelper;

/**
 * Turns elapsed time into a flash strength between 0 and 1.
 */
final class Pulse
{
	private Pulse()
	{
	}

	/**
	 * A "lub-dub" heartbeat: a strong beat, a softer one right after, then a rest.
	 */
	static double heartbeat(long elapsedMillis, int beatsPerMinute)
	{
		double period = 60_000.0 / beatsPerMinute;
		double phase = (elapsedMillis % period) / period;
		return Math.min(1, bump(phase, 0.15) + 0.65 * bump(phase, 0.40));
	}

	/**
	 * A smooth once per second fade in and out.
	 */
	static double fade(long elapsedMillis)
	{
		return (1 - Math.cos(2 * Math.PI * elapsedMillis / 1000.0)) / 2;
	}

	private static double bump(double phase, double center)
	{
		double d = (phase - center) / 0.06;
		return Math.exp(-d * d / 2);
	}
}
