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
import com.immersivehitsplats.kit.paint.Ramp;

/** The HD effects round the game's numbers. They're small, hug the edge of the number and leave it easy to read. */
final class HdSplats
{
	static final double NUMBER_EDGE = Mark.NUMBER_EDGE;
	/** A little further out than the size of the pieces round the edge. */
	private static final double PIECE_EDGE = NUMBER_EDGE + 3;
	private static final int BRIGHT_VENOM = 0x3F9A60;
	private static final int VENOM_SMOKE = 0x2C5A3A;
	private static final int EMBER_GOLD = 0xFFB454;
	private static final int DRIED_BLOOD = 0x9A1414;
	private static final int PALE_SPORE = 0xE8D88A;
	private static final int HOT_WHITE = 0xFFF4E0;
	private static final int HOT_GOLD = 0xFFC060;
	private static final int WARM_WHITE = 0xFFE9C8;
	/** The most drips under one number, so they never run together. */
	static final int MOST_DRIPS = 9;
	static final int FLAME_COUNT = 5;
	/** The moments of the game's fire that look like a small flame: the first one, and how many follow it. */
	static final int FLAME_MOMENT = 5;
	static final int FLAME_MOMENTS = 3;
	private static final double[] DRIP_WAITS =
	{
		0, 0.22, 0.08, 0.34
	};

	private final HdBits bits;
	private final Stage stage;

	HdSplats(HdBits bits, Stage stage)
	{
		this.bits = Checks.notNull(bits, "bits");
		this.stage = Checks.notNull(stage, "stage");
	}

	/** Plays an effect round this number. hitRgb is your max hit colour, and rings your Ground rings setting. */
	void play(Hitsplats.Kind kind, Mark mark, int hitRgb, boolean rings)
	{
		switch (kind)
		{
			case POISON:
				poison(mark);
				break;
			case VENOM:
				venom(mark);
				break;
			case BURN:
				burn(mark);
				break;
			case BLEED:
				bleed(mark);
				break;
			case DISEASE:
				disease(mark);
				break;
			case MAX_HIT:
				strike(mark, true, hitRgb);
				if (rings)
				{
					Vec floor = mark.getSpot().beside(0, 0, 0);
					bits.ring(floor, 12, 120 * bits.getSize(), 0.7, 0.9, 2, hitRgb);
				}
				break;
			case BIG_HIT:
				strike(mark, false, hitRgb);
				break;
			default:
				break;
		}
	}

	/** One of the game's effects, on the number itself. */
	private void onNumber(EffectCue cue, Mark mark, double size)
	{
		double big = size * bits.grow();
		bits.light(cue.at(stage, mark::middle, () -> big * mark.getSpot().near()));
	}

	/** Bubbles fizz off the top edge, and out of a small swamp pool at their feet. */
	private void poison(Mark mark)
	{
		Spot spot = mark.getSpot();
		double big = 0.55 * bits.grow();
		bits.light(new Halo(mark, 3, 0.9, 1.6, 0.8, Effects.POISON_COLOUR).swelling());
		bits.light(new EffectCue(GameEffect.SWAMP_POOL).colour(Effects.POISON_COLOUR).speed(0.6).strength(0.85)
			.firmer(2).fade(0.5).growIn(0.3).loopFor(1.5).standing()
			.at(stage, () -> spot.beside(0, -34, 0.5), () -> big));
		bits.around(bits.many(5), (angle, i) -> bits.after(0.2 + i * 0.15, () -> fizz(spot,
			spot.beside(Math.cos(angle) * 20, Math.sin(angle) * 20 - 34, 3), new Vec(0, 0, bits.between(24, 40)),
			bits.between(0.5, 0.8), bits.between(1.8, 3))));
		int bubbles = bits.many(9);
		bits.around(bubbles, (turn, i) -> bits.after(i * 0.75 / bubbles, () ->
		{
			double angle = Math.PI * bits.between(0.12, 0.88);
			fizz(spot, mark.edge(angle, NUMBER_EDGE + 1), mark.push(angle, 12, bits.between(30, 48)),
				bits.between(0.55, 0.95), bits.between(2, 3.6));
		}));
	}

