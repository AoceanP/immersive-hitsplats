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
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;

/** A small bubble that wobbles upwards and pops into four specks. */
final class FizzBubble extends Light
{
	private static final BasicStroke RIM_LINE = new BasicStroke(1.1f);

	private final HdBits bits;
	private final Spot spot;
	private final Vec speed;
	private final double size;
	private final double phase;
	private final int rgb;
	private Vec at;

	/** size is its radius in pixels. */
	FizzBubble(HdBits bits, Spot spot, Vec from, Vec speed, double life, double size, int rgb)
	{
		super(life);
		this.bits = Checks.notNull(bits, "bits");
		this.spot = Checks.notNull(spot, "spot");
		this.speed = Checks.notNull(speed, "speed");
		this.size = Checks.above(size, 0, "size");
		this.rgb = rgb;
		at = Checks.notNull(from, "from");
		phase = bits.between(0, 2 * Math.PI);
	}

	@Override
	void move(double dt)
	{
		Vec sway = spot.speed(Math.cos(age() * 7 + phase) * 16 * spot.near(), 0);
		at = new Vec(at.x + (speed.x + sway.x) * dt, at.y + (speed.y + sway.y) * dt, at.z + speed.z * dt);
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D on = painter.project(at.x, at.y, at.z);
		if (on == null)
		{
			return;
		}
		double u = age() / life();
		double seen = Fades.fade(u, 0.12, 0.85);
		double r = size * (0.5 + 0.5 * Motion.easeOut(u));
		Ellipse2D ball = new Ellipse2D.Double(on.getX() - r, on.getY() - r, r * 2, r * 2);
		g.setColor(Colours.colour(rgb, 0.28 * seen));
		g.fill(ball);
		g.setStroke(RIM_LINE);
		g.setColor(Colours.colour(HdBits.paler(rgb, 0.25), seen));
		g.draw(ball);
		painter.dot(g, on.getX() - r * 0.35, on.getY() - r * 0.4, Math.max(0.6, r * 0.25), Colours.WHITE_RGB,
			0.95 * seen);
	}

	/** Pops, unless the show was cleared before its time was up. */
	@Override
	void end()
	{
		if (!isOver())
		{
			return;
		}
		bits.around(4, (angle, i) ->
		{
			double fast = 26 * spot.near();
			bits.dust(at, spot.speed(Math.cos(angle + 0.6) * fast, Math.sin(angle + 0.6) * fast), 60, 0, 0.28, 1.5,
				HdBits.paler(rgb, 0.35));
		});
	}
}
