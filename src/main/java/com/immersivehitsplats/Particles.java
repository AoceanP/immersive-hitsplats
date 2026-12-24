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

import com.immersivehitsplats.kit.core.Motion;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * WHAT: All the little specks the plugin draws: sparks, dust, drips, embers, bubbles, glints, motes, smoke and stars,
 * plus single rings and glows. Each one is just a point with a speed, a size and a lifetime.
 *   1. burst(), aim() or single() makes it.
 *   2. update() moves it a bit every frame and lets gravity pull it down.
 *   3. The overlay draws it, then it's removed once its time is up.
 * FUNCTION: Every spray kind has a named Spray tuning (SPARK_SPRAY, BUBBLE_SPRAY and so on) in SPRAYS, so burst()
 * holds no numbers of its own.
 * WHY: Particles are the cheap, lively part of every effect. They move by real seconds, so they look the same at
 * any frame rate.
 * PRE: x and y are local units (a tile is Units.TILE_SIZE), z is height above the ground, time is in seconds. Only
 * the client thread touches them, so there's no locking.
 * POST: Particles age every frame and disappear when their life ends.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Particles
{
	/** The most particles alive at once, so a busy moment can never pile up thousands of them. */
	static final int MAX_PARTICLES = 400;
	/** A tint of 0 means "use the kind's own colour". */
	static final int NO_TINT = 0;
	/** The longest step update() takes at once, in seconds. */
	static final double MAX_STEP = 0.1;
	/** How much sideways speed a falling particle keeps when it hits the ground. */
	static final double SKID_KEEP = 0.6;
	/** The widest random spin a particle gets, in radians per second (from -SPIN_RANGE / 2 to +SPIN_RANGE / 2). */
	static final double SPIN_RANGE = 14;
	/** The fastest spin either way: half of SPIN_RANGE. */
	static final double MAX_SPIN = SPIN_RANGE / 2;
	/** One full circle, in radians: bursts fly out in any direction around it. */
	static final double FULL_CIRCLE = 2 * Math.PI;

	/**
	 * WHAT: Every kind of particle. The kind decides how it flies (its Spray in SPRAYS) and how it looks (in the
	 * overlay). Most are sprays from burst(); RIPPLE and GLOW are single shapes from single().
	 * FUNCTION: A plain list of names.
	 * WHY: Effects can just say "a burst of SPARK" instead of spelling out every number.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Kind
	{
		SPARK, DUST, DROPLET, EMBER, BUBBLE, GLINT, MOTE, SMOKE, STAR, RIPPLE, GLOW
	}

	/**
	 * WHAT: How one kind of particle flies when it's thrown out by burst(). Each setting is a range, the lowest value
	 * plus a random part of the extra, so no two particles look the same.
	 * FUNCTION: Holds the eight numbers: outward speed, upward speed, gravity, life and size.
	 * WHY: Naming every tuning once, in one table, keeps burst() free of numbers and makes each kind easy to adjust.
	 * PRE: Speeds are local units per second, gravity is units per second per second, life is seconds and size is
	 * how big it's drawn. lifeLow is more than 0.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Spray
	{
		/** How fast it flies outward: at least speedLow, up to speedExtra faster. */
		final double speedLow;
		final double speedExtra;
		/** How fast it shoots upward: at least upLow, up to upExtra more (negative values drift down). */
		final double upLow;
		final double upExtra;
		/** How hard it's pulled back down; 0 means it floats. */
		final double gravity;
		/** How long it lives: at least lifeLow seconds, up to lifeExtra longer. */
		final double lifeLow;
		final double lifeExtra;
		/** How big it's drawn. */
		final float size;

		/**
		 * WHAT: Makes one spray tuning.
		 * FUNCTION: Stores the numbers.
		 * WHY: Each named constant below is one of these.
		 * PRE: See the class.
		 * POST: Not applicable.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Spray(double speedLow, double speedExtra, double upLow, double upExtra, double gravity, double lifeLow,
			double lifeExtra, float size)
		{
			this.speedLow = speedLow;
			this.speedExtra = speedExtra;
			this.upLow = upLow;
			this.upExtra = upExtra;
			this.gravity = gravity;
			this.lifeLow = lifeLow;
			this.lifeExtra = lifeExtra;
			this.size = size;
		}
	}

	/** Sparks: fast, wide and gone in a blink. */
	static final Spray SPARK_SPRAY = new Spray(110, 160, 120, 200, 520, 0.35, 0.35, 1.6f);
	/** Dust: a slow cloud that floats outward. */
	static final Spray DUST_SPRAY = new Spray(20, 40, 30, 40, 0, 0.8, 0.5, 9f);
	/** Drips and droplets: thrown high, fall fast. */
	static final Spray DROPLET_SPRAY = new Spray(40, 80, 180, 120, 700, 0.6, 0.3, 2f);
	/** Embers: float up gently off the burn. */
	static final Spray EMBER_SPRAY = new Spray(8, 16, 50, 50, 0, 1.2, 0.8, 1.8f);
	/** Bubbles: rise slowly and pop. */
	static final Spray BUBBLE_SPRAY = new Spray(4, 10, 35, 40, 0, 0.8, 0.6, 2.5f);
	/** Glints: pop up and drift down softly. */
	static final Spray GLINT_SPRAY = new Spray(30, 50, 70, 80, 160, 0.5, 0.4, 3f);
	/** Motes: soft light drifting slowly up. */
	static final Spray MOTE_SPRAY = new Spray(6, 12, 40, 35, 0, 1.4, 0.8, 3f);
	/** Smoke: dark, slow and spreading. */
	static final Spray SMOKE_SPRAY = new Spray(8, 12, 35, 30, 0, 1.5, 0.8, 10f);
	/** Stars: twinkle like a glint, but drift slowly down instead of popping up. */
	static final Spray STAR_SPRAY = new Spray(6, 18, -10, -20, 90, 1.3, 0.5, 3f);

	/** Each spray kind's tuning. RIPPLE and GLOW aren't here: they're single shapes, made with single(). */
	private static final Map<Kind, Spray> SPRAYS = new EnumMap<>(Kind.class);

	static
	{
		SPRAYS.put(Kind.SPARK, SPARK_SPRAY);
		SPRAYS.put(Kind.DUST, DUST_SPRAY);
		SPRAYS.put(Kind.DROPLET, DROPLET_SPRAY);
		SPRAYS.put(Kind.EMBER, EMBER_SPRAY);
		SPRAYS.put(Kind.BUBBLE, BUBBLE_SPRAY);
		SPRAYS.put(Kind.GLINT, GLINT_SPRAY);
		SPRAYS.put(Kind.MOTE, MOTE_SPRAY);
		SPRAYS.put(Kind.SMOKE, SMOKE_SPRAY);
		SPRAYS.put(Kind.STAR, STAR_SPRAY);
	}

	/**
	 * WHAT: One particle: its kind, where it is, how fast it's going, its gravity, lifetime, age, spin, size and
	 * colour.
	 * FUNCTION: Plain fields that update() changes every frame.
	 * WHY: Plain fields keep the per-frame update fast, since hundreds can be alive at once.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Particle
	{
		final Kind kind;
		// Where it is: across the ground (x, y) and height above it (z).
		double x;
		double y;
		double z;
		// How fast it's moving each way, in units per second. Gravity only changes vz.
		double vx;
		double vy;
		double vz;
		// How hard it's pulled down; 0 means it floats.
		final double gravity;
		// How long it lives, and how long it's been alive, in seconds.
		final double life;
		double age;
		// Its colour as 0xRRGGBB: a ripple's or glow's colour, or a spray's tint (NO_TINT for the kind's own).
		int rgb;
		// How fast it tumbles, and how big it's drawn.
		final double spin;
		final float size;

		/**
		 * WHAT: Makes a particle that's ready to fly on its own.
		 * FUNCTION: Stores every value given.
		 * WHY: burst(), aim() and single() set the numbers once, then it looks after itself.
		 * PRE: life is more than 0. Speeds are units per second; gravity is units per second per second.
		 * POST: A new particle exists at age 0.
		 * RETURN: Nothing (a constructor).
		 * THROWS: IllegalArgumentException if kind is null or life isn't more than 0.
		 */
		Particle(Kind kind, double x, double y, double z, double vx, double vy, double vz, double gravity, double life,
			double spin, float size)
		{
			if (kind == null || !(life > 0))
			{
				throw new IllegalArgumentException("A particle needs a kind and a life above 0, not " + kind + ", " + life);
			}
			this.kind = kind;
			this.x = x;
			this.y = y;
			this.z = z;
			this.vx = vx;
			this.vy = vy;
			this.vz = vz;
			this.gravity = gravity;
			this.life = life;
			this.spin = spin;
			this.size = size;
		}

		/**
		 * WHAT: How far through its life it is, from 0 (just born) to 1 (about to vanish).
		 * FUNCTION: age / life, clamped.
		 * WHY: The overlay fades and grows particles by this.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: age divided by life, kept between 0 and 1
		 * THROWS: Nothing.
		 */
		double progress()
		{
			return Motion.clamp(age / life);
		}
	}

	private final List<Particle> live = new ArrayList<>();
	private final Random random;

	/**
	 * WHAT: Makes an empty particle system with its own dice.
	 * FUNCTION: Seeds the random numbers.
	 * WHY: A fixed seed means tests get the same spray every time.
	 * PRE: seed is any number.
	 * POST: No particles yet.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Particles(long seed)
	{
		random = new Random(seed);
	}

	/**
	 * WHAT: The particles alive right now.
	 * FUNCTION: Returns the list.
	 * WHY: The overlay draws from this list, and tests check it.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the live list itself (not a copy), so only read it
	 * THROWS: Nothing.
	 */
	List<Particle> getLive()
	{
		return live;
	}

	/**
	 * WHAT: The spray tuning for a kind, or null for the single shapes (RIPPLE and GLOW).
	 * FUNCTION: Looks the kind up in SPRAYS.
	 * WHY: Lets burst() refuse kinds that can't be sprayed, and lets tests check every spray kind has a tuning.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the tuning, or null
	 * THROWS: Nothing.
	 */
	static Spray sprayFor(Kind kind)
	{
		return kind == null ? null : SPRAYS.get(kind);
	}

	/**
	 * WHAT: Moves every particle on by dt seconds and drops the ones whose time is up.
	 *   1. Cap the step at MAX_STEP, so a frozen or minimised client doesn't fling everything away.
	 *   2. Age it, and remove it if its life is over.
	 *   3. Let gravity slow its rise (or speed its fall), then move it by its speed.
	 *   4. If something falling hits the ground, stop it there and let it skid a little.
	 * FUNCTION: As above, using one iterator so removing is safe.
	 * WHY: Called once a frame, using real time, so motion is smooth at any frame rate.
	 * PRE: Client thread. dt is 0 or more; anything else is treated as 0.
	 * POST: Particles have moved and aged; dead ones are gone.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, MAX_STEP) : 0;
		Iterator<Particle> it = live.iterator();
		while (it.hasNext())
		{
			Particle p = it.next();
			p.age += step;
			if (p.age >= p.life)
			{
				it.remove();
				continue;
			}
			p.vz -= p.gravity * step;
			p.x += p.vx * step;
			p.y += p.vy * step;
			p.z += p.vz * step;
			if (p.z < 0 && p.gravity > 0)
			{
				// Things that fall stop on the ground and slide a little.
				p.z = 0;
				p.vz = 0;
				p.vx *= SKID_KEEP;
				p.vy *= SKID_KEEP;
			}
		}
	}

	/**
	 * WHAT: Removes every particle at once.
	 * FUNCTION: Empties the list.
	 * WHY: For logging out, hopping or a new area, where old positions no longer mean anything.
	 * PRE: Client thread.
	 * POST: No particles are left.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		live.clear();
	}

	/**
	 * WHAT: Whether ripple rings are allowed. It follows the "Ground rings" setting.
	 * FUNCTION: single() skips new ripples while it's false, and the overlay hides ones already showing.
	 * WHY: Checking it here means every ring in the plugin listens to the setting.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	volatile boolean rings = true;

	/**
	 * WHAT: The colour the next bursts are tinted, as 0xRRGGBB, or NO_TINT for each kind's own colour.
	 * FUNCTION: burst() copies it into every particle it makes.
	 * WHY: Poison bubbles are green, venom drips are dark and burn embers are orange, but they're the same shapes. A
	 * tint lets one bubble shape serve them all. Effects sets it before a burst and puts it back after.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	int tint = NO_TINT;

	/**
	 * WHAT: Adds one still shape, a ripple ring or a glow, that grows and fades where it is.
	 * FUNCTION: Builds a Particle with no speed, gravity or spin and adds it.
	 * WHY: A ring on the ground or a flash of light is one shape, not a spray, so it has no speed or gravity.
	 * PRE: Client thread. rgb is 0xRRGGBB, size is its radius in local units, life is in seconds.
	 * POST: One particle is added, unless the cap is hit or it's a ripple with ground rings off.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if kind is null or life isn't more than 0.
	 */
	void single(Kind kind, double x, double y, double z, int rgb, float size, double life)
	{
		if (live.size() >= MAX_PARTICLES || (kind == Kind.RIPPLE && !rings))
		{
			return;
		}
		Particle p = new Particle(kind, x, y, z, 0, 0, 0, 0, life, 0, size);
		p.rgb = rgb;
		live.add(p);
	}

	/**
	 * WHAT: Adds one particle with exactly the speed, gravity, life, colour and size given.
	 * FUNCTION: It builds one Particle from the values passed in, with a random spin, and adds it unless MAX_PARTICLES
	 * is reached.
	 * WHY: burst() throws particles in random directions, but venom drips need to fall straight down on purpose.
	 * PRE: Client thread. Speeds are local units per second; rgb is 0xRRGGBB or NO_TINT.
	 * POST: One particle is added, unless the cap is hit.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if kind is null or life isn't more than 0.
	 */
	void aim(Kind kind, double x, double y, double z, double vx, double vy, double vz, double gravity, double life,
		int rgb, float size)
	{
		if (live.size() >= MAX_PARTICLES)
		{
			return;
		}
		Particle p = new Particle(kind, x, y, z, vx, vy, vz, gravity, life, randomSpin(), size);
		p.rgb = rgb;
		live.add(p);
	}

	/**
	 * WHAT: A random number between low and high.
	 * FUNCTION: low + random.nextDouble() * (high - low), using the same seeded random as every burst.
	 * WHY: Spreads drips about so no two look the same.
	 * PRE: None.
	 * POST: The random sequence moves on.
	 * RETURN: the number
	 * THROWS: Nothing.
	 */
	double between(double low, double high)
	{
		return low + random.nextDouble() * (high - low);
	}

	/**
	 * WHAT: A random tumble speed, from -MAX_SPIN to +MAX_SPIN radians per second.
	 * FUNCTION: between() centred on 0.
	 * WHY: A little spin makes each particle look different.
	 * PRE: None.
	 * POST: The random sequence moves on.
	 * RETURN: the spin
	 * THROWS: Nothing.
	 */
	private double randomSpin()
	{
		return between(-MAX_SPIN, MAX_SPIN);
	}

	/**
	 * WHAT: Throws a handful of particles out from one spot, like bubbles rising off a poison splat.
	 * FUNCTION: For each particle it picks a random direction around FULL_CIRCLE, then reads the kind's Spray: a
	 * speed, upward speed and life somewhere in each range, plus its gravity and size. Each particle takes the current
	 * tint.
	 * WHY: One call per moment gives a natural-looking spray, and every kind's tuning lives in its named Spray.
	 * PRE: Client thread. n is the count at normal size; amount scales it (the Effect size setting).
	 * POST: New particles are added, up to MAX_PARTICLES.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if kind has no Spray (RIPPLE and GLOW are made with single()).
	 */
	void burst(Kind kind, double x, double y, double z, int n, double amount)
	{
		Spray spray = sprayFor(kind);
		if (spray == null)
		{
			throw new IllegalArgumentException(kind + " can't be sprayed; use single()");
		}
		int count = (int) Math.round(n * amount);
		for (int i = 0; i < count && live.size() < MAX_PARTICLES; i++)
		{
			double angle = between(0, FULL_CIRCLE);
			double speed = between(spray.speedLow, spray.speedLow + spray.speedExtra);
			double up = between(spray.upLow, spray.upLow + spray.upExtra);
			double life = between(spray.lifeLow, spray.lifeLow + spray.lifeExtra);
			Particle made = new Particle(kind, x, y, z, Math.cos(angle) * speed, Math.sin(angle) * speed, up,
				spray.gravity, life, randomSpin(), spray.size);
			made.rgb = tint;
			live.add(made);
		}
	}
}
