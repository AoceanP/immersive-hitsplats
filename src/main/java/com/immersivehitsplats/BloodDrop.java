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
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/** A drop of blood that flies off a number, falls and leaves a stain. */
final class BloodDrop extends Light
{
	/** A drop that never lands is taken away after this long. */
	private static final double LONGEST_LIFE = 2;
	private static final double TAIL_SECONDS = 0.05;
	private static final int STAIN_RED = 0x8E1212;
	private static final int SHINE_PINK = 0xFF9A90;

	private final HdBits bits;
	private final double size;
	private final int rgb;
	private Vec at;
	private Vec speed;

	/** size is its radius in pixels. */
	BloodDrop(HdBits bits, Vec from, Vec speed, double size, int rgb)
	{
		super(LONGEST_LIFE);
		this.bits = Checks.notNull(bits, "bits");
		this.speed = Checks.notNull(speed, "speed");
		this.size = Checks.above(size, 0, "size");
		this.rgb = rgb;
		at = Checks.notNull(from, "from");
	}

	@Override
	void move(double dt)
	{
		speed = new Vec(speed.x, speed.y, speed.z - 560 * dt);
		at = new Vec(at.x + speed.x * dt, at.y + speed.y * dt, at.z + speed.z * dt);
		if (at.z < 0)
		{
			lastUntil(age());
			bits.light(new FloorStain(new Vec(at.x, at.y, 0), bits.between(3, 6), bits.between(0, 2 * Math.PI),
				STAIN_RED));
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
		Point2D tail = painter.project(at.x - speed.x * TAIL_SECONDS, at.y - speed.y * TAIL_SECONDS,
			at.z - speed.z * TAIL_SECONDS);
		if (tail != null)
		{
			double[] xs =
			{
				tail.getX(), on.getX()
			};
			double[] ys =
			{
				tail.getY(), on.getY()
			};
			painter.ribbon(g, xs, ys, xs.length, size * 1.3, rgb, 0.7);
		}
		painter.dot(g, on.getX(), on.getY(), size, rgb, 1);
		painter.dot(g, on.getX() - size * 0.3, on.getY() - size * 0.3, size * 0.3, SHINE_PINK, 0.9);
	}
}
