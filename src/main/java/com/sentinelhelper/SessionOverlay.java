package com.sentinelhelper;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.MenuAction;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;
import net.runelite.client.util.QuantityFormatter;

class SessionOverlay extends OverlayPanel
{
	private static final long VALUABLE_SHOW_MILLIS = 10_000;

	private final SentinelHelperPlugin plugin;
	private final SentinelHelperConfig config;

	@Inject
	SessionOverlay(SentinelHelperPlugin plugin, SentinelHelperConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
		addMenuEntry(MenuAction.RUNELITE_OVERLAY, "Reset", "Sentinel session", e -> plugin.getTracker().reset());
		addMenuEntry(MenuAction.RUNELITE_OVERLAY, "Import from Loot Tracker", "Sentinel kills", e -> plugin.importLootTracker());
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		boolean gearWarning = plugin.isGearWarning();
		if (!plugin.isActive() || !plugin.isFighting() || (!config.showPanel() && !gearWarning))
		{
			return null;
		}

		panelComponent.getChildren().add(TitleComponent.builder()
			.text("Sentinels")
			.build());

		if (config.showPanel())
		{
			KillTracker tracker = plugin.getTracker();
			line("Kills", String.valueOf(tracker.getKills()), Color.WHITE);
			line("Kills/hr", String.valueOf(tracker.getKillsPerHour()), Color.WHITE);
			if (config.showGp())
			{
				line("GP", QuantityFormatter.quantityToStackSize(tracker.getGp(config.gpSource())), Color.WHITE);
				line("GP/hr", QuantityFormatter.quantityToStackSize(tracker.getGpPerHour(config.gpSource())), Color.WHITE);
			}
			line("Shards", String.valueOf(tracker.getShards()), Color.WHITE);
			ShardTally tally = plugin.getTally();
			if (config.showOdds() && tally != null)
			{
				int streak = plugin.getStreak();
				boolean exact = tally.isStreakKnown() || config.extraStreak() > 0;
				line("Total kills", QuantityFormatter.formatNumber(tally.getKills()), Color.WHITE);
				line("Total shards", QuantityFormatter.formatNumber(tally.getShards()), Color.WHITE);
				line("Since shard", QuantityFormatter.formatNumber(streak) + (exact ? "" : "+"), Color.WHITE);
				line("Chance by now", percent(ShardTally.chanceWithin(streak)), Color.YELLOW);
			}
			line("Time", formatTime(tracker.getActiveMillis()), tracker.isRunning() ? Color.WHITE : Color.GRAY);
		}

		if (config.showPanel() && config.valuableInPanel()
			&& System.currentTimeMillis() - plugin.getValuableDropTime() < VALUABLE_SHOW_MILLIS)
		{
			line(plugin.getValuableDropName(), QuantityFormatter.quantityToStackSize(plugin.getValuableDropValue()), Color.GREEN);
		}

		if (config.showPanel() && config.repotInPanel() && plugin.isRepotNeeded())
		{
			line("Potion", "Repot", Color.RED);
		}

		if (gearWarning)
		{
			line("Vyre gear", plugin.isWearingVyreGear() ? "Worn" : "Not worn", Color.RED);
		}

		return super.render(graphics);
	}

	private void line(String left, String right, Color rightColor)
	{
		panelComponent.getChildren().add(LineComponent.builder()
			.left(left)
			.right(right)
			.rightColor(rightColor)
			.build());
	}

	static String percent(double chance)
	{
		return String.format("%.1f%%", chance * 100);
	}

	private static String formatTime(long millis)
	{
		long seconds = millis / 1000;
		return String.format("%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
	}
}
