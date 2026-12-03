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

/**
 * WHAT: Every effect the plugin plays: poison, venom, burn, bleed, disease, max hits, big hits, and HP and Prayer
 * gains.
 * FUNCTION: Each method adds particles to the overlay's Particles at a spot in the world. Tinted shapes (bubbles,
 * drips, sparks, motes) are made by setting p.tint before a burst and putting it back after, through tinted().
 * WHY: Keeping every effect here means the plugin only decides what plays, and this decides how it looks.
 * PRE: Every method runs on the client thread. (x, y) are local units; z is the height above the ground; size is the
 * Effect size as a multiplier (1 is 100%).
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Effects
{
	/** The colours of the damage-over-time effects, as 0xRRGGBB, picked to match the game's own splats. */
	static final int POISON_COLOUR = 0x5BD45A;
	static final int VENOM_COLOUR = 0x2F7A4A;
	static final int VENOM_DRIP_COLOUR = 0x1B3D24;
	static final int VENOM_SMOKE_COLOUR = 0x24402C;
	static final int BURN_GLOW_COLOUR = 0xFF7A22;
	static final int BLEED_COLOUR = 0xC81E1E;
	static final int DISEASE_COLOUR = 0xC9B45A;

	/** How many particles each effect throws at 100%. */
	static final int POISON_BUBBLES = 12;
	static final int VENOM_BUBBLES = 8;
	static final int VENOM_DRIPS = 7;
	static final int VENOM_SMOKE = 2;
	static final int BURN_EMBERS = 16;
	static final int BURN_SMOKE = 3;
	static final int BLEED_DROPS = 12;
	static final int DISEASE_BUBBLES = 9;
	static final int DISEASE_DUST = 2;
	static final int MAX_SPARKS = 28;
	static final int MAX_STARS = 10;
	static final int BIG_SPARKS = 14;
	static final int GAIN_MOTES_FEWEST = 3;
	static final int GAIN_MOTES_MOST = 12;
	/** Each this many points of a gain adds one more mote, so a shark sparkles more than a shrimp. */
	static final int POINTS_PER_MOTE = 4;
	static final int PRAYER_GLINTS = 5;

	/** Glows and rings: how big (local units at 100%) and how long (seconds). */
	static final float SMALL_GLOW = 40f;
	static final float BIG_GLOW = 90f;
	static final float MAX_RING = 150f;
	static final double GLOW_SECONDS = 0.6;
	static final double MAX_SECONDS = 0.9;
	static final double GAIN_GLOW_SECONDS = 0.8;

	/** Venom drips: how far apart they start, how fast they fall, how hard they're pulled and how long they last. */
	static final double DRIP_SPREAD = 22;
	static final double DRIP_START_SPEED = -20;
	static final double DRIP_GRAVITY = 420;
	static final double DRIP_SECONDS = 0.7;
	static final float DRIP_SIZE = 2f;

	/**
	 * WHAT: Not used: everything here is static.
	 * FUNCTION: A private constructor stops anyone making one.
	 * WHY: It's a box of effects, not a thing.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private Effects()
	{
	}

	/**
	 * WHAT: Throws a burst of particles in one colour.
	 * FUNCTION: It sets p.tint to rgb, calls p.burst(), and puts the old tint back in finally.
	 * WHY: Every tinted burst goes through here, so a tint can never leak into the next effect.
	 * PRE: Client thread.
	 * POST: The particles are added; p.tint is as it was.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void tinted(Particles p, Particles.Kind kind, double x, double y, double z, int n, double size, int rgb)
	{
		int old = p.tint;
		p.tint = rgb;
		try
		{
			p.burst(kind, x, y, z, n, size);
		}
		finally
		{
			p.tint = old;
		}
	}

	/**
	 * WHAT: Poison: green bubbles rising off the body, with a soft green glow.
	 * FUNCTION: tinted() bubbles in POISON_COLOUR and a SMALL_GLOW in the same colour.
	 * WHY: The poison splat is green, and bubbles read as "something nasty in the blood".
	 * PRE: Client thread.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void poison(Particles p, double x, double y, double z, double size)
	{
		p.single(Particles.Kind.GLOW, x, y, z, POISON_COLOUR, (float) (SMALL_GLOW * size), GLOW_SECONDS);
		tinted(p, Particles.Kind.BUBBLE, x, y, z, POISON_BUBBLES, size, POISON_COLOUR);
	}

	/**
	 * WHAT: Venom: dark drips falling, dark green bubbles and a wisp of dark smoke.
	 * FUNCTION: Each drip is aimed straight down from a random spot within DRIP_SPREAD, in VENOM_DRIP_COLOUR. Then
	 * bubbles in VENOM_COLOUR and a little smoke in VENOM_SMOKE_COLOUR.
	 * WHY: Venom is poison's nastier cousin, so it's darker and it drips.
	 * PRE: Client thread.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void venom(Particles p, double x, double y, double z, double size)
	{
		int drips = (int) Math.round(VENOM_DRIPS * size);
		for (int i = 0; i < drips; i++)
		{
			p.aim(Particles.Kind.DROPLET, x + p.between(-DRIP_SPREAD, DRIP_SPREAD), y + p.between(-DRIP_SPREAD, DRIP_SPREAD), z,
				0, 0, DRIP_START_SPEED, DRIP_GRAVITY, DRIP_SECONDS, VENOM_DRIP_COLOUR, DRIP_SIZE);
		}
		tinted(p, Particles.Kind.BUBBLE, x, y, z, VENOM_BUBBLES, size, VENOM_COLOUR);
		tinted(p, Particles.Kind.SMOKE, x, y, z, VENOM_SMOKE, size, VENOM_SMOKE_COLOUR);
	}

	/**
	 * WHAT: Burn: embers floating up, a puff of smoke and an orange glow.
	 * FUNCTION: A SMALL_GLOW in BURN_GLOW_COLOUR, then embers and smoke in their own colours.
	 * WHY: The burn splat is fire damage, so it smoulders.
	 * PRE: Client thread.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void burn(Particles p, double x, double y, double z, double size)
	{
		p.single(Particles.Kind.GLOW, x, y, z, BURN_GLOW_COLOUR, (float) (SMALL_GLOW * size), GLOW_SECONDS);
		p.burst(Particles.Kind.EMBER, x, y, z, BURN_EMBERS, size);
		p.burst(Particles.Kind.SMOKE, x, y, z, BURN_SMOKE, size);
	}

	/**
	 * WHAT: Bleed: a red spatter thrown out and falling.
	 * FUNCTION: tinted() droplets in BLEED_COLOUR; droplets fly up and fall fast.
	 * WHY: The bleed splat is red, and a spatter reads at a glance.
	 * PRE: Client thread.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void bleed(Particles p, double x, double y, double z, double size)
	{
		tinted(p, Particles.Kind.DROPLET, x, y, z, BLEED_DROPS, size, BLEED_COLOUR);
	}

	/**
	 * WHAT: Disease: sickly yellow bubbles and a little dust.
	 * FUNCTION: tinted() bubbles and dust in DISEASE_COLOUR.
	 * WHY: Disease is its own splat, a dull yellow, so it gets its own colour.
	 * PRE: Client thread.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void disease(Particles p, double x, double y, double z, double size)
	{
		tinted(p, Particles.Kind.BUBBLE, x, y, z, DISEASE_BUBBLES, size, DISEASE_COLOUR);
		tinted(p, Particles.Kind.DUST, x, y, z, DISEASE_DUST, size, DISEASE_COLOUR);
	}

	/**
	 * WHAT: A max hit: a burst of sparks and stars in the max hit colour, a big flash and a ring on the ground.
	 * FUNCTION: A BIG_GLOW at the body, a MAX_RING ripple at the feet, then tinted sparks and stars.
	 * WHY: Rolling your max is the best feeling in combat, and the game shows it with a single splat.
	 * PRE: Client thread. colour is 0xRRGGBB. (x, y) is where the target stands.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void maxHit(Particles p, double x, double y, double z, int colour, double size)
	{
		p.single(Particles.Kind.GLOW, x, y, z, colour, (float) (BIG_GLOW * size), MAX_SECONDS);
		p.single(Particles.Kind.RIPPLE, x, y, 0, colour, (float) (MAX_RING * size), MAX_SECONDS);
		tinted(p, Particles.Kind.SPARK, x, y, z, MAX_SPARKS, size, colour);
		tinted(p, Particles.Kind.STAR, x, y, z, MAX_STARS, size, colour);
	}

	/**
	 * WHAT: A big hit: a smaller burst of sparks and a quick flash.
	 * FUNCTION: A SMALL_GLOW and tinted sparks in the colour.
	 * WHY: A big hit that isn't your max still deserves a little punch, but less than a max.
	 * PRE: Client thread. colour is 0xRRGGBB.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void bigHit(Particles p, double x, double y, double z, int colour, double size)
	{
		p.single(Particles.Kind.GLOW, x, y, z, colour, (float) (SMALL_GLOW * size), GLOW_SECONDS);
		tinted(p, Particles.Kind.SPARK, x, y, z, BIG_SPARKS, size, colour);
	}

	/**
	 * WHAT: How many motes a gain gets.
	 * FUNCTION: GAIN_MOTES_FEWEST plus one for every POINTS_PER_MOTE points, up to GAIN_MOTES_MOST.
	 * WHY: A shark should sparkle more than a shrimp, but a full restore shouldn't flood the screen.
	 * PRE: amount is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: the count at 100%
	 * THROWS: Nothing.
	 */
	static int motesFor(int amount)
	{
		return Math.min(GAIN_MOTES_MOST, GAIN_MOTES_FEWEST + Math.max(0, amount) / POINTS_PER_MOTE);
	}

	/**
	 * WHAT: An HP gain: soft motes rising in the HP colour, with a gentle glow.
	 * FUNCTION: A SMALL_GLOW and motesFor(amount) tinted motes.
	 * WHY: Eating should feel like something, not just a number changing on the orb.
	 * PRE: Client thread. colour is 0xRRGGBB.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void hpGain(Particles p, double x, double y, double z, int colour, int amount, double size)
	{
		p.single(Particles.Kind.GLOW, x, y, z, colour, (float) (SMALL_GLOW * size), GAIN_GLOW_SECONDS);
		tinted(p, Particles.Kind.MOTE, x, y, z, motesFor(amount), size, colour);
	}

	/**
	 * WHAT: A Prayer gain: motes and a few glints in the Prayer colour, with a gentle glow.
	 * FUNCTION: A SMALL_GLOW, motesFor(amount) tinted motes and PRAYER_GLINTS tinted glints.
	 * WHY: A prayer sip or an altar should feel holy, a little brighter than food.
	 * PRE: Client thread. colour is 0xRRGGBB.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void prayerGain(Particles p, double x, double y, double z, int colour, int amount, double size)
	{
		p.single(Particles.Kind.GLOW, x, y, z, colour, (float) (SMALL_GLOW * size), GAIN_GLOW_SECONDS);
		tinted(p, Particles.Kind.MOTE, x, y, z, motesFor(amount), size, colour);
		tinted(p, Particles.Kind.GLINT, x, y, z, PRAYER_GLINTS, size, colour);
	}
}
