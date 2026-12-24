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
import net.runelite.api.coords.LocalPoint;

/** Where models are put: which world and floor, and which way you're looking. */
final class Stage
{
	private final GamePieces pieces;
	private final int view;
	private int plane;
	private double facing;

	/** view is the id of the world: the main one, or a boat. */
	Stage(GamePieces pieces, int view)
	{
		this.pieces = Checks.notNull(pieces, "pieces");
		this.view = view;
	}

	void setPlane(int newPlane)
	{
		plane = newPlane;
	}

	/** Sets the turn that makes a model face you. */
	void setFacing(double angle)
	{
		facing = Checks.finite(angle, "angle");
	}

	double getFacing()
	{
		return facing;
	}

	GamePieces getPieces()
	{
		return pieces;
	}

	/** Puts a model on a spot. */
	void put(GamePiece piece, Vec at, double turn)
	{
		piece.place(new LocalPoint((int) Math.round(at.x), (int) Math.round(at.y), view), plane, at.z, turn);
	}
}
