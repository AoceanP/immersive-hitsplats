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

import com.immersivehitsplats.kit.core.Motion;

/**
 * WHAT: One particle: its kind, where it is, how fast it's going, its gravity, lifetime, age, colour, spin and size,
 * plus the extras some effects use: a phase, air drag, a path memory, and an extra for the kind's own look.
 * FUNCTION: Plain public fields. Particles makes every particle and update() moves and ages it. The drawing reads the
 * fields, and an effect may set the extras on one it has just made.
 * WHY: Hundreds of these move every frame, so they're kept as bare fields with no getters or copying in the way.
 * PRE: x and y are local units, z is height above the ground, time is in seconds. Only the client thread touches
 * them, so there's no locking.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 *
 * @param <K> the kinds of particle
 */
public final class Particle<K extends ParticleKind>
{
	/** What kind of particle it is; decides how it's drawn and its flight rules. */
	public final K kind;
	/** Where it is across the ground, in local units. */
	public double x;
	/** Where it is along the ground, in local units. */
	public double y;
	/** How high it is above the ground, in local units. */
	public double z;
	/** Its speed across the ground, in local units per second. */
	public double vx;
	/** Its speed along the ground, in local units per second. */
	public double vy;
	/** Its upward speed, in local units per second. */
	public double vz;
	/** How fast it's pulled down, in local units per second squared. */
	public double gravity;
	/** How long it lives, in seconds; always above 0. Shorten it with endSoon(), never lengthen it. */
	public double life;
	/** How long it has lived so far, in seconds. */
	public double age;
	/** Its colour as 0xRRGGBB. */
	public int rgb;
	/** How fast it spins, in radians per second. */
	public double spin;
	/** A random offset, 0 to a full circle, so no two move in step. */
	public double phase;
	/** How big it's drawn; what the number means is up to its kind. */
	public float size;
	/** How fast the air slows it, per second: its speed is multiplied by e to the minus this each second. 0 is none. */
	public double airDrag;
	/** True once it has come down to stay. */
	public boolean grounded;
	/** How fast the ground slows it, per second, in the same way as airDrag. */
	public double restSlide;
	/** Its turn on the screen, in radians. */
	public double angle;
	/** Where it has been, for a curving trail; null when it keeps no memory. */
	public PathMemory path;
	/** The kind's own extra look for this particle (a shape, a colour ramp), or null. */
	public Object extra;

	/**
	 * WHAT: Makes one particle.
	 * FUNCTION: Stores the values given; everything else starts at 0.
	 * WHY: Only Particles makes particles, after checking what it was given.
	 * PRE: kind isn't null and life is above 0 (Particles checks both).
	 * POST: The particle is ready to add.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Particle(K kind, double x, double y, double z, double vx, double vy, double vz, double gravity, double life,
		int rgb, float size)
	{
		this.kind = kind;
		this.x = x;
		this.y = y;
		this.z = z;
		this.vx = vx;
		this.vy = vy;
		this.vz = vz;
		this.gravity = gravity;
		this.life = life;
		this.rgb = rgb;
		this.size = size;
	}

	/**
	 * WHAT: How far through its life it is.
	 * FUNCTION: age / life, clamped to 0..1.
	 * WHY: Overlays fade and shrink particles by this.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 when new, 1 at the end of its life
	 * THROWS: Nothing.
	 */
	public double progress()
	{
		return Motion.clamp(age / life);
	}

	/**
	 * WHAT: Ends the particle soon: within seconds from now, or sooner if its life was already shorter.
	 * FUNCTION: Sets life to the smaller of life and age + seconds. Anything not above 0 (or NaN) means now.
	 * WHY: A spark that hits the ground winks out at once instead of lying there glowing.
	 * PRE: None.
	 * POST: The particle lives at most seconds longer; the next update() removes it once its life is reached.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void endSoon(double seconds)
	{
		double left = seconds > 0 ? seconds : 0;
		life = Math.max(Double.MIN_VALUE, Math.min(life, age + left));
	}
}
