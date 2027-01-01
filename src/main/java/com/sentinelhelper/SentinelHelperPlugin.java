package com.sentinelhelper;

import com.google.inject.Provides;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SoundEffectID;
import net.runelite.client.Notifier;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ServerNpcLoot;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.QuantityFormatter;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "Sentinel Heartbeat",
	description = "Low prayer heartbeat, kills per hour and blood shard alerts for Vyrewatch Sentinels",
	tags = {"vyrewatch", "sentinel", "vyre", "darkmeyer", "blood shard", "prayer", "potion", "kph"}
)
public class SentinelHelperPlugin extends Plugin
{
	private static final String SENTINEL = "Vyrewatch Sentinel";

	private static final int DARKMEYER_WEST = 14388;
	private static final int DARKMEYER_EAST = 14644;
	// The southern edge of Darkmeyer spills into the top of this Meiyerditch region.
	private static final int MEIYERDITCH_NORTH = 14387;
	private static final int DARKMEYER_SOUTH_EDGE_Y = 3320;

	@Inject
	private Client client;

	@Inject
	private SentinelHelperConfig config;

	@Inject
	private Notifier notifier;

	@Inject
	private ItemManager itemManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private FlashOverlay flashOverlay;

	@Inject
	private SessionOverlay sessionOverlay;

	private final KillTracker tracker = new KillTracker();
	private final BoostTracker boostTracker = new BoostTracker();

	private boolean active;
	private boolean prayerLow;
	private long prayerLowSince;
	private long shardFlashStart;
	private long repotTime;
	private long valuableDropTime;
	private String valuableDropName;
	private long valuableDropValue;
	private boolean wearingVyreGear;

	@Override
	protected void startUp()
	{
		deactivate();
		tracker.reset();
		overlayManager.add(flashOverlay);
		overlayManager.add(sessionOverlay);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(flashOverlay);
		overlayManager.remove(sessionOverlay);
		deactivate();
	}

	@Provides
	SentinelHelperConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SentinelHelperConfig.class);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
		{
			deactivate();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		Player player = client.getLocalPlayer();
		if (player == null || !isInDarkmeyer(player.getWorldLocation()))
		{
			if (active)
			{
				deactivate();
			}
			return;
		}

		active = true;
		long now = System.currentTimeMillis();
		tracker.update(now, config.idleMinutes() * 60_000L);
		wearingVyreGear = VyreGear.isFullSet(client.getItemContainer(InventoryID.WORN));

		boolean low = config.prayerFlash() && client.getBoostedSkillLevel(Skill.PRAYER) < config.prayerThreshold();
		if (low && !prayerLow)
		{
			prayerLowSince = now;
		}
		prayerLow = low;

		checkBoosts(now);
	}

	private void checkBoosts(long now)
	{
		Map<Skill, Integer> boosts = new EnumMap<>(Skill.class);
		for (Skill skill : BoostTracker.WATCHED)
		{
			boosts.put(skill, client.getBoostedSkillLevel(skill) - client.getRealSkillLevel(skill));
		}

		if (boostTracker.update(boosts, config.repotThreshold()))
		{
			repotTime = now;
			notifier.notify(config.repotNotification(), "Your combat potion is wearing off, time to repot!");
		}
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		Actor actor = event.getActor();
		if (active && event.getHitsplat().isMine() && actor instanceof NPC && isSentinel(actor.getName()))
		{
			tracker.activity(System.currentTimeMillis());
		}
	}

	@Subscribe
	public void onServerNpcLoot(ServerNpcLoot event)
	{
		if (!active)
		{
			return;
		}

		if (isSentinel(event.getComposition().getName()))
		{
			tracker.kill(System.currentTimeMillis());
			tracker.loot(event.getItems().stream().mapToLong(this::value).sum());
			checkValuable(event.getItems());
		}

		// Not limited to sentinels, so shards pickpocketed from vyres alert as well.
		int shards = event.getItems().stream()
			.filter(item -> item.getId() == ItemID.BLOOD_SHARD)
			.mapToInt(ItemStack::getQuantity)
			.sum();
		if (shards > 0)
		{
			tracker.shard(shards);
			alertShard();
		}
	}

	private long value(ItemStack item)
	{
		int id = item.getId();
		long price = config.priceType() == PriceType.HIGH_ALCHEMY && id != ItemID.COINS
			? itemManager.getItemComposition(id).getHaPrice()
			: itemManager.getItemPrice(id);
		return price * item.getQuantity();
	}

	/**
	 * Alert for the most valuable drop above the threshold. Shards have their own alert.
	 */
	private void checkValuable(Collection<ItemStack> items)
	{
		ItemStack best = null;
		long bestValue = config.valuableThreshold();
		for (ItemStack item : items)
		{
			long value = value(item);
			if (item.getId() != ItemID.BLOOD_SHARD && value > bestValue)
			{
				best = item;
				bestValue = value;
			}
		}

		if (best == null)
		{
			return;
		}

		String name = itemManager.getItemComposition(best.getId()).getName();
		valuableDropName = best.getQuantity() > 1 ? best.getQuantity() + " x " + name : name;
		valuableDropValue = bestValue;
		valuableDropTime = System.currentTimeMillis();
		notifier.notify(config.valuableNotification(),
			"Valuable drop: " + valuableDropName + " (" + QuantityFormatter.formatNumber(bestValue) + " gp)");
	}

	private void alertShard()
	{
		shardFlashStart = System.currentTimeMillis();
		notifier.notify(config.shardNotification(), "You received a blood shard!");
		if (config.shardSound())
		{
			client.playSoundEffect(SoundEffectID.GODWARS_ARMADYL_AVATAR_ATTACK);
		}
	}

	private void deactivate()
	{
		active = false;
		prayerLow = false;
		shardFlashStart = 0;
		valuableDropTime = 0;
		wearingVyreGear = false;
		boostTracker.reset();
		tracker.suspend();
	}

	static boolean isInDarkmeyer(WorldPoint point)
	{
		int region = point.getRegionID();
		return region == DARKMEYER_WEST
			|| region == DARKMEYER_EAST
			|| (region == MEIYERDITCH_NORTH && point.getY() >= DARKMEYER_SOUTH_EDGE_Y);
	}

	private static boolean isSentinel(String name)
	{
		return name != null && SENTINEL.equalsIgnoreCase(Text.removeTags(name));
	}

	boolean isActive()
	{
		return active;
	}

	boolean isPrayerLow()
	{
		return prayerLow;
	}

	long getPrayerLowSince()
	{
		return prayerLowSince;
	}

	long getShardFlashStart()
	{
		return shardFlashStart;
	}

	boolean isRepotNeeded()
	{
		return boostTracker.isExpired();
	}

	long getRepotTime()
	{
		return repotTime;
	}

	long getValuableDropTime()
	{
		return valuableDropTime;
	}

	String getValuableDropName()
	{
		return valuableDropName;
	}

	long getValuableDropValue()
	{
		return valuableDropValue;
	}

	boolean isWearingVyreGear()
	{
		return wearingVyreGear;
	}

	boolean isGearWarning()
	{
		switch (config.gearWarning())
		{
			case WEARING:
				return wearingVyreGear;
			case NOT_WEARING:
				return !wearingVyreGear;
			default:
				return false;
		}
	}

	KillTracker getTracker()
	{
		return tracker;
	}
}
