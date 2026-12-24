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
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import net.runelite.api.Actor;

/**
 * Works out where the game puts each number. It has four places on everyone, and fills them by its own rule. This
 * follows that rule, so an effect can sit round the right number.
 */
final class SplatSlots
{
	/** The place of a hitsplat that the game never shows, as all four places were in use. */
	static final int NOT_SHOWN = -1;
	/** The places the game has for numbers on one person or monster. */
	static final int SPLAT_PLACES = 4;
	/** How far each place is from the middle of the body, in screen pixels: to the right, and up. */
	private static final int[] PLACE_RIGHT =
	{
		0, 0, -15, 15
	};
	private static final int[] PLACE_UP =
	{
		0, 20, 10, 10
	};

	/** For everyone with a number showing: when each place is free again, as a game cycle. */
	private final Map<Actor, int[]> taken = new IdentityHashMap<>();

	/**
	 * Notes a new number, and returns its place, 0 to 3. The game starts looking just after the last place still in
	 * use. With all four in use it doesn't show the new number, so this returns NOT_SHOWN.
	 */
	int take(Actor actor, int now, int until)
	{
		int[] ends = taken.computeIfAbsent(Checks.notNull(actor, "actor"), someone -> new int[SPLAT_PLACES]);
		int start = 0;
		boolean full = true;
		for (int i = 0; i < SPLAT_PLACES; i++)
		{
			if (ends[i] > now)
			{
				start = (i + 1) % SPLAT_PLACES;
			}
			else
			{
				full = false;
			}
		}
		if (full)
		{
			return NOT_SHOWN;
		}
		int place = start;
		while (ends[place] > now)
		{
			place = (place + 1) % SPLAT_PLACES;
		}
		ends[place] = until;
		return place;
	}

	/** How far right of the middle a place is, in pixels. */
	static int right(int place)
	{
		return PLACE_RIGHT[Checks.inRange(place, 0, SPLAT_PLACES - 1, "place")];
	}

	/** How far above the middle a place is, in pixels. */
	static int up(int place)
	{
		return PLACE_UP[Checks.inRange(place, 0, SPLAT_PLACES - 1, "place")];
	}

	/** Forgets everyone whose numbers are all gone. */
	void tidy(int now)
	{
		taken.values().removeIf(ends -> Arrays.stream(ends).allMatch(end -> end <= now));
	}

	/** How many people and monsters it remembers. */
	int count()
	{
		return taken.size();
	}

	void clear()
	{
		taken.clear();
	}
}
