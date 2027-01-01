package com.sentinelhelper;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

class FlashOverlay extends Overlay
{
	private static final long VALUABLE_FLASH_MILLIS = 2_000;
	private static final long REPOT_FLASH_MILLIS = 5_000;

	private final Client client;
	private final SentinelHelperPlugin plugin;
	private final SentinelHelperConfig config;

	@Inject
	FlashOverlay(Client client, SentinelHelperPlugin plugin, SentinelHelperConfig config)
	{
		super(plugin);
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ALWAYS_ON_TOP);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!plugin.isActive())
		{
			return null;
		}

		long now = System.currentTimeMillis();

		// Only one flash shows at a time so the colors don't mix: shard, valuable drop, repot, then heartbeat.
		long shardElapsed = now - plugin.getShardFlashStart();
		if (config.shardFlash() && shardElapsed < config.shardFlashSeconds() * 1000L)
		{
			fill(graphics, config.shardColor(), Pulse.fade(shardElapsed));
		}
		else if (config.valuableFlash() && now - plugin.getValuableDropTime() < VALUABLE_FLASH_MILLIS)
		{
			fill(graphics, config.valuableColor(), Pulse.fade(now - plugin.getValuableDropTime()));
		}
		else if (config.repotFlash() && plugin.isRepotNeeded() && now - plugin.getRepotTime() < REPOT_FLASH_MILLIS)
		{
			fill(graphics, config.repotColor(), Pulse.fade(now - plugin.getRepotTime()));
		}
		else if (plugin.isPrayerLow())
		{
			fill(graphics, config.prayerColor(), Pulse.heartbeat(now - plugin.getPrayerLowSince(), config.heartRate()));
		}

		return null;
	}

	private void fill(Graphics2D graphics, Color color, double strength)
	{
		int alpha = (int) Math.round(color.getAlpha() * strength);
		if (alpha <= 0)
		{
			return;
		}

		graphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
		graphics.fillRect(0, 0, client.getCanvasWidth(), client.getCanvasHeight());
	}
}
