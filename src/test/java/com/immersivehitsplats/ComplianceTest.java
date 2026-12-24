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

import java.awt.image.BufferedImage;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * Checks the source against the Plugin Hub's rules and Jagex's third-party client guidelines:
 * no reflection, network, processes or file access; no input automation or menu changes;
 * nothing that changes the game for others; the panel never reads the game off the client
 * thread; everything is cleaned up on shutdown; Java 11 only; and the hub listing is valid.
 */
public class ComplianceTest
{
	private static final Path SOURCES = Paths.get("src/main/java/com/immersivehitsplats");

	private static String read(Path p) throws IOException
	{
		return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
	}

	private static List<Path> sources() throws IOException
	{
		try (Stream<Path> s = Files.walk(SOURCES))
		{
			return s.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
		}
	}

	/** Code only: comments are removed so explanations can mention banned words. */
	private static String code(String source)
	{
		return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
	}

	private static void assertNone(String what, String... patterns) throws IOException
	{
		List<String> found = new ArrayList<>();
		for (Path p : sources())
		{
			String c = code(read(p));
			for (String pattern : patterns)
			{
				if (Pattern.compile(pattern).matcher(c).find())
				{
					found.add(p.getFileName() + ": " + pattern);
				}
			}
		}
		assertTrue(what + ": " + found, found.isEmpty());
	}

	@Test
	public void noReflectionNetworkProcessesOrFiles() throws IOException
	{
		assertNone("Banned by the Plugin Hub",
			"java\\.lang\\.reflect", "getDeclared(Field|Method|Constructor)", "setAccessible", "Class\\.forName",
			"java\\.net\\.", "HttpURLConnection", "OkHttpClient", "Runtime\\.getRuntime", "ProcessBuilder",
			"System\\.exit", "java\\.io\\.File\\b", "Files\\.(write|newOutputStream|delete)", "new Thread\\(",
			"Unsafe", "JNI", "loadLibrary");
	}

	@Test
	public void noInputAutomationOrMenuChanges() throws IOException
	{
		// Jagex's guidelines: nothing that clicks, types or changes menus for you.
		assertNone("Not a visual change",
			"java\\.awt\\.Robot", "dispatchEvent", "KeyEvent", "MenuEntry", "createMenuEntry", "menuAction", "MenuOptionClicked",
			"setMenuEntries", "invokeMenuAction", "setCameraYaw", "setCameraPitch", "client\\.set(Var|Skill|Selected)",
			"getWidget\\(.*\\)\\.set", "setHidden");
	}

	@Test
	public void neverChangesOtherPlayersOrNpcs() throws IOException
	{
		// Only our own RuneLiteObjects are created or changed; other actors are only read.
		assertNone("Visual changes are limited to our own props",
			"getPlayers\\(\\)", "getNpcs\\(\\)", "\\.setAnimation\\(", "\\.setPoseAnimation", "\\.setSpotAnim",
			"\\.setOverheadText", "setModelOverride");
	}

	/**
	 * WHAT: The plugin never makes, changes or hides a hitsplat.
	 * FUNCTION: assertNone() looks for the client calls that create or apply hitsplats.
	 * WHY: The game's hitsplats stay exactly as they are; this plugin only adds effects beside them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IOException if a source can't be read; AssertionError if one is found.
	 */
	@Test
	public void neverReplacesTheGamesHitsplats() throws IOException
	{
		assertNone("The game's hitsplats are left alone", "createHitsplat", "applyHitsplat", "\\.setHitsplat\\(",
			"setHitsplatType", "new HitsplatApplied\\(\\)");
	}

	@Test
	public void loggingIsDebugOnly() throws IOException
	{
		assertNone("Hub plugins log at debug level only", "log\\.(info|warn|error)\\(", "System\\.out", "System\\.err",
			"printStackTrace");
	}

