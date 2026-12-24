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

/** A small dark stain on the ground that fades away. */
final class FloorStain extends Light
{
	private static final double STAIN_SECONDS = 1;
	private static final int EDGE_POINTS = 14;

	private final Vec at;
	private final double radius;
	private final double turn;
	private final int rgb;

	FloorStain(Vec at, double radius, double turn, int rgb)
	{
		super(STAIN_SECONDS);
		this.at = Checks.notNull(at, "at");
		this.radius = Checks.above(radius, 0, "radius");
		this.turn = turn;
		this.rgb = rgb;
	}

	@Override
	void drawGround(Graphics2D g, HdPainter painter)
	{
		Path2D stain = painter.getBase().groundOval(at.x, at.y, 0.4, radius * (0.6 + 0.4 * Motion.smooth(age() / 0.12)),
			radius * 0.8, turn, EDGE_POINTS);
		if (stain != null)
		{
			g.setColor(Colours.colour(rgb, 0.65 * (1 - Motion.smooth((age() / life() - 0.3) / 0.7))));
			g.fill(stain);
		}
	}
}
