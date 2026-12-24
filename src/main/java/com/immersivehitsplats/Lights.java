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
import com.immersivehitsplats.kit.particles.Particles;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Every light that's showing now. One that fails is taken away, so it can't fail again on every frame. */
final class Lights
{
	private static final Logger LOG = LoggerFactory.getLogger(Lights.class);
	/** The most lights at once. */
	static final int MAX_LIGHTS = 300;

	/** The lights showing now, oldest first. */
	private final List<Light> live = new ArrayList<>();

	/** Adds a light, unless there are too many already. */
	void add(Light light)
	{
		Checks.notNull(light, "light");
		if (live.size() < MAX_LIGHTS)
		{
			live.add(light);
		}
	}

	/** Moves every light on, then takes away the ones that are done. */
	void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		each("move", light -> light.advance(step));
		List<Light> done = new ArrayList<>();
		for (Light light : live)
		{
			if (light.isOver())
			{
				done.add(light);
			}
		}
		remove(done);
	}

	/** Draws the parts that lie on the ground. */
	void drawGround(Graphics2D g, HdPainter painter)
	{
		each("draw", light -> light.drawGround(g, painter));
	}

	/** Draws the parts that stand or float. */
	void drawAir(Graphics2D g, HdPainter painter)
	{
		each("draw", light -> light.drawAir(g, painter));
	}

	/** Does one job with every light. Lights added meanwhile wait for the next frame. */
	private void each(String what, Consumer<Light> job)
	{
		List<Light> failed = new ArrayList<>();
		int count = live.size();
		for (int i = 0; i < count; i++)
		{
			Light light = live.get(i);
			try
			{
				job.accept(light);
			}
			catch (RuntimeException e)
			{
				LOG.debug("Could not {} a {}, so it was removed", what, light.getClass().getSimpleName(), e);
				failed.add(light);
			}
		}
		remove(failed);
	}

	/** Takes lights away and lets each one tidy up. */
	private void remove(List<Light> gone)
	{
		live.removeAll(gone);
		for (Light light : gone)
		{
			try
			{
				light.end();
			}
			catch (RuntimeException e)
			{
				LOG.debug("Could not tidy up a {}", light.getClass().getSimpleName(), e);
			}
		}
	}

	/** The lights showing now. */
	List<Light> getLive()
	{
		return Collections.unmodifiableList(live);
	}

	/** Takes every light away. */
	void clear()
	{
		remove(new ArrayList<>(live));
	}
}
