package com.sentinelhelper;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Skill;

/**
 * Notices when a potion boost wears off. Works from stat boosts rather than specific
 * potions, so any potion that boosts a watched skill is covered.
 */
class BoostTracker
{
	static final Set<Skill> WATCHED = EnumSet.of(Skill.ATTACK, Skill.STRENGTH, Skill.RANGED, Skill.MAGIC);

	private final Set<Skill> boosted = EnumSet.noneOf(Skill.class);
	private final Set<Skill> expired = EnumSet.noneOf(Skill.class);

	/**
	 * @param boosts    levels above (or below) the real level, per watched skill
	 * @param threshold a boost at or below this counts as worn off
	 * @return true if a boost just wore off. Potions boosting several skills only report once until repotted.
	 */
	boolean update(Map<Skill, Integer> boosts, int threshold)
	{
		boolean wasExpired = !expired.isEmpty();
		boolean repotted = false;
		for (Map.Entry<Skill, Integer> entry : boosts.entrySet())
		{
			Skill skill = entry.getKey();
			if (entry.getValue() > threshold)
			{
				boosted.add(skill);
				repotted |= expired.contains(skill);
			}
			else if (boosted.remove(skill))
			{
				expired.add(skill);
			}
		}

		if (repotted)
		{
			expired.clear();
		}
		return !wasExpired && !expired.isEmpty();
	}

	boolean isExpired()
	{
		return !expired.isEmpty();
	}

	void reset()
	{
		boosted.clear();
		expired.clear();
	}
}
