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
import com.immersivehitsplats.kit.paint.HdPainter;
import java.awt.geom.Point2D;

/** One of the game's numbers on someone, and the spots round its edge. */
final class Mark
{
	/** How far from the middle of the number the effects start, in pixels. The game's splat is about 12 wide. */
	static final double NUMBER_EDGE = 13;

	private final Spot spot;
	private final int right;
	private final int up;

	/** place is where the game put the number: see SplatSlots. */
	Mark(Spot spot, int place)
	{
		this.spot = Checks.notNull(spot, "spot");
		right = SplatSlots.right(place);
		up = SplatSlots.up(place);
	}

	Spot getSpot()
	{
		return spot;
	}

	/** The middle of the number. */
	Vec middle()
	{
		return spot.pixels(right, up);
	}

	/** A spot round the number: angle 0 is right, a quarter turn is straight up, and radius is in pixels. */
	Vec edge(double angle, double radius)
	{
		return spot.pixels(right + Math.cos(angle) * radius, up + Math.sin(angle) * radius);
	}

	/** A speed straight out from the number at this angle. */
	Vec push(double angle, double speed)
	{
		double fast = speed * spot.near();
		return spot.speed(Math.cos(angle) * fast, Math.sin(angle) * fast);
	}

	/** push(), but climbing at its own speed. */
	Vec push(double angle, double speed, double climb)
	{
		Vec out = push(angle, speed);
		return new Vec(out.x, out.y, climb * spot.near());
	}

	/** Where the middle of the number is on your screen, or null if you can't see it. */
	Point2D onScreen(HdPainter painter)
	{
		Point2D at = painter.project(spot.getX(), spot.getY(), spot.middle());
		return at == null ? null : new Point2D.Double(at.getX() + right, at.getY() - up);
	}
}
