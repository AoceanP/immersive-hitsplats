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
import net.runelite.api.HitsplatID;
import org.junit.Test;

/**
 * WHAT: Tests for sorting hitsplats into effects, finding real HP and Prayer gains, and the pop text.
 * FUNCTION: Each test feeds Hitsplats the game's real hitsplat types or sample readings and checks the answer.
 * WHY: These decide whether anything plays at all, so a wrong answer means a missed max hit or a pop for a level-up.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class HitsplatsTest
{
	/** A big hit threshold for the tests. */
	private static final int BIG = 40;

	/**
	 * WHAT: Each damage-over-time splat gets its own effect.
	 * FUNCTION: Checks poison, venom, burn, bleed and disease, whatever their amount.
	 * WHY: These are the effects the plugin was asked for.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void damageOverTimeSplats()
	{
		assertEquals(Hitsplats.Kind.POISON, Hitsplats.kindOf(HitsplatID.POISON, 6, BIG));
		assertEquals(Hitsplats.Kind.VENOM, Hitsplats.kindOf(HitsplatID.VENOM, 20, BIG));
		assertEquals(Hitsplats.Kind.BURN, Hitsplats.kindOf(HitsplatID.BURN, 3, BIG));
		assertEquals(Hitsplats.Kind.BLEED, Hitsplats.kindOf(HitsplatID.BLEED, 4, BIG));
		assertEquals(Hitsplats.Kind.DISEASE, Hitsplats.kindOf(HitsplatID.DISEASE, 1, BIG));
	}

	/**
	 * WHAT: Every colour of max hit splat is a max hit, even a small one.
	 * FUNCTION: Checks each DAMAGE_MAX_ME type.
	 * WHY: A low level's max is still their max.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void maxHits()
	{
		int[] types = {HitsplatID.DAMAGE_MAX_ME, HitsplatID.DAMAGE_MAX_ME_CYAN, HitsplatID.DAMAGE_MAX_ME_ORANGE,
			HitsplatID.DAMAGE_MAX_ME_YELLOW, HitsplatID.DAMAGE_MAX_ME_WHITE, HitsplatID.DAMAGE_MAX_ME_POISE};
		for (int type : types)
		{
			assertEquals(Hitsplats.Kind.MAX_HIT, Hitsplats.kindOf(type, 12, BIG));
			assertTrue(Hitsplats.isMaxHit(type));
		}
		assertFalse(Hitsplats.isMaxHit(HitsplatID.DAMAGE_ME));
	}

	/**
	 * WHAT: Big hits start at the threshold, and 0 turns them off.
	 * FUNCTION: Checks just under, at, and with the threshold at 0.
	 * WHY: The setting has to mean exactly what it says.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void bigHits()
	{
		assertEquals(Hitsplats.Kind.NONE, Hitsplats.kindOf(HitsplatID.DAMAGE_ME, BIG - 1, BIG));
		assertEquals(Hitsplats.Kind.BIG_HIT, Hitsplats.kindOf(HitsplatID.DAMAGE_ME, BIG, BIG));
		assertEquals("Hits on you count too", Hitsplats.Kind.BIG_HIT, Hitsplats.kindOf(HitsplatID.DAMAGE_OTHER, BIG, BIG));
		assertEquals("0 turns big hits off", Hitsplats.Kind.NONE, Hitsplats.kindOf(HitsplatID.DAMAGE_ME, 90, 0));
	}

	/**
	 * WHAT: Blocks, heals and zeros play nothing.
	 * FUNCTION: Checks a block, a heal splat and a 0 max hit.
	 * WHY: Only real hits and damage over time get effects; a 0 isn't a moment.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void nothingForBlocksAndHeals()
	{
		assertEquals(Hitsplats.Kind.NONE, Hitsplats.kindOf(HitsplatID.BLOCK_ME, 0, BIG));
		assertEquals(Hitsplats.Kind.NONE, Hitsplats.kindOf(HitsplatID.HEAL, 50, BIG));
		assertEquals(Hitsplats.Kind.NONE, Hitsplats.kindOf(HitsplatID.DAMAGE_MAX_ME, 0, BIG));
	}

	/**
	 * WHAT: A gain is how far the boosted level rose, and nothing when it fell.
	 * FUNCTION: Checks eating (rise), taking damage (fall) and no change.
	 * WHY: Only rises pop.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void gains()
	{
		assertEquals(20, Hitsplats.gain(60, 80, 99, 99));
		assertEquals(0, Hitsplats.gain(80, 60, 99, 99));
		assertEquals(0, Hitsplats.gain(80, 80, 99, 99));
		assertEquals("Brews boost above the real level", 16, Hitsplats.gain(99, 115, 99, 99));
	}

	/**
	 * WHAT: Level-ups and unknown readings are never gains.
	 * FUNCTION: Checks a real level change and an UNKNOWN reading on either side.
	 * WHY: Levelling Hitpoints raises your HP too, and the first reading after logging in has nothing to compare to.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void levelUpsAndUnknownsAreNotGains()
	{
		assertEquals(0, Hitsplats.gain(70, 71, 70, 71));
		assertEquals(0, Hitsplats.gain(Hitsplats.UNKNOWN, 99, Hitsplats.UNKNOWN, 99));
		assertEquals(0, Hitsplats.gain(50, Hitsplats.UNKNOWN, 99, 99));
	}

	/**
	 * WHAT: Small gains are filtered by Smallest gain, and never below 1.
	 * FUNCTION: Checks HP coming back by 1 at the default 2, and at 1, and a setting of 0.
	 * WHY: Natural regeneration would otherwise pop every minute.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void smallestGain()
	{
		assertFalse(Hitsplats.worthShowing(1, 2));
		assertTrue(Hitsplats.worthShowing(2, 2));
		assertTrue(Hitsplats.worthShowing(1, 1));
		assertFalse("0 is never a gain", Hitsplats.worthShowing(0, 0));
	}

	/**
	 * WHAT: Coming back from 0 HP is a respawn.
	 * FUNCTION: Checks 0 to full, and an ordinary heal.
	 * WHY: Respawning refills everything, and that isn't a heal.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void respawns()
	{
		assertTrue(Hitsplats.respawned(0, 99));
		assertFalse(Hitsplats.respawned(1, 21));
		assertFalse(Hitsplats.respawned(Hitsplats.UNKNOWN, 99));
	}

	/**
	 * WHAT: Pop text reads the way the series writes it.
	 * FUNCTION: Checks "+10 HP", "+7 Prayer", the number alone with Gain words off ("+6", "+1"), and "MAX".
	 * WHY: These are what people see.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void popText()
	{
		assertEquals("+10 HP", Hitsplats.gainText(10, "HP"));
		assertEquals("+7 Prayer", Hitsplats.gainText(7, "Prayer"));
		assertEquals("+7 Prayer", Hitsplats.gainText(7, "Prayer", true));
		assertEquals("+6", Hitsplats.gainText(6, "Prayer", false));
		assertEquals("+1", Hitsplats.gainText(1, "HP", false));
		assertEquals("MAX", Hitsplats.MAX_TEXT);
	}

	/**
	 * WHAT: Bigger gains sparkle more, up to a limit.
	 * FUNCTION: Checks a tiny gain, a shark, and a full restore.
	 * WHY: A full restore shouldn't flood the screen.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void motes()
	{
		assertEquals(Effects.GAIN_MOTES_FEWEST, Effects.motesFor(2));
		assertTrue(Effects.motesFor(20) > Effects.motesFor(2));
		assertEquals(Effects.GAIN_MOTES_MOST, Effects.motesFor(99));
	}

	/** Only a small max hit with a thrall out is a thrall's. */
	@Test
	public void thrallMaxHitsAreTold()
	{
		assertTrue(Hitsplats.isThrallMax(HitsplatID.DAMAGE_MAX_ME, 3, true));
		assertFalse(Hitsplats.isThrallMax(HitsplatID.DAMAGE_MAX_ME, 4, true));
		assertFalse(Hitsplats.isThrallMax(HitsplatID.DAMAGE_MAX_ME, 3, false));
		assertFalse(Hitsplats.isThrallMax(HitsplatID.DAMAGE_ME, 2, true));
	}
}
