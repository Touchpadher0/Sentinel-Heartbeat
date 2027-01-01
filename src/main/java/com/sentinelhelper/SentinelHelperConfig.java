package com.sentinelhelper;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Notification;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(SentinelHelperConfig.GROUP)
public interface SentinelHelperConfig extends Config
{
	String GROUP = "sentinelhelper";
	String EXTRA_STREAK = "extraStreak";

	@ConfigSection(name = "Low prayer", description = "Heartbeat flash when prayer is low", position = 0)
	String PRAYER = "prayer";

	@ConfigSection(name = "Blood shard", description = "Alerts for blood shard drops", position = 1)
	String SHARD = "shard";

	@ConfigSection(name = "Valuable drops", description = "Alerts for other sentinel drops worth a set amount", position = 2)
	String VALUABLE = "valuable";

	@ConfigSection(name = "Repot reminder", description = "Alerts when your combat potion wears off", position = 3)
	String REPOT = "repot";

	@ConfigSection(name = "Session panel", description = "Kills per hour and gear check", position = 4)
	String PANEL = "panel";

	@ConfigItem(keyName = "prayerFlash", name = "Heartbeat flash", description = "Pulse the screen like a heartbeat when prayer is low", position = 0, section = PRAYER)
	default boolean prayerFlash()
	{
		return true;
	}

	@Range(min = 1, max = 99)
	@ConfigItem(keyName = "prayerThreshold", name = "Flash below", description = "Flash when your prayer points are below this number", position = 1, section = PRAYER)
	default int prayerThreshold()
	{
		return 15;
	}

	@Range(min = 30, max = 90)
	@ConfigItem(keyName = "heartRate", name = "Beats per minute", description = "Speed of the heartbeat", position = 2, section = PRAYER)
	default int heartRate()
	{
		return 60;
	}

	@Alpha
	@ConfigItem(keyName = "prayerColor", name = "Flash color", description = "Color and maximum opacity of the heartbeat", position = 3, section = PRAYER)
	default Color prayerColor()
	{
		return new Color(200, 0, 0, 110);
	}

	@ConfigItem(keyName = "shardNotification", name = "Notification", description = "Send a window notification when a blood shard drops", position = 0, section = SHARD)
	default Notification shardNotification()
	{
		return Notification.ON;
	}

	@ConfigItem(keyName = "shardSound", name = "Armadyl crossbow sound", description = "Play the Armadyl crossbow special attack sound. Uses your in-game sound effect volume", position = 1, section = SHARD)
	default boolean shardSound()
	{
		return true;
	}

	@ConfigItem(keyName = "shardFlash", name = "Screen flash", description = "Flash the screen when a blood shard drops", position = 2, section = SHARD)
	default boolean shardFlash()
	{
		return true;
	}

	@Range(min = 1, max = 30)
	@Units(Units.SECONDS)
	@ConfigItem(keyName = "shardFlashSeconds", name = "Flash duration", description = "How long the blood shard flash lasts", position = 3, section = SHARD)
	default int shardFlashSeconds()
	{
		return 5;
	}

	@Alpha
	@ConfigItem(keyName = "shardColor", name = "Flash color", description = "Color and maximum opacity of the blood shard flash", position = 4, section = SHARD)
	default Color shardColor()
	{
		return new Color(255, 200, 0, 110);
	}

	@ConfigItem(keyName = "valuableFlash", name = "Screen flash", description = "Briefly flash the screen when a sentinel drops something valuable", position = 0, section = VALUABLE)
	default boolean valuableFlash()
	{
		return true;
	}

	@Range(min = 1)
	@Units(" gp")
	@ConfigItem(keyName = "valuableThreshold", name = "Worth more than", description = "Alert when a drop is worth more than this. Stacks count as their total value, using the price type set under Session panel", position = 1, section = VALUABLE)
	default int valuableThreshold()
	{
		return 3000;
	}

	@Alpha
	@ConfigItem(keyName = "valuableColor", name = "Flash color", description = "Color and maximum opacity of the valuable drop flash", position = 2, section = VALUABLE)
	default Color valuableColor()
	{
		return new Color(0, 200, 80, 90);
	}

