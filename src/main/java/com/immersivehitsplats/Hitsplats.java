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

import net.runelite.api.HitsplatID;

/**
 * WHAT: The plugin's decisions, with no game client involved: which effect a hitsplat gets, and whether HP or Prayer
 * really went up.
 * FUNCTION: kindOf() sorts a hitsplat's type and amount into a Kind. isThrallMax() tells a thrall's max hit from yours.
 * gain() compares two readings of a stat and says how much it rose, ignoring level-ups. worthShowing() filters out
 * tiny gains, and gainText() writes the pop.
 * WHY: These choices decide whether anything plays at all. Keeping them apart from the client means tests can check
 * every one of them.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Hitsplats
{
	/** A reading that hasn't been taken yet, like just after logging in. */
	static final int UNKNOWN = -1;
	/** The most a thrall can hit for: a greater one's max. Lesser ones hit 1 and superior ones 2. */
	static final int THRALL_MAX = 3;

	/**
	 * WHAT: The effect a hitsplat gets.
	 * FUNCTION: Each kind has its own effect in Effects; NONE plays nothing.
	 * WHY: Poison, venom, burn, bleed and disease each have their own hitsplat, and max hits and big hits deserve a
	 * moment of their own.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Kind
	{
		POISON, VENOM, BURN, BLEED, DISEASE, MAX_HIT, BIG_HIT, NONE
	}

	/**
	 * WHAT: Not used: everything here is static.
	 * FUNCTION: A private constructor stops anyone making one.
	 * WHY: It's a box of helpers, not a thing.
	 * PRE: None.
	 * POST: Not applicable.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private Hitsplats()
	{
	}

	/**
	 * WHAT: Whether a hitsplat type is a max hit (the game's own max-hit splat).
	 * FUNCTION: It checks the type against every DAMAGE_MAX_ME colour in HitsplatID.
	 * WHY: The game already knows when a hit was your max, so the plugin doesn't have to guess.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a max hit
	 * THROWS: Nothing.
	 */
	static boolean isMaxHit(int type)
	{
		switch (type)
		{
			case HitsplatID.DAMAGE_MAX_ME:
			case HitsplatID.DAMAGE_MAX_ME_CYAN:
			case HitsplatID.DAMAGE_MAX_ME_ORANGE:
			case HitsplatID.DAMAGE_MAX_ME_YELLOW:
			case HitsplatID.DAMAGE_MAX_ME_WHITE:
			case HitsplatID.DAMAGE_MAX_ME_POISE:
				return true;
			default:
				return false;
		}
	}

	/**
	 * WHAT: Whether a max hit is your thrall's, not yours.
	 * FUNCTION: It is when your thrall is out and the hit is no more than THRALL_MAX.
	 * WHY: The game shows a thrall's hits as yours, max hits too. Yours are hardly ever that small by the time you can
	 * summon one, so the amount tells them apart.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for a thrall's max hit
	 * THROWS: Nothing.
	 */
	static boolean isThrallMax(int type, int amount, boolean thrallOut)
	{
		return thrallOut && amount <= THRALL_MAX && isMaxHit(type);
	}

	/**
	 * WHAT: Whether a hitsplat type is ordinary damage (yours, someone else's, or on you).
	 * FUNCTION: It checks the type against the red and coloured DAMAGE hitsplats in HitsplatID, and max hits.
	 * WHY: Only real damage can be a big hit; a heal or a block of 0 can't.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true for damage
	 * THROWS: Nothing.
	 */
	static boolean isDamage(int type)
	{
		switch (type)
		{
			case HitsplatID.DAMAGE_ME:
			case HitsplatID.DAMAGE_OTHER:
			case HitsplatID.DAMAGE_ME_CYAN:
			case HitsplatID.DAMAGE_OTHER_CYAN:
			case HitsplatID.DAMAGE_ME_ORANGE:
			case HitsplatID.DAMAGE_OTHER_ORANGE:
			case HitsplatID.DAMAGE_ME_YELLOW:
			case HitsplatID.DAMAGE_OTHER_YELLOW:
			case HitsplatID.DAMAGE_ME_WHITE:
			case HitsplatID.DAMAGE_OTHER_WHITE:
			case HitsplatID.DAMAGE_ME_POISE:
			case HitsplatID.DAMAGE_OTHER_POISE:
				return true;
			default:
				return isMaxHit(type);
		}
	}

	/**
	 * WHAT: The effect a hitsplat gets.
	 * FUNCTION: Poison, venom, burn, bleed and disease splats map to their own kind. A max hit is MAX_HIT. Other damage
	 * of at least bigHitFrom is BIG_HIT, unless bigHitFrom is 0 or less, which turns big hits off. Anything else,
	 * including a 0, is NONE.
	 * WHY: One place decides, so the plugin and the tests agree.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the kind, never null
	 * THROWS: Nothing.
	 */
	static Kind kindOf(int type, int amount, int bigHitFrom)
	{
		switch (type)
		{
			case HitsplatID.POISON:
				return Kind.POISON;
			case HitsplatID.VENOM:
				return Kind.VENOM;
			case HitsplatID.BURN:
				return Kind.BURN;
			case HitsplatID.BLEED:
				return Kind.BLEED;
			case HitsplatID.DISEASE:
				return Kind.DISEASE;
			default:
				break;
		}
		if (amount <= 0)
		{
			return Kind.NONE;
		}
		if (isMaxHit(type))
		{
			return Kind.MAX_HIT;
		}
		if (bigHitFrom > 0 && amount >= bigHitFrom && isDamage(type))
		{
			return Kind.BIG_HIT;
		}
		return Kind.NONE;
	}

	/**
	 * WHAT: How much a stat really went up between two readings.
	 * FUNCTION: If either reading is unknown, or the real level changed (a level-up, which raises the boosted level
	 * too), it's 0. Otherwise it's how far the boosted level rose, or 0 if it didn't rise.
	 * WHY: Eating, drinking and praying at an altar raise the boosted level. Levelling up does too, but that isn't
	 * something you healed, and the game already celebrates it.
	 * PRE: Levels are 0 or more, or UNKNOWN.
	 * POST: Nothing changes.
	 * RETURN: the gain, 0 or more
	 * THROWS: Nothing.
	 */
	static int gain(int boostedBefore, int boostedNow, int realBefore, int realNow)
	{
		if (boostedBefore < 0 || boostedNow < 0 || realBefore != realNow)
		{
			return 0;
		}
		return Math.max(0, boostedNow - boostedBefore);
	}

	/**
	 * WHAT: Whether a gain is big enough to pop.
	 * FUNCTION: It's worth showing when it's at least smallest, and always at least 1.
	 * WHY: HP comes back 1 point at a time on its own. Skipping 1s by default keeps the pops for food and potions.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when it should pop
	 * THROWS: Nothing.
	 */
	static boolean worthShowing(int gain, int smallest)
	{
		return gain >= Math.max(1, smallest);
	}

	/**
	 * WHAT: Whether you just came back from dying.
	 * FUNCTION: Your HP was 0 and now isn't.
	 * WHY: Respawning fills HP and Prayer, and "+99 HP" would be a strange thing to celebrate.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true just after a respawn
	 * THROWS: Nothing.
	 */
	static boolean respawned(int hpBefore, int hpNow)
	{
		return hpBefore == 0 && hpNow > 0;
	}

	/**
	 * WHAT: A gain pop's text, like "+10 HP".
	 * FUNCTION: "+", the amount, a space and the stat's short name.
	 * WHY: Matches the "+1 Logs" style of Immersive Skilling.
	 * PRE: stat is a short name like "HP" or "Prayer".
	 * POST: Nothing changes.
	 * RETURN: the text
	 * THROWS: Nothing.
	 */
	static String gainText(int amount, String stat)
	{
		return "+" + amount + " " + stat;
	}

	/**
	 * WHAT: A gain pop's text, with or without the stat's name.
	 * FUNCTION: gainText(amount, stat) when words is true, otherwise "+" and the amount alone, like "+6".
	 * WHY: The Gain words setting lets players drop the name.
	 * PRE: stat is a short name like "HP" or "Prayer".
	 * POST: Nothing changes.
	 * RETURN: the text
	 * THROWS: Nothing.
	 */
	static String gainText(int amount, String stat, boolean words)
	{
		return words ? gainText(amount, stat) : "+" + amount;
	}

	/** A max hit pop's text. The game's splat already shows the number, so the pop just says what it was. */
	static final String MAX_TEXT = "MAX";
}
