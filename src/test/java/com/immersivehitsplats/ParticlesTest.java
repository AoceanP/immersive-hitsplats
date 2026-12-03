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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;

/**
 * WHAT: Tests for the particle engine: every spray kind has a tuning, bursts stay inside their tuning and the cap,
 * and bad requests are refused.
 * FUNCTION: Each test builds a Particles with a fixed seed and checks what it makes.
 * WHY: The tunings moved from inline numbers into named Spray constants; these make sure nothing was lost or swapped.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class ParticlesTest
{
	/** A fixed seed, so every run gets the same spray. */
	private static final long SEED = 7;
	/** How many particles a test burst asks for. */
	private static final int COUNT = 50;
	/** Normal effect size. */
	private static final double NORMAL = 1.0;

	/**
	 * WHAT: Every kind except the single shapes has a spray tuning.
	 * FUNCTION: Checks sprayFor() for each kind: RIPPLE and GLOW have none, every other kind has one.
	 * WHY: A spray kind without a tuning would throw the first time it played.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void everySprayKindHasATuning()
	{
		for (Particles.Kind kind : Particles.Kind.values())
		{
			if (kind == Particles.Kind.RIPPLE || kind == Particles.Kind.GLOW)
			{
				assertNull(kind + " is a single shape", Particles.sprayFor(kind));
			}
			else
			{
				assertNotNull(kind + " needs a Spray", Particles.sprayFor(kind));
			}
		}
	}

	/**
	 * WHAT: A burst's particles stay inside their kind's tuning.
	 * FUNCTION: Bursts every spray kind and checks each particle's life, size and upward speed fall in its ranges.
	 * WHY: Proves the Spray numbers are read the way the old inline ranges were.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void burstsStayInsideTheirTuning()
	{
		for (Particles.Kind kind : Particles.Kind.values())
		{
			Particles.Spray spray = Particles.sprayFor(kind);
			if (spray == null)
			{
				continue;
			}
			Particles particles = new Particles(SEED);
			particles.burst(kind, 0, 0, 0, COUNT, NORMAL);
			assertEquals(COUNT, particles.getLive().size());
			double upA = spray.upLow;
			double upB = spray.upLow + spray.upExtra;
			for (Particles.Particle p : particles.getLive())
			{
				assertTrue(kind + " life", p.life >= spray.lifeLow && p.life <= spray.lifeLow + spray.lifeExtra);
				assertEquals(kind + " size", spray.size, p.size, 0);
				assertTrue(kind + " up", p.vz >= Math.min(upA, upB) && p.vz <= Math.max(upA, upB));
				assertTrue(kind + " spin", Math.abs(p.spin) <= Particles.MAX_SPIN);
			}
		}
	}

	/**
	 * WHAT: Bursts never go past MAX_PARTICLES.
	 * FUNCTION: Asks for far more than the cap and counts what's alive.
	 * WHY: The cap keeps a busy fight from piling up thousands of particles.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void burstsRespectTheCap()
	{
		Particles particles = new Particles(SEED);
		particles.burst(Particles.Kind.SPARK, 0, 0, 0, Particles.MAX_PARTICLES * 2, NORMAL);
		assertEquals(Particles.MAX_PARTICLES, particles.getLive().size());
	}

	/**
	 * WHAT: Spraying a single shape is refused, and a particle needs a kind and a life.
	 * FUNCTION: burst(GLOW) and a particle with no life must each throw IllegalArgumentException.
	 * WHY: Bad requests fail loudly inside the plugin's safety net instead of drawing something broken.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void badRequestsAreRefused()
	{
		try
		{
			new Particles(SEED).burst(Particles.Kind.GLOW, 0, 0, 0, COUNT, NORMAL);
			fail("GLOW can't be sprayed");
		}
		catch (IllegalArgumentException expected)
		{
			// Refused, as it should be.
		}
		try
		{
			new Particles.Particle(Particles.Kind.SPARK, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1f);
			fail("A particle needs a life above 0");
		}
		catch (IllegalArgumentException expected)
		{
			// Refused, as it should be.
		}
	}

	/**
	 * WHAT: Ground rings off stops new ripples.
	 * FUNCTION: Turns rings off, asks for a ripple and a glow, and checks only the glow was added.
	 * WHY: Ground rings is off by default in this plugin.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void ringsOffStopsRipples()
	{
		Particles particles = new Particles(SEED);
		particles.rings = false;
		particles.single(Particles.Kind.RIPPLE, 0, 0, 0, 0, 1f, 1);
		particles.single(Particles.Kind.GLOW, 0, 0, 0, 0, 1f, 1);
		assertEquals(1, particles.getLive().size());
		assertEquals(Particles.Kind.GLOW, particles.getLive().get(0).kind);
	}

	/**
	 * WHAT: A particle swells once: nothing at birth, fullest halfway, nothing at the end.
	 * FUNCTION: Checks SplatOverlay.swell() at 0, a half and 1.
	 * WHY: Embers, motes, glints and glows breathe with it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void swellsOnce()
	{
		double epsilon = 1e-9;
		assertEquals(0, SplatOverlay.swell(0), epsilon);
		assertEquals(1, SplatOverlay.swell(NORMAL / 2), epsilon);
		assertEquals(0, SplatOverlay.swell(1), epsilon);
	}
}
