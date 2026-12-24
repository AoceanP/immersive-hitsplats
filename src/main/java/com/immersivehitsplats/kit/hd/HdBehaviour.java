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
package com.immersivehitsplats.kit.hd;

import com.immersivehitsplats.kit.particles.Particle;

/** The small extra movements of embers, smoke and flames. Everything else simply flies. */
final class HdBehaviour
{
	/** How fast an ember weaves, east and north, in radians a second, and how hard. */
	static final double EMBER_DRIFT_X = 2.3;
	static final double EMBER_DRIFT_Y = 1.9;
	static final double EMBER_DRIFT_FORCE = 40;
	/** How fast smoke sways, in radians a second. Its look says how hard. */
	static final double PUFF_WOBBLE_RATE = 1.4;
	/** How fast a flame flickers from side to side, in radians a second, and how hard. */
	static final double FLAME_FLICKER_RATE = 13;
	static final double FLAME_FLICKER_FORCE = 110;

	private HdBehaviour()
	{
	}

	/**
	 * WHAT: Nudges one particle for this step.
	 * FUNCTION: Embers weave, smoke sways and flames flicker, each by adding to its speed.
	 * WHY: Fire and smoke that move in straight lines look like flying dots.
	 * PRE: p is alive. step is in seconds, above 0.
	 * POST: Its speed may have changed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void run(Particle<HdKind> p, double step)
	{
		switch (p.kind)
		{
			case EMBER:
				p.vx += Math.sin(p.age * EMBER_DRIFT_X + p.phase) * EMBER_DRIFT_FORCE * step;
				p.vy += Math.cos(p.age * EMBER_DRIFT_Y + p.phase) * EMBER_DRIFT_FORCE * step;
				break;
			case SMOKE:
				p.vx += Math.sin(p.age * PUFF_WOBBLE_RATE + p.phase) * HdEffects.look(p).wobble * step;
				break;
			case FLAME:
				p.vx += Math.sin(p.age * FLAME_FLICKER_RATE + p.phase) * FLAME_FLICKER_FORCE * step;
				break;
			default:
				break;
		}
	}
}
