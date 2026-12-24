/*
 * Copyright (c) 2026, AoceanP <https://github.com/AoceanP>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.immersivehitsplats;

import com.immersivehitsplats.kit.core.Motion;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: The Edge pulse: a soft colour that fades in and out around the edges of the game view.
 * FUNCTION: pulse() starts one in a colour and strength, unless another started less than COOLDOWN_SECONDS ago.
 * render() draws four soft gradients, one from each edge of the 3D view inward, at the strength alpha() gives for
 * how far through its life the pulse is, or one soft frame with round corners (SoftFrame) in the HD look. It sits
 * above the scene but under the game's interface.
 * WHY: A big hit on you, a big heal or venom setting in should be felt, without hiding or changing any hitsplat.
 * The cooldown keeps it to at most 1 / COOLDOWN_SECONDS pulses a second, well under the 3 flashes a second that
 * photosensitivity guidance warns about, and every pulse fades smoothly instead of switching on and off.
 * PRE: pulse() and render() both run on the client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
class EdgePulseOverlay extends Overlay
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(EdgePulseOverlay.class);

	/** How long one pulse lasts, in seconds, and the part of it spent fading in. */
	static final double PULSE_SECONDS = 0.7;
	static final double FADE_IN_PART = 0.25;
	/** A new pulse can't start sooner than this after the last one: at most 2.5 a second. */
	static final double COOLDOWN_SECONDS = 0.4;
	/** The most solid a pulse gets at the very edge (0 to 1): a strong pulse, and a gentle one for damage over time. */
	static final double STRONG = 0.35;
	static final double GENTLE = 0.2;
	/** How far in from each edge the colour reaches, as a fraction of the view's shorter side. */
	static final double DEPTH_PART = 0.12;
	/** The most an alpha can be, as a colour channel. */
	static final int MAX_ALPHA = 255;
	/** Nanoseconds in a second. */
	static final double NANOS_PER_SECOND = 1e9;

	private final Client client;
	private final ImmersiveHitsplatsConfig config;
	// The pulse showing now: its colour as 0xRRGGBB, its strength, and when it started (seconds), or NaN for none.
	private int rgb;
	private double strength;
	private double startedAt = Double.NaN;

	/**
	 * WHAT: Sets the overlay up to draw over the game view.
	 * FUNCTION: OverlayPosition.DYNAMIC and OverlayLayer.ABOVE_SCENE draw it over the 3D world but under the interface,
	 * and PRIORITY_LOW keeps it under RuneLite's more important overlays.
	 * WHY: The pulse belongs around the world, never over your inventory or chat.
	 * PRE: Made by RuneLite's injector.
	 * POST: The overlay is ready; it draws once the plugin adds it to the overlay manager.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	@Inject
	EdgePulseOverlay(Client client, ImmersiveHitsplatsConfig config)
	{
		this.client = client;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(Overlay.PRIORITY_LOW);
	}

	/**
	 * WHAT: Whether a new pulse may start now.
	 * FUNCTION: True when nothing has pulsed yet (lastStart is NaN) or at least COOLDOWN_SECONDS have passed.
	 * WHY: This is what keeps the pulse from ever flashing quickly. Kept static so it can be tested.
	 * PRE: Both times are in seconds on the same clock.
	 * POST: Nothing changes.
	 * RETURN: true when a pulse may start
	 * THROWS: Nothing.
	 */
	static boolean mayStart(double now, double lastStart)
	{
		return Double.isNaN(lastStart) || now - lastStart >= COOLDOWN_SECONDS;
	}

	/**
	 * WHAT: How solid a pulse is, part way through its life.
	 * FUNCTION: It rises smoothly to peak over the first FADE_IN_PART, then falls smoothly back to 0, using
	 * Motion.smooth() for both. Outside 0..1 it's 0.
	 * WHY: A smooth swell and fade is gentle on the eyes; a hard on/off would be a flash. Kept static for tests.
	 * PRE: life is 0..1 through the pulse; peak is 0..1.
	 * POST: Nothing changes.
	 * RETURN: the alpha, 0 to peak
	 * THROWS: Nothing.
	 */
	static double alpha(double life, double peak)
	{
		if (!(life >= 0 && life < 1))
		{
			return 0;
		}
		double shape = life < FADE_IN_PART ? Motion.smooth(life / FADE_IN_PART)
			: 1 - Motion.smooth((life - FADE_IN_PART) / (1 - FADE_IN_PART));
		return peak * shape;
	}

	/**
	 * WHAT: Starts a pulse.
	 * FUNCTION: If mayStart() allows it, it stores the colour, the strength (clamped to 0..1) and the start time.
	 * Otherwise the pulse already showing carries on.
	 * WHY: The plugin calls this for big hits on you, big heals and damage over time.
	 * PRE: Client thread. rgb is 0xRRGGBB.
	 * POST: A pulse is showing, or the call was ignored because of the cooldown.
	 * RETURN: true if it started
	 * THROWS: IllegalArgumentException if strength isn't a number.
	 */
	boolean pulse(int rgb, double strength)
	{
		if (Double.isNaN(strength))
		{
			throw new IllegalArgumentException("strength must be a number");
		}
		double now = System.nanoTime() / NANOS_PER_SECOND;
		if (!mayStart(now, startedAt))
		{
			return false;
		}
		this.rgb = rgb;
		this.strength = Math.max(0, Math.min(1, strength));
		startedAt = now;
		return true;
	}

	/**
	 * WHAT: Stops any pulse showing.
	 * FUNCTION: Forgets the start time, so nothing draws.
	 * WHY: Logging out, hopping or turning Edge pulse off should leave nothing on screen.
	 * PRE: Client thread.
	 * POST: Nothing is drawn until the next pulse.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		startedAt = Double.NaN;
	}

	/**
	 * WHAT: Draws the pulse, if one is showing.
	 * FUNCTION: It works out how far through its life the pulse is and its alpha(). If that's above 0 it reads the 3D
	 * view's position and size from the client. The HD look paints a SoftFrame there. The original look paints a
	 * GradientPaint from each edge inward, DEPTH_PART of the shorter side deep. Anything unexpected is caught and
	 * logged at debug level, and that frame's pulse is skipped.
	 * WHY: RuneLite calls this every frame.
	 * PRE: Client thread. g is the game's graphics.
	 * POST: The pulse is drawn, or nothing is.
	 * RETURN: null, because this overlay doesn't take up a box of its own
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	@Override
	public Dimension render(Graphics2D g)
	{
		if (Double.isNaN(startedAt))
		{
			return null;
		}
		Paint oldPaint = g.getPaint();
		try
		{
			double life = (System.nanoTime() / NANOS_PER_SECOND - startedAt) / PULSE_SECONDS;
			double a = alpha(life, strength);
			if (life >= 1)
			{
				startedAt = Double.NaN;
			}
			if (a <= 0)
			{
				return null;
			}
			int x = client.getViewportXOffset();
			int y = client.getViewportYOffset();
			int w = client.getViewportWidth();
			int h = client.getViewportHeight();
			if (w <= 0 || h <= 0)
			{
				return null;
			}
			if (config.hdLook())
			{
				SoftFrame.draw(g, new Rectangle(x, y, w, h), rgb, a);
				return null;
			}
			int depth = Math.max(1, (int) Math.round(Math.min(w, h) * DEPTH_PART));
			Color edge = new Color((rgb >> SplatOverlay.RED_SHIFT) & SplatOverlay.CHANNEL_MASK,
				(rgb >> SplatOverlay.GREEN_SHIFT) & SplatOverlay.CHANNEL_MASK, rgb & SplatOverlay.CHANNEL_MASK,
				(int) Math.round(MAX_ALPHA * a));
			Color clear = new Color(edge.getRed(), edge.getGreen(), edge.getBlue(), 0);
			g.setPaint(new GradientPaint(x, y, edge, x, y + depth, clear));
			g.fillRect(x, y, w, depth);
			g.setPaint(new GradientPaint(x, y + h, edge, x, y + h - depth, clear));
			g.fillRect(x, y + h - depth, w, depth);
			g.setPaint(new GradientPaint(x, y, edge, x + depth, y, clear));
			g.fillRect(x, y, depth, h);
			g.setPaint(new GradientPaint(x + w, y, edge, x + w - depth, y, clear));
			g.fillRect(x + w - depth, y, depth, h);
		}
		catch (RuntimeException e)
		{
			LOG.debug("Skipped drawing the edge pulse after an error", e);
			startedAt = Double.NaN;
		}
		finally
		{
			g.setPaint(oldPaint);
		}
		return null;
	}
}
