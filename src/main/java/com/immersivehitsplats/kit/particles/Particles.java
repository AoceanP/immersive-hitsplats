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
package com.immersivehitsplats.kit.particles;

import com.immersivehitsplats.kit.core.Checks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Every live particle, and the physics that moves them.
 * FUNCTION: single() places a still one and aim() throws one. update() runs once a frame: it ages, pulls down, slows,
 * moves and lands every particle, remembers paths, drops the dead ones, and tells a LandingListener about each landing.
 * WHY: The bookkeeping and physics are the same for every kind, so they live in one place.
 * PRE: Client thread only. Positions are local units, z is height above the ground, and time is seconds.
 * POST: Particles age every frame and disappear when their life ends.
 * RETURN: Not applicable.
 * THROWS: See each method.
 *
 * @param <K> the kinds of particle
 */
public final class Particles<K extends ParticleKind>
{
	/** The most particles alive at once; past it, new ones are skipped. */
	public static final int MAX_PARTICLES = 400;
	/** The share of its sideways speed a particle keeps when it lands, so it skids a little. */
	public static final double SKID_KEEP = 0.6;
	/** The longest step update() takes, in seconds, so a frozen or minimised client doesn't fling everything away. */
	public static final double MAX_STEP = 0.1;
	/** One full circle, in radians. */
	public static final double FULL_CIRCLE = 2 * Math.PI;
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger DEBUG_LOG = LoggerFactory.getLogger(Particles.class);

	/** Every particle alive now. */
	private final List<Particle<K>> live = new ArrayList<>();
	/** A read-only view of live, for the overlay. */
	private final List<Particle<K>> liveView = Collections.unmodifiableList(live);
	private final Random random = new Random();
	/** Told about each landing after update() has moved everything. */
	private final LandingListener<K> listener;

	/** Sets up an empty set of particles. */
	public Particles(LandingListener<K> listener)
	{
		this.listener = Checks.notNull(listener, "listener");
	}

	/** Every particle alive now, oldest first. */
	public List<Particle<K>> getLive()
	{
		return liveView;
	}

	/** Places one still shape, such as a ring. Returns null if there was no room for it. */
	public Particle<K> single(K kind, double x, double y, double z, double life, int rgb, float size)
	{
		return aim(kind, x, y, z, 0, 0, 0, 0, life, rgb, size);
	}

	/**
	 * WHAT: Throws one particle.
	 * FUNCTION: Adds it with exactly the speed, gravity, life, colour and size given, unless MAX_PARTICLES are alive.
	 * WHY: Every piece of an effect is aimed on its own.
	 * PRE: Speeds are local units per second, and rgb is 0xRRGGBB.
	 * POST: One particle is added, unless there was no room.
	 * RETURN: the particle, or null if there was no room
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if life isn't a number above 0.
	 */
	public Particle<K> aim(K kind, double x, double y, double z, double vx, double vy, double vz, double gravity,
		double life, int rgb, float size)
	{
		Checks.notNull(kind, "kind");
		Checks.above(life, 0, "life");
		if (live.size() >= MAX_PARTICLES)
		{
			return null;
		}
		Particle<K> made = new Particle<>(kind, x, y, z, vx, vy, vz, gravity, life, rgb, size);
		live.add(made);
		return made;
	}

	/**
	 * WHAT: Moves everything on by dt seconds.
	 * FUNCTION: The step is at most MAX_STEP. Each particle ages, and is removed when its life is over. One that has
	 * landed only slides on. The others are pulled down by their gravity, slowed by their air drag, moved and turned.
	 * One that goes below the ground lands with land(). Then the listener hears about each landing.
	 * WHY: Called once a frame with real time, so motion is smooth at any frame rate.
	 * PRE: Client thread. dt is the time since the last frame, in seconds.
	 * POST: Particles have moved and aged, and dead ones are gone.
	 * RETURN: Nothing.
	 * THROWS: Nothing; a listener that fails is logged at debug level and skipped.
	 */
	public void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, MAX_STEP) : 0;
		List<Particle<K>> landed = new ArrayList<>();
		Iterator<Particle<K>> it = live.iterator();
		while (it.hasNext())
		{
			Particle<K> p = it.next();
			p.age += step;
			if (p.age >= p.life)
			{
				it.remove();
				continue;
			}
			move(p, step);
			if (p.z < 0 && p.gravity > 0)
			{
				land(p, landed);
			}
			else if (p.z < 0 && p.kind.vanishesBelowGround())
			{
				it.remove();
				continue;
			}
			if (p.path != null)
			{
				p.path.record(p.x, p.y, p.z, p.age);
			}
		}
		landed.forEach(this::report);
	}

	/** Moves one particle by its speed. The air, or the ground once it has landed, slows it smoothly. */
	private static <K extends ParticleKind> void move(Particle<K> p, double step)
	{
		double kept = Math.exp(-(p.grounded ? p.restSlide : p.airDrag) * step);
		p.vz = p.grounded ? 0 : (p.vz - p.gravity * step) * kept;
		p.vx *= kept;
		p.vy *= kept;
		p.x += p.vx * step;
		p.y += p.vy * step;
		p.z += p.vz * step;
		p.angle += p.spin * step;
	}

	/** Puts a falling particle on the ground, where it skids to a stop. */
	private static <K extends ParticleKind> void land(Particle<K> p, List<Particle<K>> landed)
	{
		p.z = 0;
		p.vz = 0;
		p.vx *= SKID_KEEP;
		p.vy *= SKID_KEEP;
		p.grounded = true;
		landed.add(p);
	}

	private void report(Particle<K> p)
	{
		try
		{
			listener.landed(p);
		}
		catch (RuntimeException e)
		{
			DEBUG_LOG.debug("Skipped one landing after an error", e);
		}
	}

	/** Removes every particle at once. */
	public void clear()
	{
		live.clear();
	}

	/** A random number from low up to high. */
	public double between(double low, double high)
	{
		return low + random.nextDouble() * (high - low);
	}
}