	@ConfigItem(keyName = "valuableInPanel", name = "Show drop in panel", description = "Show the item and its value in the session panel for 10 seconds", position = 3, section = VALUABLE)
	default boolean valuableInPanel()
	{
		return true;
	}

	@ConfigItem(keyName = "valuableNotification", name = "Notification", description = "Send a window notification for valuable drops", position = 4, section = VALUABLE)
	default Notification valuableNotification()
	{
		return Notification.OFF;
	}

	@ConfigItem(keyName = "repotFlash", name = "Screen flash", description = "Flash the screen for 5 seconds when an attack, strength, ranged or magic boost wears off", position = 0, section = REPOT)
	default boolean repotFlash()
	{
		return true;
	}

	@ConfigItem(keyName = "repotNotification", name = "Notification", description = "Send a window notification when your boost wears off", position = 1, section = REPOT)
	default Notification repotNotification()
	{
		return Notification.ON;
	}

	@Range(max = 20)
	@ConfigItem(keyName = "repotThreshold", name = "Remind at boost of", description = "Remind you when your boost drops to this many levels. 0 means fully worn off", position = 2, section = REPOT)
	default int repotThreshold()
	{
		return 0;
	}

	@Alpha
	@ConfigItem(keyName = "repotColor", name = "Flash color", description = "Color and maximum opacity of the repot flash", position = 3, section = REPOT)
	default Color repotColor()
	{
		return new Color(0, 120, 255, 100);
	}

	@ConfigItem(keyName = "repotInPanel", name = "Show in panel", description = "Show a repot line in the session panel until you drink another dose", position = 4, section = REPOT)
	default boolean repotInPanel()
	{
		return true;
	}

	@ConfigItem(keyName = "onlyWhileFighting", name = "Only while fighting", description = "Only show the panel and the prayer and repot alerts while you wield a weapon that can hurt sentinels or have hit one recently. Hides while pickpocketing vyres", position = -1)
	default boolean onlyWhileFighting()
	{
		return true;
	}

	@ConfigItem(keyName = "showPanel", name = "Show panel", description = "Show kills, kills per hour, shards and time", position = 0, section = PANEL)
	default boolean showPanel()
	{
		return true;
	}

	@ConfigItem(keyName = "showGp", name = "Show gp", description = "Show your gp and gp per hour for this session", position = 1, section = PANEL)
	default boolean showGp()
	{
		return true;
	}

	@ConfigItem(keyName = "gpSource", name = "GP counts", description = "What I loot: everything you pick up off the ground in Darkmeyer, including other players' drops. My kills' drops: everything your own kills drop, picked up or not", position = 2, section = PANEL)
	default GpSource gpSource()
	{
		return GpSource.LOOTED;
	}

	@ConfigItem(keyName = "priceType", name = "Price items by", description = "Which price to use for drops and loot. Changing it only affects new ones", position = 3, section = PANEL)
	default PriceType priceType()
	{
		return PriceType.GRAND_EXCHANGE;
	}

	@ConfigItem(keyName = "showOdds", name = "Show shard odds", description = "Show lifetime sentinel kills, kills since your last blood shard, and the chance of having had one by now", position = 4, section = PANEL)
	default boolean showOdds()
	{
		return true;
	}

	@Range(max = 1000000)
	@ConfigItem(keyName = EXTRA_STREAK, name = "Add to dry streak", description = "Kills since your last blood shard that were not tracked, for example from mobile. Resets when you get a shard", position = 5, section = PANEL)
	default int extraStreak()
	{
		return 0;
	}

	@Range(min = 1, max = 30)
	@Units(Units.MINUTES)
	@ConfigItem(keyName = "idleMinutes", name = "Pause after", description = "Pause the kills and gp per hour timer after this long without fighting or looting", position = 6, section = PANEL)
	default int idleMinutes()
	{
		return 2;
	}

	@ConfigItem(keyName = "gearWarning", name = "Vyre gear warning", description = "Warn about a full vyre noble set (top, legs and shoes), which stops sentinels attacking you", position = 7, section = PANEL)
	default GearWarning gearWarning()
	{
		return GearWarning.WEARING;
	}
}
