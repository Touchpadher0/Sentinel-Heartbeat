package com.sentinelhelper;

import java.util.Set;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.ItemID;

/**
 * Works out whether the player is in Darkmeyer to kill sentinels or to pickpocket vyres.
 */
class ActivityWatch
{
	// How long after the last hit or pickpocket it still counts as the current activity
	static final long ACTIVITY_MILLIS = 5 * 60_000;

	// The only weapons that can hurt a sentinel
	private static final Set<Integer> WEAPONS = Set.of(
		ItemID.IVANDIS_FLAIL,
		ItemID.BLISTERWOOD_SICKLE,
		ItemID.BLISTERWOOD_SICKLE_ENHANCED,
		ItemID.BLISTERWOOD_FLAIL,
		ItemID.BLISTERWOOD_STAKE,
		ItemID.HALLOWED_FLAIL,
		ItemID.SUNSPEAR
	);

	private boolean wielding;
	private long lastFight;
	private long lastPickpocket;

	static boolean isWieldingVampyreWeapon(ItemContainer worn)
	{
		if (worn == null)
		{
			return false;
		}
		Item weapon = worn.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
		return weapon != null && WEAPONS.contains(weapon.getId());
	}

	void updateWeapon(boolean nowWielding, long now)
	{
		// Putting the weapon on counts as getting ready to fight, even straight after pickpocketing.
		if (nowWielding && !wielding)
		{
			lastFight = now;
		}
		wielding = nowWielding;
	}

	void hitSentinel(long now)
	{
		lastFight = now;
	}

	void pickpocket(long now)
	{
		lastPickpocket = now;
	}

	boolean isFighting(long now)
	{
		boolean pickpocketing = lastPickpocket > lastFight && now - lastPickpocket < ACTIVITY_MILLIS;
		return !pickpocketing && (wielding || now - lastFight < ACTIVITY_MILLIS);
	}

	void reset()
	{
		wielding = false;
		lastFight = 0;
		lastPickpocket = 0;
	}
}
