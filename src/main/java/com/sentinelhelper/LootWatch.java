package com.sentinelhelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.coords.WorldPoint;

/**
 * Works out which ground items the player picked up. An item counts when the player clicked it,
 * it left the ground and the inventory gained it, so banking or unequipping never counts.
 */
class LootWatch
{
	// How long after clicking a ground item it can still be picked up, to allow for walking to it
	private static final long CLICK_MILLIS = 60_000;

	private final Map<Integer, Long> clicked = new HashMap<>();
	// Items the player dropped and that are still on the ground
	private final Map<Drop, Integer> dropped = new HashMap<>();
	private final List<Drop> spawned = new ArrayList<>();
	private Map<Integer, Integer> taken = new HashMap<>();
	private Map<Integer, Integer> takenBefore = new HashMap<>();
	// Null until the inventory has been seen once
	private Map<Integer, Integer> inventory;

	void click(int id, long now)
	{
		clicked.put(id, now);
	}

	/**
	 * @param near whether it appeared right by the player, so it could be something they dropped
	 */
	void spawn(int id, int quantity, WorldPoint point, boolean near)
	{
		if (near)
		{
			spawned.add(new Drop(id, quantity, point));
		}
	}

	void despawn(int id, int quantity, WorldPoint point)
	{
		Drop key = new Drop(id, 0, point);
		int own = Math.min(quantity, dropped.getOrDefault(key, 0));
		if (own > 0)
		{
			dropped.merge(key, -own, Integer::sum);
		}
		if (quantity > own)
		{
			taken.merge(id, quantity - own, Integer::sum);
		}
	}

	/**
	 * Called every game tick with the inventory as it is now.
	 *
	 * @return item id to quantity picked up since the last call
	 */
	Map<Integer, Integer> update(Map<Integer, Integer> current, long now)
	{
		Map<Integer, Integer> loot = new HashMap<>();
		if (inventory != null)
		{
			for (Map.Entry<Integer, Integer> entry : current.entrySet())
			{
				int id = entry.getKey();
				int gained = entry.getValue() - inventory.getOrDefault(id, 0);
				int gone = taken.getOrDefault(id, 0) + takenBefore.getOrDefault(id, 0);
				int quantity = Math.min(gained, gone);
				Long click = clicked.get(id);
				if (quantity > 0 && click != null && now - click <= CLICK_MILLIS)
				{
					loot.put(id, quantity);
					// Used up, so it can't be matched again next tick
					taken.remove(id);
					takenBefore.remove(id);
				}
			}

			for (Drop drop : spawned)
			{
				int lost = inventory.getOrDefault(drop.id, 0) - current.getOrDefault(drop.id, 0);
				if (lost > 0)
				{
					dropped.merge(drop, Math.min(lost, drop.quantity), Integer::sum);
				}
			}
		}

		inventory = current;
		spawned.clear();
		takenBefore = taken;
		taken = new HashMap<>();
		return loot.isEmpty() ? Collections.emptyMap() : loot;
	}

	void reset()
	{
		clicked.clear();
		dropped.clear();
		spawned.clear();
		taken.clear();
		takenBefore.clear();
		inventory = null;
	}

	/**
	 * An item on the ground. The same item on the same tile is the same pile, whatever its quantity.
	 */
	private static final class Drop
	{
		private final int id;
		private final int quantity;
		private final WorldPoint point;

		private Drop(int id, int quantity, WorldPoint point)
		{
			this.id = id;
			this.quantity = quantity;
			this.point = point;
		}

		@Override
		public boolean equals(Object other)
		{
			return other instanceof Drop && ((Drop) other).id == id && ((Drop) other).point.equals(point);
		}

		@Override
		public int hashCode()
		{
			return 31 * id + point.hashCode();
		}
	}
}
