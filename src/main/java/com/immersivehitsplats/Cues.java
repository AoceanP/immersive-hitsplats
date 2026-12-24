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
import com.immersivehitsplats.kit.particles.Particles;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** A list of things to do a moment from now, such as the next bubble or drip. */
final class Cues
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(Cues.class);
	/** The most actions that can wait at once: enough for many hits at once. More than that are left out. */
	static final int MAX_WAITING = 1024;

	/** One action and when it's due. */
	private static final class Cue
	{
		/** When it's due, on the Cues clock, in seconds. */
		private final double due;
		/** What to do then. */
		private final Runnable action;

		/** Notes an action and its time. */
		private Cue(double due, Runnable action)
		{
			this.due = due;
			this.action = action;
		}
	}

	/** What's waiting, soonest first. */
	private final List<Cue> waiting = new ArrayList<>();
	/** Seconds of show time that have gone by. */
	private double clock;

	/** Does something a moment from now. */
	void after(double delay, Runnable action)
	{
		Checks.notNull(action, "action");
		Checks.finite(delay, "delay");
		if (waiting.size() >= MAX_WAITING)
		{
			return;
		}
		double due = clock + Math.max(0, delay);
		int at = waiting.size();
		while (at > 0 && waiting.get(at - 1).due > due)
		{
			at--;
		}
		waiting.add(at, new Cue(due, action));
	}

	/** Moves the clock on and does whatever is due. */
	void update(double dt)
	{
		clock += dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		while (!waiting.isEmpty() && waiting.get(0).due <= clock)
		{
			Runnable action = waiting.remove(0).action;
			try
			{
				action.run();
			}
			catch (RuntimeException e)
			{
				LOG.debug("Skipped one step of an effect after an error", e);
			}
		}
	}

	/** How many actions are waiting. */
	int count()
	{
		return waiting.size();
	}

	/** Forgets everything that's waiting. */
	void clear()
	{
		waiting.clear();
	}
}
