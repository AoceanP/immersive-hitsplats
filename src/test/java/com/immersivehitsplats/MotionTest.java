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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * WHAT: Tests for how pops move (Rise, Arc and the MAX punch) and for the Edge pulse's safety limits.
 * FUNCTION: Each test checks the static maths in SplatOverlay and EdgePulseOverlay at key moments of a pop's or a
 * pulse's life, and that a Pop refuses bad input.
 * WHY: The motion is what people see, and the pulse's cooldown and smooth fade are what keep it from ever flashing.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class MotionTest
{
	/** How close two decimals must be to count as equal. */
	private static final double EPSILON = 1e-9;
	/** The most flashes a second photosensitivity guidance allows. */
	private static final double SAFE_FLASHES_PER_SECOND = 3;

	/**
	 * WHAT: A Rise pop goes straight up and never drifts.
	 * FUNCTION: Checks the start, the end and the sideways offset.
	 * WHY: Rise is the calm default.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void riseGoesStraightUp()
	{
		ImmersiveHitsplatsConfig.PopStyle rise = ImmersiveHitsplatsConfig.PopStyle.RISE;
		assertEquals(0, SplatOverlay.popRise(rise, 0), EPSILON);
		assertEquals(SplatOverlay.POP_RISE, SplatOverlay.popRise(rise, 1), EPSILON);
		assertEquals(0, SplatOverlay.popDrift(rise, 0.5, 1), EPSILON);
	}

	/**
	 * WHAT: An Arc pop climbs, then falls below where it started, drifting to its side.
	 * FUNCTION: Checks it's higher in the middle than at the start, lower at the end, and drifts right for side 1 and
	 * left for side -1.
	 * WHY: That's what makes Arc numbers fly.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void arcClimbsFallsAndDrifts()
	{
		ImmersiveHitsplatsConfig.PopStyle arc = ImmersiveHitsplatsConfig.PopStyle.ARC;
		assertEquals(0, SplatOverlay.popRise(arc, 0), EPSILON);
		assertTrue(SplatOverlay.popRise(arc, 0.4) > 0);
		assertEquals(-SplatOverlay.ARC_DROP, SplatOverlay.popRise(arc, 1), EPSILON);
		assertEquals(SplatOverlay.ARC_SIDE_PIXELS, SplatOverlay.popDrift(arc, 1, 1), EPSILON);
		assertEquals(-SplatOverlay.ARC_SIDE_PIXELS, SplatOverlay.popDrift(arc, 1, -1), EPSILON);
	}

	/**
	 * WHAT: A MAX pop punches in big, settles, and stops shaking.
	 * FUNCTION: Checks the scale at the start and after the punch, and that the shake is 0 once it's over.
	 * WHY: The punch is the critical-hit feel; the shake has to stop so MAX is readable.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void maxPunchesAndSettles()
	{
		assertEquals(SplatOverlay.CRIT_PUNCH, SplatOverlay.popScale(true, 0), EPSILON);
		assertEquals(SplatOverlay.CRIT_SIZE, SplatOverlay.popScale(true, SplatOverlay.CRIT_PUNCH_PART), EPSILON);
		assertEquals(0, SplatOverlay.popShake(true, SplatOverlay.CRIT_SHAKE_PART), EPSILON);
		assertEquals("Normal pops never shake", 0, SplatOverlay.popShake(false, 0.1), EPSILON);
		assertEquals("Normal pops settle to normal size", 1, SplatOverlay.popScale(false, 0.5), EPSILON);
	}

	/**
	 * WHAT: Pops fade in, stay solid, then fade out completely.
	 * FUNCTION: Checks the alpha at the start, in the middle and at the end.
	 * WHY: A pop that never quite fades would leave a ghost.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void popsFade()
	{
		assertEquals(0, SplatOverlay.popAlpha(0), EPSILON);
		assertEquals(1, SplatOverlay.popAlpha(SplatOverlay.POP_FADE_OUT_FROM / 2 + SplatOverlay.POP_FADE_IN / 2), EPSILON);
		assertEquals(0, SplatOverlay.popAlpha(1), EPSILON);
	}

	/**
	 * WHAT: A Pop refuses missing text, a missing style or a side that isn't 1 or -1.
	 * FUNCTION: Each bad call must throw.
	 * WHY: Bad input fails loudly where it's made (inside the plugin's safety net) instead of mid-frame.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void popRefusesBadInput()
	{
		ImmersiveHitsplatsConfig.PopStyle rise = ImmersiveHitsplatsConfig.PopStyle.RISE;
		assertThrows(NullPointerException.class, () -> new SplatOverlay.Pop(null, 0, 0, 0, 0, 0, 0, rise, 1, false));
		assertThrows(NullPointerException.class, () -> new SplatOverlay.Pop("MAX", 0, 0, 0, 0, 0, 0, null, 1, false));
		assertThrows(IllegalArgumentException.class, () -> new SplatOverlay.Pop("MAX", 0, 0, 0, 0, 0, 0, rise, 0, false));
	}

	/**
	 * WHAT: The Edge pulse can never flash faster than photosensitivity guidance allows.
	 * FUNCTION: Checks COOLDOWN_SECONDS gives fewer than SAFE_FLASHES_PER_SECOND pulses a second, and that mayStart()
	 * refuses a second pulse inside the cooldown but allows the first and one after it.
	 * WHY: This is the safety limit on a screen effect; it must never be weakened by accident.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void pulseNeverFlashesFast()
	{
		assertTrue(1 / EdgePulseOverlay.COOLDOWN_SECONDS < SAFE_FLASHES_PER_SECOND);
		assertTrue(EdgePulseOverlay.mayStart(10, Double.NaN));
		assertFalse(EdgePulseOverlay.mayStart(10.1, 10));
		assertTrue(EdgePulseOverlay.mayStart(10 + EdgePulseOverlay.COOLDOWN_SECONDS, 10));
	}

	/**
	 * WHAT: The Edge pulse swells and fades smoothly and stays soft.
	 * FUNCTION: Checks it starts and ends at 0, peaks at its strength when the fade-in ends, and never goes above
	 * STRONG.
	 * WHY: A smooth, soft pulse is gentle on the eyes; a hard switch would be a flash.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void pulseIsSmoothAndSoft()
	{
		double peak = EdgePulseOverlay.STRONG;
		assertEquals(0, EdgePulseOverlay.alpha(0, peak), EPSILON);
		assertEquals(peak, EdgePulseOverlay.alpha(EdgePulseOverlay.FADE_IN_PART, peak), EPSILON);
		assertEquals(0, EdgePulseOverlay.alpha(1, peak), EPSILON);
		assertEquals("Outside its life it draws nothing", 0, EdgePulseOverlay.alpha(-1, peak), EPSILON);
		assertTrue(EdgePulseOverlay.STRONG <= 0.5 && EdgePulseOverlay.GENTLE < EdgePulseOverlay.STRONG);
	}

	/**
	 * WHAT: Checks that running code throws a given kind of exception.
	 * FUNCTION: Runs code; passes if it throws type, fails otherwise.
	 * WHY: JUnit 4.13's assertThrows works too, but this keeps the intent obvious and the test Java 11 friendly.
	 * PRE: type and code aren't null.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError if nothing, or the wrong kind, is thrown.
	 */
	private static void assertThrows(Class<? extends Throwable> type, Runnable code)
	{
		try
		{
			code.run();
		}
		catch (Throwable t)
		{
			assertTrue("Expected " + type.getSimpleName() + " but got " + t, type.isInstance(t));
			return;
		}
		throw new AssertionError("Expected " + type.getSimpleName() + " but nothing was thrown");
	}
}
