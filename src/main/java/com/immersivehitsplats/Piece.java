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

import com.immersivehitsplats.kit.hd.HdEffects;
import com.immersivehitsplats.kit.hd.HdKind;
import com.immersivehitsplats.kit.hd.HdLook;
import com.immersivehitsplats.kit.particles.Particle;
import java.util.function.Consumer;

/** One thrown piece while it's being set up. Every call does nothing if there was no room for the piece. */
final class Piece
{
	/** The piece, or null if there was no room for it. */
	private final Particle<HdKind> particle;

	/** Starts setting up a piece. */
	Piece(Particle<HdKind> particle)
	{
		this.particle = particle;
	}

	/** How fast it's pulled down, and how much the air slows it. */
	Piece air(double gravity, double drag)
	{
		if (particle != null)
		{
			particle.gravity = gravity;
			particle.airDrag = drag;
		}
		return this;
	}

	/** How many spots its trail remembers. */
	Piece trail(int spots)
	{
		HdEffects.remember(particle, spots);
		return this;
	}

	/** How fast it turns. */
	Piece turning(double spin)
	{
		if (particle != null)
		{
			particle.spin = spin;
		}
		return this;
	}

	/** Changes its look. */
	Piece look(Consumer<HdLook> change)
	{
		if (particle != null)
		{
			change.accept(HdEffects.look(particle));
		}
		return this;
	}
}
