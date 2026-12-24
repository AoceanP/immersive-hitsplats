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
import com.immersivehitsplats.kit.core.Motion;
import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.function.IntFunction;

/** The game's own small HP and Prayer pictures. */
final class Pictures
{
	/** The heart and the star by the game's minimap. */
	static final int HEART_SPRITE = 1067;
	static final int PRAYER_SPRITE = 1068;

	private final IntFunction<BufferedImage> sprites;

	/** Sets up the pictures with the game's own way to get one. */
	Pictures(IntFunction<BufferedImage> sprites)
	{
		this.sprites = Checks.notNull(sprites, "sprites");
	}

	/** The picture for a gain, or null if the game hasn't loaded it yet. */
	BufferedImage gain(boolean prayer)
	{
		return sprites.apply(prayer ? PRAYER_SPRITE : HEART_SPRITE);
	}

	/** Draws a picture with its middle on this spot. A missing picture draws nothing. */
	static void draw(Graphics2D g, BufferedImage picture, double x, double y, double size,
		double strength)
	{
		if (picture == null || !(size > 0))
		{
			return;
		}
		int wide = (int) Math.round(picture.getWidth() * size);
		int tall = (int) Math.round(picture.getHeight() * size);
		if (wide <= 0 || tall <= 0)
		{
			return;
		}
		Composite solid = g.getComposite();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Motion.clamp(strength)));
		Object before = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(picture, (int) Math.round(x - wide / 2.0), (int) Math.round(y - tall / 2.0), wide, tall, null);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
			before == null ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : before);
		g.setComposite(solid);
	}
}
