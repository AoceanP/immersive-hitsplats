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
import com.immersivehitsplats.kit.paint.Colours;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** The HD edge pulse: one soft frame that follows the corners, so they never get darker than the sides. */
final class SoftFrame
{
	/** How deep it reaches, as a part of the shorter side, and how round its corners are. */
	static final double DEPTH_PART = 0.13;
	static final double CORNER_PART = 2.2;
	/** How many steps the colour fades in. */
	private static final int FADE_STEPS = 6;

	private SoftFrame()
	{
	}

	/** Paints the frame just inside this area. */
	static void draw(Graphics2D g, Rectangle area, int rgb, double strength)
	{
		double deep = Math.min(area.width, area.height) * DEPTH_PART;
		if (!(deep >= 1) || !(strength > 0))
		{
			return;
		}
		double turn = deep * CORNER_PART;
		double left = area.getMinX();
		double top = area.getMinY();
		double right = area.getMaxX();
		double low = area.getMaxY();
		double wide = area.width - 2 * turn;
		double tall = area.height - 2 * turn;
		Color[] inwards = fade(rgb, strength, false);
		side(g, inwards, left, top, 0, deep, new Rectangle2D.Double(left + turn, top, wide, deep));
		side(g, inwards, left, low, 0, -deep, new Rectangle2D.Double(left + turn, low - deep, wide, deep));
		side(g, inwards, left, top, deep, 0, new Rectangle2D.Double(left, top + turn, deep, tall));
		side(g, inwards, right, top, -deep, 0, new Rectangle2D.Double(right - deep, top + turn, deep, tall));
		Color[] outwards = fade(rgb, strength, true);
		corner(g, outwards, left + turn, top + turn, left, top, turn);
		corner(g, outwards, right - turn, top + turn, right - turn, top, turn);
		corner(g, outwards, left + turn, low - turn, left, low - turn, turn);
		corner(g, outwards, right - turn, low - turn, right - turn, low - turn, turn);
	}

	private static void side(Graphics2D g, Color[] colours, double x, double y, double toX, double toY,
		Rectangle2D strip)
	{
		g.setPaint(new LinearGradientPaint(new Point2D.Double(x, y), new Point2D.Double(x + toX, y + toY),
			steps(0), colours));
		g.fill(strip);
	}

	/** Paints a corner: clear in the middle, and strongest where it's turn away from it. */
	private static void corner(Graphics2D g, Color[] colours, double middleX, double middleY, double x, double y,
		double turn)
	{
		g.setPaint(new RadialGradientPaint(new Point2D.Double(middleX, middleY), (float) turn,
			steps(1 - 1 / CORNER_PART), colours));
		g.fill(new Rectangle2D.Double(x, y, turn, turn));
	}

	/** Where each step of the fade is, from this share of the way to the end. */
	private static float[] steps(double from)
	{
		float[] steps = new float[FADE_STEPS + 1];
		for (int i = 0; i <= FADE_STEPS; i++)
		{
			steps[i] = (float) (from + (1 - from) * i / FADE_STEPS);
		}
		steps[FADE_STEPS] = 1;
		return steps;
	}

	/** The colour at each step: fading away, or coming in. */
	private static Color[] fade(int rgb, double strength, boolean comingIn)
	{
		Color[] colours = new Color[FADE_STEPS + 1];
		for (int i = 0; i <= FADE_STEPS; i++)
		{
			double u = (double) i / FADE_STEPS;
			colours[i] = Colours.colour(rgb, strength * Motion.smooth(comingIn ? u : 1 - u));
		}
		return colours;
	}
}