	@Test
	public void java11Only() throws IOException
	{
		// The hub builds with Java 11.
		assertNone("Needs a newer Java than 11", "\\brecord\\s+\\w+\\s*\\(", "\"\"\"", "case [^:\\n]*->", "instanceof \\w+ \\w+\\s*[)&|]",
			"\\.toList\\(\\)", "sealed ", "permits ");
	}

	@Test
	public void thePanelNeverReadsTheGame() throws IOException
	{
		String panel = code(read(SOURCES.resolve("SplatPanel.java"))).replaceAll("(?m)^import .*$", "");
		assertTrue("The panel must not touch the client",
			!Pattern.compile("\\bclient\\.\\w+\\(").matcher(panel).find() && !panel.contains("Client "));
		String plugin = code(read(SOURCES.resolve("ImmersiveHitsplatsPlugin.java")));
		for (String preview : new String[]{"previewHp", "previewPrayer", "previewSplat", "previewPulse", "resetSession"})
		{
			int at = plugin.indexOf("void " + preview + "(");
			assertTrue(preview + " exists", at >= 0);
			int body = plugin.indexOf('{', at);
			String start = plugin.substring(body + 1, Math.min(plugin.length(), body + 40)).trim();
			assertTrue(preview + " must hop to the client thread", start.startsWith("onClientThread("));
		}
		assertTrue("onClientThread hops to the client thread", plugin.contains("clientThread.invokeLater(() -> safely(what, job))"));
	}

	@Test
	public void everythingIsCleanedUpOnShutdown() throws IOException
	{
		String plugin = code(read(SOURCES.resolve("ImmersiveHitsplatsPlugin.java")));
		int start = plugin.indexOf("protected void shutDown()");
		String body = plugin.substring(start, plugin.indexOf("private void resetState()", start));
		assertTrue("Overlay removed", body.contains("overlayManager.remove(overlay)"));
		assertTrue("Edge pulse overlay removed", body.contains("overlayManager.remove(pulseOverlay)"));
		assertTrue("Edge pulse cleared", body.contains("pulseOverlay.clear()"));
		assertTrue("Sidebar button removed", body.contains("clientToolbar.removeNavigation(navButton)"));
		assertTrue("Effects cleared", body.contains("overlay.clear()"));
		assertTrue("Hitsplat places forgotten", body.contains("slots.clear()"));
		String overlay = code(read(SOURCES.resolve("SplatOverlay.java")));
		int clear = overlay.indexOf("void clear()");
		assertTrue("HD shows cleared", overlay.indexOf("shows.values().forEach(HdShow::clear)", clear) > 0);
	}

	@Test
	public void pluginListingIsValid() throws IOException
	{
		Properties p = new Properties();
		try (InputStreamReader in = new InputStreamReader(new FileInputStream("runelite-plugin.properties"), StandardCharsets.UTF_8))
		{
			p.load(in);
		}
		assertEquals("Immersive Hitsplats", p.getProperty("displayName"));
		assertEquals("AoceanP", p.getProperty("author"));
		assertEquals("com.immersivehitsplats.ImmersiveHitsplatsPlugin", p.getProperty("plugins"));
		assertNotNull(p.getProperty("description"));
		assertTrue(Files.exists(SOURCES.resolve("ImmersiveHitsplatsPlugin.java")));
		String plugin = read(SOURCES.resolve("ImmersiveHitsplatsPlugin.java"));
		assertTrue("Descriptor name matches the listing", plugin.contains("name = \"Immersive Hitsplats\""));
		BufferedImage icon = ImageIO.read(Paths.get("icon.png").toFile());
		assertNotNull("icon.png", icon);
		assertTrue("Hub icons are at most 48x72", icon.getWidth() <= 48 && icon.getHeight() <= 72);
		assertNotNull("Sidebar icon", getClass().getResource("/com/immersivehitsplats/panel_icon.png"));
		assertEquals("Bump PLUGIN_VERSION with the release", p.getProperty("version"), ImmersiveHitsplatsPlugin.PLUGIN_VERSION);
	}
}