	private void fizz(Spot spot, Vec from, Vec speed, double life, double size)
	{
		bits.light(new FizzBubble(bits, spot, from, speed, life, size, Effects.POISON_COLOUR));
	}

	/** It drips off the bottom edge and splashes round their feet, with a little dark smoke at the sides. */
	private void venom(Mark mark)
	{
		Spot spot = mark.getSpot();
		double big = 0.6 * bits.grow();
		bits.light(new Halo(mark, 2, 1, 1.8, 0.9, Effects.VENOM_COLOUR).swelling());
		bits.after(0.4, () -> bits.light(new EffectCue(GameEffect.VENOM_SPLASH).colour(BRIGHT_VENOM).speed(0.8)
			.firmer(1.6).standing().at(stage, () -> spot.beside(0, 0, 0), () -> big)));
		int drips = Math.min(MOST_DRIPS, bits.many(4));
		bits.around(drips, (turn, i) ->
		{
			double angle = -Math.PI * (0.18 + 0.64 * (drips == 1 ? 0.5 : i / (drips - 1.0)));
			bits.after(DRIP_WAITS[i % DRIP_WAITS.length], () -> bits.light(new OozeDrip(bits, mark, angle,
				bits.between(0.28, 0.4), bits.between(2.2, 3))));
		});
		int puffs = bits.many(2);
		for (int side = -1; side <= 1; side += 2)
		{
			double lean = Math.PI / 2 - side * 0.9;
			double drift = Math.PI / 2 - side * 0.4;
			bits.around(puffs, (turn, i) -> bits.after(0.1 + i * 0.2, () -> bits.smoke(mark.edge(lean, NUMBER_EDGE + 2),
				mark.push(drift, 24), 0.8, 1, 3 * spot.near(), 10 * spot.near(), 0.42, VENOM_SMOKE).look(look ->
				{
					look.wobble = 26;
					look.fadeIn = 0.15;
					look.fadeOutFrom = 0.35;
				})));
		}
	}

	/** Five of the game's own flames sit on the edge, with small licks of fire and embers between them. */
	private void burn(Mark mark)
	{
		Spot spot = mark.getSpot();
		for (int i = 0; i < FLAME_COUNT; i++)
		{
			bits.light(flame(mark, i));
		}
		int licks = bits.many(12);
		bits.around(licks, (turn, i) -> bits.after(i * 0.75 / licks, () -> bits.flame(
			mark.edge(Math.PI * bits.between(-0.12, 1.12), NUMBER_EDGE + 1),
			new Vec(0, 0, bits.between(6, 18) * spot.near()), bits.between(0.24, 0.4),
			bits.between(4, 6.2) * spot.near(), Effects.BURN_GLOW_COLOUR)));
		bits.around(bits.many(7), (turn, i) -> bits.after(bits.between(0.1, 0.8), () -> bits.ember(
			mark.edge(Math.PI * bits.between(0.2, 0.8), PIECE_EDGE),
			new Vec(bits.between(-14, 14), bits.between(-14, 14), bits.between(40, 80) * spot.near()),
			bits.between(0.6, 1), EMBER_GOLD)));
	}

	/** One of the five flames. It flickers between three moments of the game's fire, and jumps in size. */
	private PieceLight flame(Mark mark, int number)
	{
		double angle = Math.PI * (0.02 + 0.24 * number);
		double big = 0.3 * bits.grow();
		return new PieceLight(1, () -> stage.getPieces().effect(GameEffect.FLAMES, GamePieces.OWN_COLOURS),
			(piece, age, left) ->
			{
				double near = mark.getSpot().near();
				double beat = 0.75 + 0.25 * Math.sin(age * 23 + number * 2.1) + 0.12 * Math.sin(age * 41 + number);
				Vec at = mark.edge(angle, NUMBER_EDGE + 2);
				piece.hold(FLAME_MOMENT + ((int) (age * 14) + number) % FLAME_MOMENTS);
				piece.firmer(2.6);
				piece.look(big * near * beat * Motion.smooth(age / 0.12) * Motion.smooth(left / 0.3), 1);
				stage.put(piece, new Vec(at.x, at.y, at.z + 3 * near), stage.getFacing() + number);
			});
	}

