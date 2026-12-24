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
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/** Venom that gathers under a number, stretches, lets go and lands on the ground. */
final class OozeDrip extends Light
{
	/** A drip that never lands is taken away after this long. */
	private static final double LONGEST_LIFE = 3;
	private static final int DARK_GREEN = 0x1B3D24;
	private static final int EDGE_GREEN = 0x4FA56A;
	private static final int SHINE_GREEN = 0xBFF5CF;
	private static final BasicStroke RIM_LINE = new BasicStroke(0.9f);

	private final HdBits bits;
	private final Mark mark;
	private final double angle;
	private final double hold;
	private final double size;
	private Vec at;
	private double fall;

	/** It hangs at this angle under the number for hold seconds. size is in pixels. */
	OozeDrip(HdBits bits, Mark mark, double angle, double hold, double size)
	{
		super(LONGEST_LIFE);
		this.bits = Checks.notNull(bits, "bits");
		this.mark = Checks.notNull(mark, "mark");
		this.angle = angle;
		this.hold = Checks.above(hold, 0, "hold");
		this.size = Checks.above(size, 0, "size");
		at = mark.edge(angle, Mark.NUMBER_EDGE + 1);
	}

	@Override
	void move(double dt)
	{
		if (age() <= hold)
		{
			Vec edge = mark.edge(angle, Mark.NUMBER_EDGE + 1);
			at = new Vec(edge.x, edge.y, edge.z - 6 * age());
			return;
		}
		fall += 520 * dt;
		at = new Vec(at.x, at.y, at.z - fall * dt);
		if (at.z < 0)
		{
			lastUntil(age());
			Vec floor = new Vec(at.x, at.y, 0);
			bits.light(new FloorStain(floor, 8, bits.between(0, 2 * Math.PI), DARK_GREEN));
			bits.ring(floor, 2, 11, 0.35, 0.5, 1, EDGE_GREEN);
		}
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D on = painter.project(at.x, at.y, at.z);
		if (on == null || at.z < 0)
		{
			return;
		}
		double hang = Motion.clamp(age() / hold);
		double r = size * (0.5 + 0.5 * hang);
		double tail = age() < hold ? r * (1 + 2.4 * hang * hang) : r * 2.6;
		Path2D drip = new Path2D.Double();
		drip.moveTo(0, -tail);
		drip.quadTo(r, -r * 0.5, r, 0);
		drip.curveTo(r, r * 1.33, -r, r * 1.33, -r, 0);
		drip.quadTo(-r, -r * 0.5, 0, -tail);
		drip.closePath();
		AffineTransform before = g.getTransform();
		g.translate(on.getX(), on.getY());
		g.setColor(Colours.colour(DARK_GREEN, 1));
		g.fill(drip);
		g.setStroke(RIM_LINE);
		g.setColor(Colours.colour(EDGE_GREEN, 0.9));
		g.draw(drip);
		g.setTransform(before);
		painter.dot(g, on.getX() - r * 0.3, on.getY(), r * 0.25, SHINE_GREEN, 0.9);
	}
}
