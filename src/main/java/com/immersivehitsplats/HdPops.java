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

import com.immersivehitsplats.kit.core.Checks;
import com.immersivehitsplats.kit.core.Motion;
import com.immersivehitsplats.kit.paint.Colours;
import com.immersivehitsplats.kit.paint.HdPainter;
import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The words over someone's head: "+20 HP", "+7 Prayer" and "MAX". They move the same way as in the original look. */
final class HdPops
{
	/** The dark edge round every letter. */
	private static final int EDGE_RGB = 0x120F0C;
	private static final BasicStroke EDGE_LINE = new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
	/** The size of the HP or Prayer picture, and how much room it gets, in pixels. */
	private static final double PICTURE_SIZE = 0.8;
	private static final double PICTURE_ROOM = 9;
	private static final double PICTURE_GAP = 3;

	/** One line of words. */
	static final class Pop
	{
		private final Spot spot;
		private final String text;
		private final int rgb;
		/** The HP or Prayer picture in front of it, or null. */
		private final BufferedImage picture;
		private final ImmersiveHitsplatsConfig.PopStyle style;
		/** Which way an Arc pop drifts: 1 is right, -1 is left. */
		private final int side;
		private final boolean max;
		private double age;
		/** Its row when several arrive together: 0 is the lowest. */
		private int lane;
		/** How many pixels higher it sits, from the Text height setting. */
		private int lift;

		Pop(Spot spot, String text, int rgb, BufferedImage picture, ImmersiveHitsplatsConfig.PopStyle style, int side,
			boolean max)
		{
			this.spot = Checks.notNull(spot, "spot");
			this.text = Checks.notNull(text, "text");
			this.rgb = rgb;
			this.picture = picture;
			this.style = Checks.notNull(style, "style");
			this.side = Checks.inRange(side, -1, 1, "side");
			this.max = max;
		}

		/** Moves it up by this many pixels, and returns it. */
		Pop raisedBy(int pixels)
		{
			lift = pixels;
			return this;
		}

		String getText()
		{
			return text;
		}

		int getLane()
		{
			return lane;
		}
	}

	private final List<Pop> pops = new ArrayList<>();

	/** Adds words. If others came less than half a second ago, these go in the lowest row that's free. */
	void add(Pop pop)
	{
		if (pops.size() >= SplatOverlay.MAX_POPS)
		{
			pops.remove(0);
		}
		int lane = 0;
		while (isTaken(pop.spot, lane))
		{
			lane++;
		}
		pop.lane = lane;
		pops.add(pop);
	}

	private boolean isTaken(Spot spot, int lane)
	{
		return pops.stream().anyMatch(pop -> pop.spot == spot && pop.lane == lane
			&& pop.age < SplatOverlay.TOGETHER_SECONDS);
	}

	void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		pops.forEach(pop -> pop.age += step);
		pops.removeIf(pop -> pop.age >= SplatOverlay.POP_SECONDS);
	}

	void draw(Graphics2D g, HdPainter painter, Font font)
	{
		g.setFont(font);
		for (Pop pop : pops)
		{
			double u = pop.age / SplatOverlay.POP_SECONDS;
			Point2D at = painter.project(pop.spot.getX(), pop.spot.getY(), pop.spot.getTall()
				+ ImmersiveHitsplatsPlugin.POP_GAP + SplatOverlay.popRise(pop.style, u));
			if (at != null)
			{
				AffineTransform before = g.getTransform();
				g.translate(at.getX() + SplatOverlay.popDrift(pop.style, u, pop.side),
					at.getY() - pop.lane * SplatOverlay.LANE_PIXELS - pop.lift);
				double size = sizeAt(pop.max, pop.age);
				g.scale(size, size);
				write(g, pop, SplatOverlay.popAlpha(u));
				g.setTransform(before);
			}
		}
	}

	/** How big words are at this age: MAX lands big and settles fast, and the others give one small bounce. */
	static double sizeAt(boolean max, double age)
	{
		return max ? 1.3 + 0.55 * (1 - Motion.smooth(age / 0.13))
			: 1 + 0.2 * Math.sin(Motion.clamp(age / 0.2) * Math.PI);
	}

	/** Paints the words in the middle: the first one in its colour and the rest nearly white. */
	private static void write(Graphics2D g, Pop pop, double strength)
	{
		if (!(strength > 0))
		{
			return;
		}
		double x = -g.getFontMetrics().stringWidth(pop.text) / 2.0;
		if (pop.picture != null)
		{
			// The picture beats once as the number lands.
			double beat = Math.sin(Motion.clamp((pop.age - 0.12) / 0.25) * Math.PI);
			Pictures.draw(g, pop.picture, x - PICTURE_ROOM, 0, PICTURE_SIZE * (1 + 0.35 * beat), strength);
			x += PICTURE_GAP;
		}
		int gap = pop.text.indexOf(' ');
		String first = gap < 0 ? pop.text : pop.text.substring(0, gap);
		word(g, first, x, HdBits.paler(pop.rgb, 0.15), strength);
		if (gap >= 0)
		{
			word(g, pop.text.substring(gap), x + g.getFontMetrics().stringWidth(first), HdBits.paler(pop.rgb, 0.6),
				strength);
		}
	}

	private static void word(Graphics2D g, String word, double x, int rgb, double strength)
	{
		Shape edge = g.getFont().createGlyphVector(g.getFontRenderContext(), word)
			.getOutline((float) x, SplatOverlay.TEXT_BASELINE);
		g.setStroke(EDGE_LINE);
		g.setColor(Colours.colour(EDGE_RGB, strength));
		g.draw(edge);
		g.setColor(Colours.colour(rgb, strength));
		g.drawString(word, (float) x, SplatOverlay.TEXT_BASELINE);
	}

	List<Pop> getPops()
	{
		return Collections.unmodifiableList(pops);
	}

	void clear()
	{
		pops.clear();
	}
}
