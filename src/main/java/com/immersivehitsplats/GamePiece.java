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
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.RuneLiteObjectController;
import net.runelite.api.coords.LocalPoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One of the game's own models, put in the world for a moment. Only you see it, and it can't be clicked. The game asks
 * for its model on every frame; that's when its animation, size and fade are worked out.
 */
final class GamePiece extends RuneLiteObjectController
{
	private static final Logger LOG = LoggerFactory.getLogger(GamePiece.class);
	/** The game's number for the normal size. */
	static final int NORMAL_SIZE = 128;
	/** How many steps a full turn has in the game. */
	static final int FULL_TURN = 2048;
	/** How long one step of an animation's clock is, in seconds. */
	static final double CLOCK_SECONDS = 0.02;
	/** A face that is more see-through than this is left out. */
	static final int UNSEEN_FROM = 245;
	/** How see-through a face can be: solid, the most that still shows, and not there at all. */
	static final double SEE_THROUGH = 255;
	static final int FAINTEST_FACE = 253;
	static final byte NOT_THERE = (byte) 254;
	/** Any part of a see-through number. */
	private static final int BYTE_MASK = 0xFF;

	private final Client client;
	/** Its model, which belongs to this piece alone. */
	private final Model base;
	/** Its animation, or null if it stands still. */
	private final Animation moves;
	/** The point it's placed and sized around, in the model's own directions. */
	private final int middleX;
	private final int middleY;
	private final int middleZ;
	/** How see-through each face was made, or null if they're all solid. */
	private final byte[] plain;
	/** Where each corner was made. */
	private final float[] cornersX;
	private final float[] cornersY;
	private final float[] cornersZ;

	/** The moment of the animation that shows. */
	private int frame;
	/** Its size, how much of it shows, and how much more solid than the game makes it. */
	private double size = 1;
	private double strength = 1;
	private double firm = 1;
	/** How big the game itself shows it. */
	private double made = 1;

	/** Sets up a piece. middle holds the point it's placed around: across, down and deep. */
	GamePiece(Client client, Model base, Animation moves, int... middle)
	{
		this.client = Checks.notNull(client, "client");
		this.base = Checks.notNull(base, "base");
		this.moves = moves;
		Checks.inRange(middle.length, 3, 3, "middle.length");
		middleX = middle[0];
		middleY = middle[1];
		middleZ = middle[2];
		byte[] faces = base.getFaceTransparencies();
		plain = faces == null ? null : faces.clone();
		cornersX = base.getVerticesX().clone();
		cornersY = base.getVerticesY().clone();
		cornersZ = base.getVerticesZ().clone();
	}

	/** Shows the moment this many seconds into the animation. It goes round again if it loops, or else it stops. */
	void play(double seconds, boolean loop)
	{
		int[] lengths = moves == null ? null : moves.getFrameLengths();
		if (lengths == null || lengths.length == 0)
		{
			frame = 0;
			return;
		}
		double total = 0;
		for (int length : lengths)
		{
			total += length * CLOCK_SECONDS;
		}
		double left = Math.max(0, loop && total > 0 ? seconds % total : seconds);
		int now = 0;
		while (now < lengths.length - 1 && left >= lengths[now] * CLOCK_SECONDS)
		{
			left -= lengths[now] * CLOCK_SECONDS;
			now++;
		}
		frame = now;
	}

	/** Holds one moment of the animation. */
	void hold(int moment)
	{
		frame = Checks.atLeast(moment, 0, "moment");
	}

	/** How big it is, and how much of it shows: 0 is nothing and 1 is all of it. */
	void look(double newSize, double newStrength)
	{
		size = Checks.finite(newSize, "newSize");
		strength = Checks.finite(newStrength, "newStrength");
	}

	/** Makes see-through parts more solid: 1 is as the game has them, 3 is three times as solid. */
	void firmer(double times)
	{
		firm = Checks.above(times, 0, "times");
	}

	/** Notes how big the game itself shows it, so that size 1 looks just like the game. */
	void madeAt(double normal)
	{
		made = Checks.above(normal, 0, "normal");
	}

	/** Puts its middle on a spot, this high above the ground, turned this far to the left. */
	void place(LocalPoint spot, int plane, double height, double turn)
	{
		setLocation(spot, plane);
		setZ(Perspective.getTileHeight(client, spot, plane) - (int) Math.round(height));
		setOrientation((int) Math.round(-turn * FULL_TURN / (2 * Math.PI)) & (FULL_TURN - 1));
		if (!client.isRuneLiteObjectRegistered(this))
		{
			client.registerRuneLiteObject(this);
		}
	}

	/** Takes it out of the world. */
	void hide()
	{
		if (client.isRuneLiteObjectRegistered(this))
		{
			client.removeRuneLiteObject(this);
		}
	}

	/** The model as it looks now, or null while there's nothing to see. */
	@Override
	public Model getModel()
	{
		if (!(size > 0) || !(strength > 0))
		{
			return null;
		}
		try
		{
			Model now = posed();
			fade(now);
			int scale = Math.max(1, (int) Math.round(size * made * NORMAL_SIZE));
			return now.translate(-middleX, -middleY, -middleZ).scale(scale, scale, scale);
		}
		catch (RuntimeException e)
		{
			LOG.debug("Left out a game model after an error", e);
			return null;
		}
	}

	/** The model in this moment's pose, in its own size. */
	private Model posed()
	{
		byte[] faces = base.getFaceTransparencies();
		if (faces != null && plain != null)
		{
			System.arraycopy(plain, 0, faces, 0, plain.length);
		}
		if (moves != null)
		{
			return client.applyTransformations(base, moves, frame, null, 0);
		}
		System.arraycopy(cornersX, 0, base.getVerticesX(), 0, cornersX.length);
		System.arraycopy(cornersY, 0, base.getVerticesY(), 0, cornersY.length);
		System.arraycopy(cornersZ, 0, base.getVerticesZ(), 0, cornersZ.length);
		return base;
	}

	/** Makes every face as see-through as it should be now. */
	private void fade(Model now)
	{
		byte[] faces = now.getFaceTransparencies();
		if (faces == null)
		{
			return;
		}
		int count = Math.min(faces.length, now.getFaceCount());
		for (int i = 0; i < count; i++)
		{
			int through = faces[i] & BYTE_MASK;
			if (through > UNSEEN_FROM)
			{
				faces[i] = NOT_THERE;
				continue;
			}
			double seen = Math.min(1, (1 - through / SEE_THROUGH) * firm) * Motion.clamp(strength);
			faces[i] = (byte) Math.min(FAINTEST_FACE, Math.round(SEE_THROUGH * (1 - seen)));
		}
	}
}
