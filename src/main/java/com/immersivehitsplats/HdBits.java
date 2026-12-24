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
import com.immersivehitsplats.kit.hd.HdEffects;
import com.immersivehitsplats.kit.hd.HdKind;
import com.immersivehitsplats.kit.hd.HdLook;
import com.immersivehitsplats.kit.paint.Colours;
import com.immersivehitsplats.kit.paint.Ramp;

/** The small pieces every effect is made of, at the size you chose. */
final class HdBits
{
	/** Does something once for every turn of a circle. */
	interface Turn
	{
		void at(double angle, int turn);
	}

	private final HdEffects hd;
	private final Lights lights;
	private final Cues cues;
	/** The Effect size, 1 for 100%. */
	private double size = 1;

	HdBits(HdEffects hd, Lights lights, Cues cues)
	{
		this.hd = Checks.notNull(hd, "hd");
		this.lights = Checks.notNull(lights, "lights");
		this.cues = Checks.notNull(cues, "cues");
	}

	void setSize(double newSize)
	{
		size = Checks.above(newSize, 0, "newSize");
	}

	double getSize()
	{
		return size;
	}

	/** How much bigger the models get. They grow slower than the number of pieces, so they never hide the fight. */
	double grow()
	{
		return Math.sqrt(size);
	}

	/** How many pieces to use: this many at 100%, and at least one. */
	int many(double number)
	{
		return (int) Math.max(1, Math.round(number * size));
	}

	double between(double low, double high)
	{
		return hd.between(low, high);
	}

	/** The colour with this much white in it. */
	static int paler(int rgb, double share)
	{
		return Colours.blend(rgb, Colours.WHITE_RGB, share);
	}

	/** Does something this many times, evenly round a circle. */
	void around(int number, Turn job)
	{
		for (int i = 0; i < number; i++)
		{
			job.at(2 * Math.PI * i / number, i);
		}
	}

	void light(Light light)
	{
		lights.add(light);
	}

	void after(double delay, Runnable action)
	{
		cues.after(delay, action);
	}

	private Piece add(HdKind kind, Vec from, Vec speed, double life, double pieceSize, int rgb)
	{
		return new Piece(hd.add(kind, from.x, from.y, from.z, speed.x, speed.y, speed.z, 0, life, rgb, pieceSize));
	}

	/** A ring that spreads on the ground. */
	void ring(Vec at, double start, double end, double life, double strength, double line, int rgb)
	{
		new Piece(hd.still(HdKind.RING, at.x, at.y, at.z, life, rgb, 1)).look(look ->
		{
			spread(look, start, end, strength);
			look.line = line;
		});
	}

	/** Soft light on the ground under someone. */
	void glow(Spot spot, double radius, double life, double strength, int rgb)
	{
		light(new GroundGlow(spot, radius * size, life, strength, rgb));
	}

	/** A twinkling star. */
	void glint(Vec at, Vec speed, double life, double pieceSize, int rgb)
	{
		add(HdKind.GLINT, at, speed, life, pieceSize, rgb).turning(between(-1, 1));
	}

	/** A small speck that floats or falls. */
	void dust(Vec at, Vec speed, double gravity, double drag, double life, double pieceSize, int rgb)
	{
		add(HdKind.DUST, at, speed, life, pieceSize, rgb).air(gravity, drag);
	}

	/** A hot spark that cools down through these colours. */
	void spark(Vec at, Vec speed, double life, Ramp cooling)
	{
		add(HdKind.SPARK, at, speed, life, 1.5, cooling.at(0)).air(420, 1.4).look(look ->
		{
			look.ramp = cooling;
			look.line = 1.2;
		});
	}

	/** A small lick of fire. */
	void flame(Vec at, Vec speed, double life, double width, int rgb)
	{
		add(HdKind.FLAME, at, speed, life, 1, rgb).look(look -> look.startRadius = width);
	}

	/** A glowing scrap that drifts up. */
	void ember(Vec at, Vec speed, double life, int rgb)
	{
		add(HdKind.EMBER, at, speed, life, 1.5, rgb).trail(5).look(look -> look.flicker = between(14, 24));
	}

	/** A soft puff that grows from start to end. */
	Piece smoke(Vec at, Vec speed, double drag, double life, double start, double end, double strength, int rgb)
	{
		return add(HdKind.SMOKE, at, speed, life, 1, rgb).air(0, drag).look(look ->
		{
			spread(look, start, end, strength);
			look.fadeIn = 0.12;
			look.fadeOutFrom = 0.3;
		});
	}

	private static void spread(HdLook look, double start, double end, double strength)
	{
		look.startRadius = start;
		look.endRadius = end;
		look.alpha = strength;
	}
}
