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
import com.immersivehitsplats.kit.paint.Fades;
import com.immersivehitsplats.kit.paint.HdPainter;
import com.immersivehitsplats.kit.particles.PathMemory;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/** A thin light that winds up round you and ends over your head. */
final class ClimbLight extends Light
{
	private static final double CLIMB_SECONDS = 0.85;
	private static final int TRAIL_SPOTS = 16;

	private final Spot spot;
	private final double turn;
	private final int rgb;
	private final PathMemory path = new PathMemory(TRAIL_SPOTS);
	private Vec at;

	/** turn is where round you it starts, in radians. */
	ClimbLight(Spot spot, double turn, int rgb)
	{
		super(CLIMB_SECONDS);
		this.spot = Checks.notNull(spot, "spot");
		this.turn = turn;
		this.rgb = rgb;
	}

	@Override
	void move(double dt)
	{
		if (at != null)
		{
			path.record(at.x, at.y, at.z, age());
		}
		double u = Motion.smooth(age() / life());
		double out = 40 * (1 - 0.75 * u * u);
		at = new Vec(spot.getX() + Math.cos(turn + u * 5) * out, spot.getY() + Math.sin(turn + u * 5) * out,
			10 + spot.getTall() * u);
	}

	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D on = at == null ? null : painter.project(at.x, at.y, at.z);
		if (on == null)
		{
			return;
		}
		double k = painter.scaleAt(at.x, at.y, at.z, on.getX(), on.getY());
		double seen = Fades.fade(age() / life(), 0.08, 0.8);
		painter.trace(g, path, on.getX(), on.getY(), 1.7 * k, rgb, seen);
		painter.light(g, on.getX(), on.getY(), 2.6 * k, rgb, seen);
	}
}