	/** The game's blood spray, drops that fly off in three beats, and blood on the floor that fades. */
	private void bleed(Mark mark)
	{
		Spot spot = mark.getSpot();
		double big = bits.grow();
		onNumber(new EffectCue(GameEffect.BLOOD_SPRAY).colour(Effects.BLEED_COLOUR).speed(0.7).firmer(1.7), mark, 0.42);
		bits.after(0.42, () ->
		{
			floorBlood(GameEffect.BLOOD_SMEAR, new Vec(spot.getX() + 16, spot.getY() - 14, 0.5), 0.55 * big);
			floorBlood(GameEffect.BLOOD_SPECKS, new Vec(spot.getX() - 20, spot.getY() + 10, 0.5), 0.5 * big);
		});
		bits.around(bits.many(3), (turn, beat) -> bits.after(beat * 0.22, () -> bits.around(3, (other, i) ->
		{
			int side = (beat + i) % 2 == 0 ? -1 : 1;
			double angle = Math.PI / 2 - side * bits.between(0.9, 1.7);
			bits.light(new BloodDrop(bits, mark.edge(angle, NUMBER_EDGE),
				mark.push(angle, bits.between(30, 62), bits.between(20, 95)), bits.between(1.3, 2.1),
				Effects.BLEED_COLOUR));
		})));
	}

	private void floorBlood(GameEffect stain, Vec at, double size)
	{
		bits.light(new EffectCue(stain).colour(DRIED_BLOOD).strength(0.85).fade(0.8).loopFor(1.3).standing()
			.at(stage, () -> at, () -> size));
	}

	/** The game's round puffs open like a flower, twice, and spores blow off them. */
	private void disease(Mark mark)
	{
		Spot spot = mark.getSpot();
		bits.light(new Halo(mark, 2, 0.9, 1.5, 0.8, Effects.DISEASE_COLOUR).swelling());
		for (int i = 0; i < 2; i++)
		{
			bits.after(i * 0.4, () -> onNumber(new EffectCue(GameEffect.ROUND_PUFFS).colour(Effects.DISEASE_COLOUR)
				.strength(0.85).firmer(1.6), mark, 0.4));
		}
		bits.around(bits.many(6), (turn, i) -> bits.after(i * 0.09, () ->
		{
			double angle = turn + bits.between(-0.3, 0.3);
			bits.smoke(mark.edge(angle, PIECE_EDGE), mark.push(angle, 16), 1.4, bits.between(0.6, 0.9), 3 * spot.near(),
				11 * spot.near(), 0.36, Effects.DISEASE_COLOUR);
			bits.around(3, (other, spore) -> bits.dust(mark.edge(angle + bits.between(-0.3, 0.3), PIECE_EDGE),
				mark.push(angle + bits.between(-0.4, 0.4), bits.between(16, 40)), 0, 1.2, bits.between(0.5, 1), 1.7,
				PALE_SPORE));
		}));
	}

	/** The game's burst snaps round the number with a ring, short rays and sparks. A big hit is a smaller max hit. */
	private void strike(Mark mark, boolean max, int rgb)
	{
		double grow = bits.grow();
		onNumber(new EffectCue(GameEffect.RED_BURST).colour(rgb).speed(max ? 1.7 : 2.1).firmer(1.7), mark,
			max ? 1 : 0.66);
		bits.light(new Halo(mark, (max ? 17 : 9) * grow, max ? 0.34 : 0.26, max ? 3 : 2, 1, HdBits.paler(rgb, 0.35)));
		bits.around(max ? 10 : 6, (angle, i) -> bits.light(new HitRay(mark, angle + 0.3, (max ? 12 : 7) * grow,
			(max ? (i % 2 == 0 ? 11 : 17) : 9) * grow, max ? 2 : 1.5, max ? 0.32 : 0.24,
			i % 2 == 0 ? rgb : WARM_WHITE)));
		Ramp cooling = new Ramp(HOT_WHITE).then(0.35, Colours.blend(rgb, HOT_GOLD, 0.4))
			.then(1, Colours.shade(rgb, 0.65));
		bits.around(bits.many(max ? 14 : 7), (angle, i) -> bits.spark(
			mark.edge(angle + bits.between(-0.2, 0.2), NUMBER_EDGE + 2),
			mark.push(angle, bits.between(70, max ? 190 : 130)), bits.between(0.3, 0.6), cooling));
	}
}
