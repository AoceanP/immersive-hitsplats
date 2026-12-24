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
import com.immersivehitsplats.kit.paint.Fades;
import com.immersivehitsplats.kit.paint.HdPainter;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** A small plus sign with a dark edge that drifts up beside you when you heal. */
final class PlusSign extends Light
{
	private static final double DARK_SHARE = 0.3;

	private final Vec from;
	private final double climb;
	private final double size;
	private final double phase;
	private final int rgb;

	/** climb is how fast it rises, and size is half its width in pixels. */
	PlusSign(Vec from, double climb, double life, double size, double phase, int rgb)
	{
		super(life);
		this.from = Checks.notNull(from, "from");
		this.climb = climb;
		this.size = Checks.above(size, 0, "size");
		this.phase = phase;
		this.rgb = rgb;
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D on = painter.project(from.x, from.y, from.z + climb * age());
		if (on == null)
		{
			return;
		}
		double seen = Fades.fade(age() / life(), 0.15, 0.55);
		double arm = size * Motion.smooth(age() / 0.15);
		double x = on.getX() + Math.sin(age() * 3 + phase) * 1.5;
		painter.soft(g, x, on.getY(), arm * 2.4, rgb, seen * 0.35);
		cross(g, x, on.getY(), arm, 1, Colours.colour(Colours.shade(rgb, DARK_SHARE), seen));
		cross(g, x, on.getY(), arm, 0, Colours.colour(HdBits.paler(rgb, 0.25), seen));
	}

	/** Paints a plus sign that is this much bigger all round. */
	private static void cross(Graphics2D g, double x, double y, double arm, double more, Color colour)
	{
		double thick = arm * 0.32 + more;
		double reach = arm + more;
		g.setColor(colour);
		g.fill(new Rectangle2D.Double(x - reach, y - thick, reach * 2, thick * 2));
		g.fill(new Rectangle2D.Double(x - thick, y - reach, thick * 2, reach * 2));
	}
}
