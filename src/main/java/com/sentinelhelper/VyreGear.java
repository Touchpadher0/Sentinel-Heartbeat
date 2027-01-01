package com.sentinelhelper;

import java.util.Set;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.ItemID;

/**
 * Vyre noble clothing, in every color. Only a full set works as a disguise.
 */
final class VyreGear
{
	private static final Set<Integer> TOPS = Set.of(
		ItemID.VYRELORD_TORSO,
		ItemID.VYRELORD_TORSO_1,
		ItemID.VYRELORD_TORSO_2,
		ItemID.VYRELORD_TORSO_3,
		ItemID.VYRELORD_TORSO_4,
		ItemID.VYRELORD_TORSO_5,
		ItemID.VYRELORD_TORSO_6,
		ItemID.VYRELORD_TORSO_7,
		ItemID.VYRELORD_TORSO_8,
		ItemID.VYRELORD_TORSO_9,
		ItemID.VYRELORD_TORSO_10,
		ItemID.VYRELORD_TORSO_11,
		ItemID.VYRELORD_TORSO_12
	);

	private static final Set<Integer> LEGS = Set.of(
		ItemID.VYRELORD_LEGS,
		ItemID.VYRELORD_LEGS_1,
		ItemID.VYRELORD_LEGS_2,
		ItemID.VYRELORD_LEGS_3,
		ItemID.VYRELORD_LEGS_4,
		ItemID.VYRELORD_LEGS_5,
		ItemID.VYRELORD_LEGS_6,
		ItemID.VYRELORD_LEGS_7,
		ItemID.VYRELORD_LEGS_8,
		ItemID.VYRELORD_LEGS_9,
		ItemID.VYRELORD_LEGS_10,
		ItemID.VYRELORD_LEGS_11,
		ItemID.VYRELORD_LEGS_12
	);

	private static final Set<Integer> SHOES = Set.of(ItemID.VYRELORD_SHOES);

	private VyreGear()
	{
	}

	static boolean isFullSet(ItemContainer worn)
	{
		return worn != null
			&& has(worn, EquipmentInventorySlot.BODY, TOPS)
			&& has(worn, EquipmentInventorySlot.LEGS, LEGS)
			&& has(worn, EquipmentInventorySlot.BOOTS, SHOES);
	}

	private static boolean has(ItemContainer worn, EquipmentInventorySlot slot, Set<Integer> ids)
	{
		Item item = worn.getItem(slot.getSlotIdx());
		return item != null && ids.contains(item.getId());
	}
}
