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
import java.util.function.Supplier;

/** Shows one of the game's own models for a while. Every frame, its pose says where the model is and how it looks. */
final class PieceLight extends Light
{
	/** Puts a model in place for this moment. left is how long it still has. */
	interface Pose
	{
		void set(GamePiece piece, double age, double left);
	}

	/** Makes the model. The game may not have it ready at first. */
	private final Supplier<GamePiece> maker;
	private final Pose pose;
	/** The model, or null until the game has loaded it. */
	private GamePiece piece;

	PieceLight(double life, Supplier<GamePiece> maker, Pose pose)
	{
		super(life);
		this.maker = Checks.notNull(maker, "maker");
		this.pose = Checks.notNull(pose, "pose");
	}

	@Override
	void move(double dt)
	{
		if (piece == null)
		{
			piece = maker.get();
		}
		if (piece != null && !isOver())
		{
			pose.set(piece, age(), life() - age());
		}
	}

	@Override
	void end()
	{
		if (piece != null)
		{
			piece.hide();
		}
	}
}
