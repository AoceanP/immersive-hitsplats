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

import static org.junit.Assert.assertEquals;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.rules.ExternalResource;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Fails a test if the plugin caught an error on the way.
 * FUNCTION: A JUnit rule. It listens to the debug log and, after the test, lists every line that came with an error.
 * WHY: In the game a broken effect is skipped and only logged, so a test wouldn't notice it either.
 * PRE: Used as a public field with @Rule.
 * POST: The log is back as it was.
 * RETURN: Not applicable.
 * THROWS: AssertionError if anything was caught.
 */
public final class QuietErrors extends ExternalResource
{
	private final Logger log = (Logger) LoggerFactory.getLogger("com.immersivehitsplats");
	private final ListAppender<ILoggingEvent> lines = new ListAppender<>();
	private Level before;

	@Override
	protected void before()
	{
		before = log.getLevel();
		log.setLevel(Level.DEBUG);
		lines.start();
		log.addAppender(lines);
	}

	@Override
	protected void after()
	{
		log.detachAppender(lines);
		log.setLevel(before);
		List<String> caught = lines.list.stream().filter(line -> line.getThrowableProxy() != null)
			.map(line -> line.getFormattedMessage() + ": " + line.getThrowableProxy().getMessage()).distinct()
			.collect(Collectors.toList());
		assertEquals("errors caught on the way: " + caught, 0, caught.size());
	}
}
