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

/** The game's own effects that the HD look plays, with the numbers it needs to place them. */
enum GameEffect
{
	/** The bubbling swamp pool from the Lumbridge Swamp caves. */
	SWAMP_POOL(2259, 480, 1, 0.44, 0, -8, 0, 8),
	/** Venom landing on the floor, from the Araxxor fight. */
	VENOM_SPLASH(54311, 11490, 1, 0.6, -1, 4, -2, 173),
	/** Fire bursting up. */
	FLAMES(9336, 2649, 1, 1.14, 1.5, -1.5, -1, 215),
	/** A spray of blood. */
	BLOOD_SPRAY(3080, 653, 1, 0.38, 0, 1.5, -103, 42, 61, 929),
	/** Blood on the floor: a smear and some specks. They don't move. */
	BLOOD_SMEAR(61581, -1, 1, 0.8, -21.5, -17.5, 2, 2),
	BLOOD_SPECKS(61582, -1, 1, 0.8, 14.5, -10.5, 2, 2),
	/** Four round puffs that open like a flower. */
	ROUND_PUFFS(20728, 5392, 1, 0.74, 0, -90, 49, 199),
	/** A burst with sharp points. */
	RED_BURST(3088, 664, 0.46875, 0.7, 1.5, 0.5, -77, 75, 6080, 924, 960, 912),
	/** The stars of a healing spell. */
	HEALING_STARS(3074, 652, 1, 1.68, 0, -13, -38, 148);

	final int model;
	/** The animation, or -1 for a model that stands still. */
	final int animation;
	/** How much the game resizes the model. */
	final double resize;
	/** How long the animation takes. */
	final double seconds;
	/** The middle of the space it takes up: east and north. */
	final double middleX;
	final double middleY;
	/** Its lowest and highest points. */
	final int low;
	final int high;
	/** The colours the game swaps on it: from, to, from, to. */
	private final int[] swaps;

	GameEffect(int model, int animation, double resize, double seconds, double middleX, double middleY, int low,
		int high, int... swaps)
	{
		this.model = model;
		this.animation = animation;
		this.resize = resize;
		this.seconds = seconds;
		this.middleX = middleX;
		this.middleY = middleY;
		this.low = low;
		this.high = high;
		this.swaps = swaps;
	}

	/** Halfway between its lowest and highest points. */
	double middleZ()
	{
		return (low + high) / 2.0;
	}

	/** The colours the game swaps on it: from, to, from, to. */
	int[] getSwaps()
	{
		return swaps.clone();
	}
}
