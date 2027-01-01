package com.sentinelhelper;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.inject.Provides;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.TileItem;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.ItemSpawned;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SoundEffectID;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.events.ServerNpcLoot;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.QuantityFormatter;
import net.runelite.client.util.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@PluginDescriptor(
	name = "Sentinel Heartbeat",
	description = "Low prayer heartbeat, kills per hour and blood shard alerts for Vyrewatch Sentinels",
	tags = {"vyrewatch", "sentinel", "vyre", "darkmeyer", "blood shard", "prayer", "potion", "kph"}
)
public class SentinelHelperPlugin extends Plugin
{
	private static final Logger log = LoggerFactory.getLogger(SentinelHelperPlugin.class);

	private static final String TALLY_KEY = "shardTally";
	private static final String SENTINEL = "Vyrewatch Sentinel";

	private static final int DARKMEYER_WEST = 14388;
	private static final int DARKMEYER_EAST = 14644;
	// The southern edge of Darkmeyer spills into the top of this Meiyerditch region.
	private static final int MEIYERDITCH_NORTH = 14387;
	private static final int DARKMEYER_SOUTH_EDGE_Y = 3320;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ConfigManager configManager;

	@Inject
	private Gson gson;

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
	private final ActivityWatch activity = new ActivityWatch();
	private final LootWatch lootWatch = new LootWatch();

	// Null until an account's profile is loaded
	private ShardTally tally;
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
		clientThread.invoke(this::loadTally);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(flashOverlay);
		overlayManager.remove(sessionOverlay);
		deactivate();
		tally = null;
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
		checkLoot(now);
		tracker.update(now, config.idleMinutes() * 60_000L);
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		wearingVyreGear = VyreGear.isFullSet(worn);
		activity.updateWeapon(ActivityWatch.isWieldingVampyreWeapon(worn), now);

		boolean low = config.prayerFlash() && isFighting() && client.getBoostedSkillLevel(Skill.PRAYER) < config.prayerThreshold();
		if (low && !prayerLow)
		{
			prayerLowSince = now;
		}
		prayerLow = low;

		checkBoosts(now);
	}

	private void checkLoot(long now)
	{
		ItemContainer container = client.getItemContainer(InventoryID.INV);
		Map<Integer, Integer> inventory = new HashMap<>();
		if (container != null)
		{
			for (Item item : container.getItems())
			{
				if (item.getId() >= 0)
				{
					inventory.merge(item.getId(), item.getQuantity(), Integer::sum);
				}
			}
		}

		Map<Integer, Integer> loot = lootWatch.update(inventory, now);
		if (!loot.isEmpty())
		{
			tracker.activity(now);
			loot.forEach((id, quantity) -> tracker.loot(value(id, quantity)));
		}
	}

	@Subscribe
	public void onItemSpawned(ItemSpawned event)
	{
		Player player = client.getLocalPlayer();
		if (active && player != null)
		{
			TileItem item = event.getItem();
			WorldPoint point = event.getTile().getWorldLocation();
			lootWatch.spawn(item.getId(), item.getQuantity(), point, point.distanceTo(player.getWorldLocation()) <= 2);
		}
	}

	@Subscribe
	public void onItemDespawned(ItemDespawned event)
	{
		if (active)
		{
			TileItem item = event.getItem();
			lootWatch.despawn(item.getId(), item.getQuantity(), event.getTile().getWorldLocation());
		}
	}

	private static boolean isGroundItem(MenuAction action)
	{
		switch (action)
		{
			case GROUND_ITEM_FIRST_OPTION:
			case GROUND_ITEM_SECOND_OPTION:
			case GROUND_ITEM_THIRD_OPTION:
			case GROUND_ITEM_FOURTH_OPTION:
			case GROUND_ITEM_FIFTH_OPTION:
			// Telekinetic Grab
			case WIDGET_TARGET_ON_GROUND_ITEM:
				return true;
			default:
				return false;
		}
	}

	private void checkBoosts(long now)
	{
		if (!isFighting())
		{
			boostTracker.reset();
			return;
		}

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
			long now = System.currentTimeMillis();
			tracker.activity(now);
			activity.hitSentinel(now);
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!active)
		{
			return;
		}

		if ("Pickpocket".equals(event.getMenuOption()))
		{
			activity.pickpocket(System.currentTimeMillis());
		}
		else if (isGroundItem(event.getMenuAction()))
		{
			lootWatch.click(event.getId(), System.currentTimeMillis());
		}
	}

	@Subscribe
	public void onServerNpcLoot(ServerNpcLoot event)
	{
		if (!active)
		{
			return;
		}

		// Not limited to sentinels, so shards pickpocketed from vyres alert as well.
		int shards = event.getItems().stream()
			.filter(item -> item.getId() == ItemID.BLOOD_SHARD)
			.mapToInt(ItemStack::getQuantity)
			.sum();

		if (isSentinel(event.getComposition().getName()))
		{
			tracker.kill(System.currentTimeMillis());
			tracker.drop(event.getItems().stream().mapToLong(this::value).sum());
			checkValuable(event.getItems());
			recordKill(shards);
		}

		if (shards > 0)
		{
			tracker.shard(shards);
			alertShard();
		}
	}

	private void recordKill(int shards)
	{
		if (tally == null)
		{
			return;
		}

		tally.kill(shards);
		if (shards > 0)
		{
			configManager.setConfiguration(SentinelHelperConfig.GROUP, SentinelHelperConfig.EXTRA_STREAK, 0);
		}
		saveTally();
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		clientThread.invoke(this::loadTally);
	}

	private void loadTally()
	{
		tally = null;
		if (configManager.getRSProfileKey() == null)
		{
			return;
		}

		String json = configManager.getRSProfileConfiguration(SentinelHelperConfig.GROUP, TALLY_KEY);
		if (json != null)
		{
			try
			{
				tally = gson.fromJson(json, ShardTally.class);
			}
			catch (JsonSyntaxException ex)
			{
				log.warn("Unable to read saved sentinel kills", ex);
			}
		}

		if (tally == null)
		{
			// First time on this account, so start from what the Loot Tracker already has.
			tally = new ShardTally();
			importLootTracker();
		}
	}

	void importLootTracker()
	{
		if (tally == null)
		{
			return;
		}

		try
		{
			String json = configManager.getRSProfileConfiguration("loottracker", "drops_NPC_" + SENTINEL);
			LootTrackerRecord record = json == null ? null : gson.fromJson(json, LootTrackerRecord.class);
			if (record != null)
			{
				tally.merge(record.kills, record.quantityOf(ItemID.BLOOD_SHARD));
			}
		}
		catch (JsonSyntaxException ex)
		{
			log.debug("Skipping unreadable loot tracker record", ex);
		}
		saveTally();
	}

	private void saveTally()
	{
		configManager.setRSProfileConfiguration(SentinelHelperConfig.GROUP, TALLY_KEY, gson.toJson(tally));
	}

	private long value(ItemStack item)
	{
		return value(item.getId(), item.getQuantity());
	}

	private long value(int id, int quantity)
	{
		long price = config.priceType() == PriceType.HIGH_ALCHEMY && id != ItemID.COINS
			? itemManager.getItemComposition(id).getHaPrice()
			: itemManager.getItemPrice(id);
		return price * quantity;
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
		activity.reset();
		lootWatch.reset();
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

	ShardTally getTally()
	{
		return tally;
	}

	int getStreak()
	{
		return tally.getSinceShard() + config.extraStreak();
	}

	boolean isActive()
	{
		return active;
	}

	boolean isFighting()
	{
		return !config.onlyWhileFighting() || activity.isFighting(System.currentTimeMillis());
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
