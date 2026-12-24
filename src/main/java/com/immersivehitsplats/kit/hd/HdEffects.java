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
package com.immersivehitsplats.kit.hd;

import com.immersivehitsplats.kit.core.Checks;
import com.immersivehitsplats.kit.paint.HdPainter;
import com.immersivehitsplats.kit.particles.Particle;
import com.immersivehitsplats.kit.particles.Particles;
import com.immersivehitsplats.kit.particles.PathMemory;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * WHAT: The HD effects engine: the particles, with their motion, their landings and their drawing.
 * FUNCTION: add() and still() put particles in with an HdLook attached. update() gives embers, smoke and flames their
 * own motion, runs the particles, then keeps each kind to its ground rule. draw() draws what's on the ground first,
 * then what's in the air.
 * WHY: Every effect is made of the same few kinds, so they're moved and drawn in one place.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: See each method.
 */
public final class HdEffects
{
	/** How long a spark glows on after it lands, in seconds. */
	public static final double SPARK_LANDED_SECONDS = 0.08;
	/** How fast a piece on the ground slides to a stop, per second. */
	public static final double REST_SLIDE_RATE = 7;

	private final Particles<HdKind> particles = new Particles<>(HdEffects::landed);
	private final HdPainter painter;
	private final HdDraw drawing;

	/** Sets up the engine with the painter that draws it. */
	public HdEffects(HdPainter painter)
	{
		this.painter = Checks.notNull(painter, "painter");
		drawing = new HdDraw(painter);
	}

	public Particles<HdKind> getParticles()
	{
		return particles;
	}

	public HdPainter getPainter()
	{
		return painter;
	}

	/** A random number from low up to high. */
	public double between(double low, double high)
	{
		return particles.between(low, high);
	}

	/**
	 * WHAT: Throws one particle, turned and phased at random.
	 * FUNCTION: The particles' aim(), then a random angle and phase, REST_SLIDE_RATE and a new HdLook.
	 * WHY: Every effect adds its moving pieces this way.
	 * PRE: Speeds are local units per second, life is in seconds, and size is in pixels at a scale of 1.
	 * POST: One particle is added, unless there was no room.
	 * RETURN: the particle, or null if there was no room
	 * THROWS: NullPointerException if kind is null; IllegalArgumentException if life isn't a number above 0.
	 */
	public Particle<HdKind> add(HdKind kind, double x, double y, double z, double vx, double vy, double vz,
		double gravity, double life, int rgb, double size)
	{
		Particle<HdKind> p = particles.aim(kind, x, y, z, vx, vy, vz, gravity, life, rgb, (float) size);
		if (p != null)
		{
			p.angle = between(0, Particles.FULL_CIRCLE);
			p.phase = between(0, Particles.FULL_CIRCLE);
			p.restSlide = REST_SLIDE_RATE;
			p.extra = new HdLook();
		}
		return p;
	}

	/** Places one still particle, such as a ring. Returns null if there was no room for it. */
	public Particle<HdKind> still(HdKind kind, double x, double y, double z, double life, int rgb, double size)
	{
		Particle<HdKind> p = particles.single(kind, x, y, z, life, rgb, (float) size);
		if (p != null)
		{
			p.extra = new HdLook();
		}
		return p;
	}

	/** Gives a particle a trail that remembers this many spots. Does nothing if p is null. */
	public static void remember(Particle<HdKind> p, int spots)
	{
		if (p != null)
		{
			p.path = new PathMemory(spots);
		}
	}

	/** A particle's look. One without a look gets a plain one, so drawing never fails. */
	public static HdLook look(Particle<HdKind> p)
	{
		Object extra = p.extra;
		if (extra instanceof HdLook)
		{
			return (HdLook) extra;
		}
		HdLook look = new HdLook();
		p.extra = look;
		return look;
	}

	/** Moves everything on by dt seconds: each kind's own motion, then the particles, then the ground rules. */
	public void update(double dt)
	{
		double step = Math.min(dt > 0 ? dt : 0, Particles.MAX_STEP);
		if (step > 0)
		{
			particles.getLive().forEach(p -> HdBehaviour.run(p, step));
		}
		particles.update(dt);
		particles.getLive().forEach(HdEffects::holdToGround);
	}

	/** Draws everything: what lies on the ground first, then what's in the air. */
	public void draw(Graphics2D g)
	{
		List<Particle<HdKind>> live = particles.getLive();
		for (Particle<HdKind> p : live)
		{
			if (p.kind.onGround())
			{
				drawing.ring(g, p);
			}
		}
		for (Particle<HdKind> p : live)
		{
			Point2D spot = p.kind.onGround() ? null : painter.project(p.x, p.y, p.z);
			if (spot != null)
			{
				drawing.air(g, p, spot.getX(), spot.getY());
			}
		}
	}

	/** Removes everything at once. */
	public void clear()
	{
		particles.clear();
	}

	/** Keeps smoke and glints from sinking into the ground. */
	private static void holdToGround(Particle<HdKind> p)
	{
		if (p.z < 0 && p.kind.ground() == HdKind.Ground.HOLDS)
		{
			p.z = 0;
			p.vz = Math.max(0, p.vz);
		}
	}

	/** An ember dies when it lands, and a spark glows on for a moment. */
	private static void landed(Particle<HdKind> p)
	{
		if (p.kind.ground() == HdKind.Ground.DIES)
		{
			p.endSoon(0);
		}
		else if (p.kind == HdKind.SPARK)
		{
			p.endSoon(SPARK_LANDED_SECONDS);
		}
	}
}
