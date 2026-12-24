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

/** A thin ring round a number that grows a little and is gone. */
final class Halo extends Light
{
	private static final double THIN_LINE = 0.6;

	private final Mark mark;
	private final double end;
	private final double line;
	private final double strength;
	private final int rgb;
	private boolean swells;

	/** It grows from the number's edge by this many pixels. */
	Halo(Mark mark, double growth, double life, double line, double strength, int rgb)
	{
		super(life);
		this.mark = Checks.notNull(mark, "mark");
		end = Mark.NUMBER_EDGE + growth;
		this.line = Checks.above(line, 0, "line");
		this.strength = strength;
		this.rgb = rgb;
	}

	/** Makes it fade in and out softly, instead of starting at its brightest. */
	Halo swelling()
	{
		swells = true;
		return this;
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
		double r = Motion.lerp(Mark.NUMBER_EDGE, end, Motion.easeOut(u));
		g.setStroke(new BasicStroke((float) Motion.lerp(line, THIN_LINE, u)));
		g.setColor(Colours.colour(rgb, strength * (swells ? Fades.swell(u) : 1 - u)));
		g.draw(new Ellipse2D.Double(at.getX() - r, at.getY() - r, r * 2, r * 2));
	}
}
