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

/** One piece of the HD look that isn't a particle, such as a bubble, a drip or one of the game's models. */
abstract class Light
{
	/** How long it lasts, in seconds. */
	private double life;
	/** How long it has been around, in seconds. */
	private double age;

	/** Sets up a light. */
	Light(double life)
	{
		this.life = Checks.above(life, 0, "life");
	}

	/** Moves the light on by one frame. */
	final void advance(double dt)
	{
		age += dt;
		move(dt);
	}

	/** Puts the light where it belongs now. */
	void move(double dt)
	{
	}

	/** Draws the part that lies on the ground. */
	void drawGround(Graphics2D g, HdPainter painter)
	{
	}

	/** Draws the part that stands or floats. */
	void drawAir(Graphics2D g, HdPainter painter)
	{
	}

	/** Tidies up. Called once, when the light goes away for any reason. */
	void end()
	{
	}

	/** How long it has been around, in seconds. */
	final double age()
	{
		return age;
	}

	/** How long it lasts, in seconds. */
	final double life()
	{
		return life;
	}

	/** Changes how long it lasts, counted from when it appeared. */
	final void lastUntil(double seconds)
	{
		life = Checks.finite(seconds, "seconds");
	}

	/** Whether it's done. */
	final boolean isOver()
	{
		return age >= life;
	}
}
