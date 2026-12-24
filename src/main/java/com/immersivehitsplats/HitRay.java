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
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/** A short bright line that shoots straight out from the edge of a number. */
final class HitRay extends Light
{
	private final Mark mark;
	private final double angle;
	private final double reach;
	private final double length;
	private final double line;
	private final int rgb;

	/** reach is how far it moves out, and length is how long it gets, both in pixels. */
	HitRay(Mark mark, double angle, double reach, double length, double line, double life, int rgb)
	{
		super(life);
		this.mark = Checks.notNull(mark, "mark");
		this.angle = angle;
		this.reach = reach;
		this.length = Checks.above(length, 0, "length");
		this.line = Checks.above(line, 0, "line");
		this.rgb = rgb;
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D at = mark.onScreen(painter);
		if (at == null)
		{
			return;
		}
		double u = Motion.clamp(age() / life());
		double from = Motion.lerp(Mark.NUMBER_EDGE + 2, Mark.NUMBER_EDGE + reach, Motion.easeOut(u));
		double tip = from + length * Math.sin(Math.min(1, u * 1.15) * Math.PI);
		double wide = line * (1 - 0.6 * u);
		double cos = Math.cos(angle);
		double sin = -Math.sin(angle);
		Path2D ray = new Path2D.Double();
		ray.moveTo(at.getX() + cos * tip, at.getY() + sin * tip);
		ray.lineTo(at.getX() + cos * from - sin * wide, at.getY() + sin * from + cos * wide);
		ray.lineTo(at.getX() + cos * from + sin * wide, at.getY() + sin * from - cos * wide);
		ray.closePath();
		g.setColor(Colours.colour(rgb, 1 - u * 0.5));
		g.fill(ray);
	}
}
