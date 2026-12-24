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

import com.immersivehitsplats.kit.paint.Ramp;

/** The extra look of one HD particle. Every kind reads only the fields it uses. */
public final class HdLook
{
	/** How strong it's drawn, 0 to 1 (smoke, rings, glints). */
	public double alpha = 1;
	/** The colours it passes through as it ages, or null for its plain colour (sparks). */
	public Ramp ramp;
	/** How thick its line is, in pixels at a scale of 1, or 0 for the usual (sparks, rings). */
	public double line;
	/** Its radius when it starts, in local units (smoke, rings, flames). */
	public double startRadius;
	/** Its radius when it ends, in local units (smoke, rings). */
	public double endRadius;
	/** How much of its life it takes to fade in, and where in its life it starts to fade out (smoke). */
	public double fadeIn = 0.15;
	public double fadeOutFrom = 0.45;
	/** How hard it wobbles from side to side, in local units per second squared (smoke). */
	public double wobble;
	/** How fast it flickers, in radians per second (embers). */
	public double flicker;
}
