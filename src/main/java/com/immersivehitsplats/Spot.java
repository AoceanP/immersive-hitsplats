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
import com.immersivehitsplats.kit.paint.HdPainter;
import java.awt.geom.Point2D;

/** Someone with a number on them: where they stand, how tall they are, and how big things look there on your screen. */
final class Spot
{
	/** The height used when the game gives none. */
	static final double PLAIN_TALL = 200;
	/**
	 * How far each way look() measures, in local units: a tile. The game rounds spots on your screen to whole pixels,
	 * so a short distance would make the effects shake.
	 */
	static final double LOOK_REACH = 128;
	/** Screen pixels to one local unit: before the first look, at the least, and in the approved demo. */
	static final double PLAIN_PIXELS = 0.35;
	static final double LEAST_PIXELS = 0.05;
	static final double DEMO_PIXELS = 0.756;
	/** The least and most that pieces next to the number are resized. */
	static final double LEAST_NEAR = 0.6;
	static final double MOST_NEAR = 2;

	private double x;
	private double y;
	private double tall = PLAIN_TALL;
	/** The way across your screen, as a direction on the ground. */
	private double sideX = 1;
	private double sideY;
	/** Screen pixels to one local unit. It's the same across and up, as pixels() moves flat to your screen. */
	private double across = PLAIN_PIXELS;
	/** How far back and how far up a step up your screen goes. Seen from the side, it's all up. */
	private double upBack;
	private double upHigh = 1;

	void moveTo(double newX, double newY)
	{
		x = Checks.finite(newX, "newX");
		y = Checks.finite(newY, "newY");
	}

	/** Sets how tall they are. */
	void measure(int height)
	{
		tall = height > 0 ? height : PLAIN_TALL;
	}

	/**
	 * Measures how big things look here. Off your screen, the last measure stays. tilt is how far the camera looks
	 * down, in radians: see CameraTurn.
	 */
	void look(HdPainter painter, double tilt)
	{
		Checks.finite(tilt, "tilt");
		sideX = painter.getSideX();
		sideY = painter.getSideY();
		upBack = Math.sin(tilt);
		upHigh = Math.cos(tilt);
		across = measure(painter.project(x - sideX * LOOK_REACH, y - sideY * LOOK_REACH, middle()),
			painter.project(x + sideX * LOOK_REACH, y + sideY * LOOK_REACH, middle()), across);
	}

	/** Screen pixels to one local unit between two spots, or the last measure if you can't see one of them. */
	private static double measure(Point2D from, Point2D to, double last)
	{
		return from == null || to == null ? last : Math.max(LEAST_PIXELS, from.distance(to) / (2 * LOOK_REACH));
	}

	double getX()
	{
		return x;
	}

	double getY()
	{
		return y;
	}

	double getTall()
	{
		return tall;
	}

	/** The height the game hangs its numbers at: halfway up the body. */
	double middle()
	{
		return tall / 2;
	}

	/** A spot beside them, as you see it: to the right, further back, and this high. */
	Vec beside(double right, double back, double height)
	{
		return new Vec(x + sideX * right - sideY * back, y + sideY * right + sideX * back, height);
	}

	/**
	 * The spot that shows this many pixels right of and above the middle of the body. It leans back with the camera:
	 * straight up in the world would drift sideways for anyone who isn't in the middle of your screen.
	 */
	Vec pixels(double right, double above)
	{
		double high = above / across;
		return beside(right / across, high * upBack, middle() + high * upHigh);
	}

	/** A speed across and up your screen. */
	Vec speed(double right, double above)
	{
		return new Vec(sideX * right, sideY * right, above);
	}

	/**
	 * How much to resize pieces next to a number. The number is always the same size on your screen, but the world
	 * shrinks as you zoom out. This goes half of the way, so pieces fit both the number and the body.
	 */
	double near()
	{
		return Math.max(LEAST_NEAR, Math.min(MOST_NEAR, Math.sqrt(DEMO_PIXELS / across)));
	}
}
