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
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/** How to play one of the game's effects: its colour, speed and so on. */
final class EffectCue
{
	/** How long an effect with fade() takes to appear. */
	private static final double FADE_IN = 0.15;

	private final GameEffect effect;
	private int rgb = GamePieces.OWN_COLOURS;
	private double speed = 1;
	private double strength = 1;
	private double firm = 1;
	private double fadeOut;
	private double growSeconds;
	private double loopSeconds;
	private boolean stands;

	EffectCue(GameEffect effect)
	{
		this.effect = Checks.notNull(effect, "effect");
	}

	/** Gives it this colour and keeps its light and dark parts. */
	EffectCue colour(int colour)
	{
		rgb = colour;
		return this;
	}

	EffectCue speed(double times)
	{
		speed = Checks.above(times, 0, "times");
		return this;
	}

	/** How much of it you can see: 1 is all. */
	EffectCue strength(double share)
	{
		strength = Checks.inRange(share, 0.0, 1.0, "share");
		return this;
	}

	/** Makes it less see-through. */
	EffectCue firmer(double times)
	{
		firm = Checks.above(times, 0, "times");
		return this;
	}

	/** Makes it fade in, and out over this long. */
	EffectCue fade(double seconds)
	{
		fadeOut = Checks.above(seconds, 0, "seconds");
		return this;
	}

	/** Makes it grow to its size over this long. */
	EffectCue growIn(double seconds)
	{
		growSeconds = Checks.above(seconds, 0, "seconds");
		return this;
	}

	/** Shows it for this long, over and over. */
	EffectCue loopFor(double seconds)
	{
		loopSeconds = Checks.above(seconds, 0, "seconds");
		return this;
	}

	/** Puts its lowest point on the spot, instead of its middle. */
	EffectCue standing()
	{
		stands = true;
		return this;
	}

	double seconds()
	{
		return loopSeconds > 0 ? loopSeconds : effect.seconds / speed;
	}

	/** Makes it. where and size are asked again every frame, so it follows whoever it's on. */
	PieceLight at(Stage stage, Supplier<Vec> where, DoubleSupplier size)
	{
		Checks.notNull(where, "where");
		Checks.notNull(size, "size");
		return new PieceLight(seconds(), () -> stage.getPieces().effect(effect, rgb), (piece, age, left) ->
		{
			double seen = fadeOut > 0 ? Motion.smooth(age / FADE_IN) * Motion.smooth(left / fadeOut) : 1;
			double big = size.getAsDouble() * (growSeconds > 0 ? Motion.smooth(age / growSeconds) : 1);
			Vec spot = where.get();
			piece.firmer(firm);
			piece.play(age * speed, loopSeconds > 0);
			piece.look(big, strength * seen);
			stage.put(piece, new Vec(spot.x, spot.y, stands ? spot.z + (effect.high - effect.low) / 2.0 * big : spot.z),
				stage.getFacing());
		});
	}
}
