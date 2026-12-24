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

/** The HD effects round you when your HP or Prayer goes up. */
final class HdGains
{
	private static final double GLOW_SIZE = 60;
	private static final double GLOW_SECONDS = 1.1;
	private static final double GLOW_STRENGTH = 0.3;
	/** The most plus signs one heal gets at 100%. */
	static final double MOST_SIGNS = 10;

	private final HdBits bits;
	private final Stage stage;

	HdGains(HdBits bits, Stage stage)
	{
		this.bits = Checks.notNull(bits, "bits");
		this.stage = Checks.notNull(stage, "stage");
	}

	/** Plus signs drift up beside you: more for a bigger heal. */
	void heal(Spot spot, int amount, int rgb)
	{
		bits.glow(spot, GLOW_SIZE, GLOW_SECONDS, GLOW_STRENGTH, rgb);
		int signs = bits.many(Math.min(MOST_SIGNS, 3 + amount / 4.0));
		bits.around(signs, (turn, i) -> bits.after(i * 0.55 / signs, () ->
		{
			double side = (i % 2 == 0 ? -1 : 1) * bits.between(24, 46);
			bits.light(new PlusSign(spot.beside(side, 0, bits.between(30, 110)), bits.between(45, 70),
				bits.between(0.8, 1.1), bits.between(3.2, 4.8), bits.between(0, 2 * Math.PI), rgb));
		}));
	}

	/** Two thin lights climb round you through the game's healing stars, with a few glints: more for a bigger gain. */
	void pray(Spot spot, int amount, int rgb)
	{
		bits.glow(spot, GLOW_SIZE, GLOW_SECONDS, GLOW_STRENGTH, rgb);
		double big = 0.9 * bits.grow();
		bits.light(new ClimbLight(spot, 0, rgb));
		bits.light(new ClimbLight(spot, Math.PI, rgb));
		bits.light(new EffectCue(GameEffect.HEALING_STARS).colour(HdBits.paler(rgb, 0.25)).speed(1.4).strength(0.9)
			.at(stage, () -> spot.beside(0, 0, spot.getTall() * 0.45), () -> big));
		bits.around(bits.many(2 + amount / 12.0), (turn, i) -> bits.after(bits.between(0.1, 0.8), () ->
		{
			double angle = bits.between(0, 2 * Math.PI);
			bits.glint(spot.beside(Math.cos(angle) * 42, Math.sin(angle) * 42, bits.between(30, spot.getTall())),
				new Vec(0, 0, 20), bits.between(0.4, 0.7), bits.between(4, 6.5), HdBits.paler(rgb, 0.4));
		}));
	}
}
