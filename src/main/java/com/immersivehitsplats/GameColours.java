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

import com.immersivehitsplats.kit.paint.Colours;
import net.runelite.api.JagexColor;

/** Puts one of our colours on a game model, and keeps the model's own light and dark parts. */
final class GameColours
{
	/** Where the hue, saturation and lightness sit in one of the game's colour numbers. */
	static final int HUE_SHIFT = 10;
	static final int HUE_MASK = 63;
	static final int SATURATION_SHIFT = 7;
	static final int SATURATION_MASK = 7;
	static final int LIGHTNESS_MASK = 127;
	/** The middle of a step. */
	static final double HALF_STEP = 0.5;
	/** A colour wheel has six parts. */
	static final double HUE_PARTS = 6;
	/** How the game brightens its colours at the normal setting. */
	static final double BRIGHTNESS_POWER = 0.8;
	/** How much red, green and blue count towards how bright a colour looks. */
	static final double RED_LIGHT = 0.3;
	static final double GREEN_LIGHT = 0.59;
	static final double BLUE_LIGHT = 0.11;
	/** The brightest part of a model counts as at least this bright. */
	static final double LEAST_TOP = 0.05;
	/** A model whose colours differ less than this is one flat colour, and simply gets ours. */
	static final double FLAT_RANGE = 0.12;
	/** How bright a part must be, next to the brightest, to go from dark to pale. */
	static final double PALE_FROM = 0.7;
	static final double PALE_SHARE = 1.3;
	static final double DARK_BASE = 0.55;
	static final double DARK_SHARE = 0.64;

	/** Not for making objects. */
	private GameColours()
	{
	}

	/** Changes a model's face colours to shades of ours. */
	static void tone(short[] faces, int rgb)
	{
		double top = LEAST_TOP;
		double low = 1;
		for (short face : faces)
		{
			double light = brightness(face);
			top = Math.max(top, light);
			low = Math.min(low, light);
		}
		boolean flat = top - low < FLAT_RANGE;
		for (int i = 0; i < faces.length; i++)
		{
			double k = flat ? PALE_FROM : brightness(faces[i]) / top;
			int colour = k > PALE_FROM ? Colours.blend(rgb, Colours.WHITE_RGB, (k - PALE_FROM) * PALE_SHARE)
				: Colours.shade(rgb, DARK_BASE + DARK_SHARE * k);
			faces[i] = JagexColor.rgbToHSL(colour, BRIGHTNESS_POWER);
		}
	}

	/** How bright one of the game's colour numbers looks: 0 is black and 1 is white. */
	static double brightness(int number)
	{
		double hue = ((number >> HUE_SHIFT & HUE_MASK) + HALF_STEP) / (HUE_MASK + 1);
		double saturation = ((number >> SATURATION_SHIFT & SATURATION_MASK) + HALF_STEP) / (SATURATION_MASK + 1);
		double lightness = (number & LIGHTNESS_MASK) / (LIGHTNESS_MASK + 1.0);
		double strength = (1 - Math.abs(2 * lightness - 1)) * saturation;
		double base = lightness - strength / 2;
		return RED_LIGHT * shown(base + strength * share(hue))
			+ GREEN_LIGHT * shown(base + strength * share(hue - 1.0 / 3))
			+ BLUE_LIGHT * shown(base + strength * share(hue + 1.0 / 3));
	}

	/** How much of a colour is in a hue this far away from it. */
	private static double share(double away)
	{
		double part = Math.abs(away - Math.rint(away)) * HUE_PARTS;
		return Math.max(0, Math.min(1, 2 - part));
	}

	/** How bright the game shows one part of a colour. */
	private static double shown(double strength)
	{
		return Math.pow(Math.max(0, strength), BRIGHTNESS_POWER);
	}
}
