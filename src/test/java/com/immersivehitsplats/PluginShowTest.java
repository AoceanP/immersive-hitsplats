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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.HitsplatID;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

/**
 * WHAT: Tests that game events reach the right look.
 * FUNCTION: A real plugin gets a FakeGame, a monster to fight and the events the game would send. The tests look at
 * what the overlay is showing.
 * WHY: The HD look and the original one must never play together, and the original one must still work.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class PluginShowTest
{
	private static final int YOUR_SPOT = FakeGame.CAMERA_SPOT;
	private static final int TILE_SIZE = 128;
	private static final double FRAME_STEP = 0.05;
	private static final int BOAT_VIEW = 3;
	private static final int PULSE_COLOUR = 0xD0201E;
	/** Long enough for a pulse to be seen, in milliseconds. */
	private static final long PULSE_WAIT = 100;

	@Rule
	public final QuietErrors errors = new QuietErrors();

	private final FakeGame game = new FakeGame();
	private final ImmersiveHitsplatsPlugin plugin = new ImmersiveHitsplatsPlugin();
	private final List<Integer> pictures = new ArrayList<>();
	private boolean hd = true;
	private boolean words = true;
	private boolean rings;
	private int height;
	private boolean ignoreThralls = true;
	private SplatOverlay overlay;
	private EdgePulseOverlay pulse;
	private NPC monster;

	/** Logs you in with 50 of 99 HP and Prayer, next to a monster. */
	@Before
	public void logIn() throws ReflectiveOperationException
	{
		Client client = game.getClient();
		game.knowEverything();
		game.standAt(YOUR_SPOT, YOUR_SPOT);
		monster = game.addMonster(YOUR_SPOT + TILE_SIZE, YOUR_SPOT);
		game.setSkill(Skill.HITPOINTS, 99, 50);
		game.setSkill(Skill.PRAYER, 99, 50);
		ImmersiveHitsplatsConfig config = new ImmersiveHitsplatsConfig()
		{
			@Override
			public boolean hdLook()
			{
				return hd;
			}

			@Override
			public boolean gainWords()
			{
				return words;
			}

			@Override
			public boolean groundRings()
			{
				return rings;
			}

			@Override
			public int gainHeight()
			{
				return height;
			}

			@Override
			public boolean ignoreThralls()
			{
				return ignoreThralls;
			}
		};
		overlay = new SplatOverlay(client, null);
		set(overlay, "pictures", new Pictures(sprite ->
		{
			pictures.add(sprite);
			return new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
		}));
		Constructor<?> maker = OverlayManager.class.getDeclaredConstructors()[0];
		maker.setAccessible(true);
		set(plugin, "overlayManager", maker.newInstance(new Object[maker.getParameterCount()]));
		set(plugin, "client", client);
		set(plugin, "config", config);
		set(plugin, "overlay", overlay);
		pulse = new EdgePulseOverlay(client, config);
		set(plugin, "pulseOverlay", pulse);
		set(plugin, "pvpGuard", new PvpGuard(client));
		set(plugin, "clientThread", new ClientThread()
		{
			@Override
			public void invokeLater(Runnable job)
			{
				job.run();
			}
		});
		sendState(GameState.LOGGED_IN);
		waitTicks(ImmersiveHitsplatsPlugin.SETTLE_TICKS);
	}

	/** Puts something in a field that RuneLite would fill in. */
	private static void set(Object owner, String name, Object value) throws ReflectiveOperationException
	{
		Field field = owner.getClass().getDeclaredField(name);
		field.setAccessible(true);
		field.set(owner, value);
	}

	/** Tells the plugin that you logged in, hopped or the like. */
	private void sendState(GameState state)
	{
		GameStateChanged event = new GameStateChanged();
		event.setGameState(state);
		plugin.onGameStateChanged(event);
	}

	/** Lets some ticks go by. */
	private void waitTicks(int ticks)
	{
		for (int i = 0; i < ticks; i++)
		{
			game.waitTicks(1);
			plugin.onGameTick(new GameTick());
		}
	}

	/** Puts a number on someone. */
	private void sendHit(Actor who, int type, int amount, boolean mine)
	{
		HitsplatApplied event = new HitsplatApplied();
		event.setActor(who);
		event.setHitsplat(game.hitsplat(type, amount, mine));
		plugin.onHitsplatApplied(event);
	}

	/** Tells the plugin that you changed a setting. */
	private void sendSetting(String key)
	{
		ConfigChanged event = new ConfigChanged();
		event.setGroup(ImmersiveHitsplatsConfig.CONFIG_GROUP);
		event.setKey(key);
		plugin.onConfigChanged(event);
	}

	/** The HD look where you are. */
	private HdShow show()
	{
		return overlay.showIn(game.getClient().getTopLevelWorldView());
	}

	/** What the HD look says now. */
	private String said()
	{
		return show().getPops().getPops().stream().map(HdPops.Pop::getText).collect(Collectors.joining(", "));
	}

	private boolean isOriginalQuiet()
	{
		return overlay.getParticles().getLive().isEmpty();
	}

	/** With the HD look on, hits and gains play there and nowhere else. */
	@Test
	public void theHdLookPlaysAlone()
	{
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 52, true);
		assertFalse(show().isQuiet());
		assertEquals("MAX", said());
		game.setSkill(Skill.HITPOINTS, 99, 70);
		game.setSkill(Skill.PRAYER, 99, 57);
		waitTicks(1);
		assertEquals("MAX, +20 HP, +7 Prayer", said());
		assertEquals("[" + Pictures.HEART_SPRITE + ", " + Pictures.PRAYER_SPRITE + "]", pictures.toString());
		assertTrue("no original particles", isOriginalQuiet());
	}

	/** A thrall's max hit plays nothing and isn't counted, and doesn't hide yours on the same tick. */
	@Test
	public void thrallMaxHitsAreIgnored() throws ReflectiveOperationException
	{
		game.setThrall(true);
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 3, true);
		assertTrue(show().isQuiet());
		assertEquals(0, maxHits());
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 4, true);
		assertEquals("yours still plays", "MAX", said());
		assertEquals(1, maxHits());
		sendHit(game.addPlayer(YOUR_SPOT, YOUR_SPOT + TILE_SIZE), HitsplatID.DAMAGE_MAX_ME, 3, true);
		assertEquals("a thrall can't hit players", 2, maxHits());
	}

	/** A thrall's max hit still takes its place, so yours sits round your own number. */
	@Test
	public void thrallMaxHitsKeepTheirPlace()
	{
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 52, true);
		play(FRAME_STEP);
		int first = game.shownHeights().get(0);
		sendState(GameState.LOADING);
		waitTicks(FakeGame.CYCLES_PER_TICK);
		game.setThrall(true);
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 3, true);
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 52, true);
		play(FRAME_STEP);
		assertTrue("yours is higher", game.shownHeights().get(0) > first);
	}

	/** Small max hits are yours with no thrall out, and thralls' play again with the setting off. */
	@Test
	public void smallMaxHitsPlayOtherwise() throws ReflectiveOperationException
	{
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 3, true);
		assertEquals("MAX", said());
		waitTicks(1);
		game.setThrall(true);
		ignoreThralls = false;
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 3, true);
		assertEquals("MAX, MAX", said());
		assertEquals(2, maxHits());
	}

	/** How many max hits the session has. */
	private int maxHits() throws ReflectiveOperationException
	{
		Field field = ImmersiveHitsplatsPlugin.class.getDeclaredField("maxHits");
		field.setAccessible(true);
		return field.getInt(plugin);
	}

	/** With it off, only the original look plays. */
	@Test
	public void theOriginalLookPlaysAlone()
	{
		hd = false;
		sendHit(monster, HitsplatID.VENOM, 6, true);
		assertFalse("the original particles", isOriginalQuiet());
		overlay.getParticles().clear();
		game.setSkill(Skill.HITPOINTS, 99, 70);
		waitTicks(1);
		assertFalse("and for a heal", isOriginalQuiet());
		assertTrue("nothing of the HD look", show().isQuiet());
	}

	/** Gain words off leaves just the number. */
	@Test
	public void gainWordsCanBeTurnedOff()
	{
		words = false;
		game.setSkill(Skill.PRAYER, 99, 57);
		waitTicks(1);
		assertEquals("+7", said());
	}

	/** Text height moves the gain words up by that many pixels, in both looks and for both stats. */
	@Test
	public void textHeightMovesTheGainWords() throws ReflectiveOperationException
	{
		for (boolean look : new boolean[]
		{
			true, false
		})
		{
			hd = look;
			for (Runnable gain : new Runnable[]
			{
				plugin::previewHp, plugin::previewPrayer
			})
			{
				int before = topOf(0, gain);
				assertEquals("up by 15", before - 15, topOf(15, gain));
				assertEquals("up by 40", before - 40, topOf(40, gain));
				assertEquals("no higher than the slider goes", topOf(ImmersiveHitsplatsConfig.MAX_GAIN_HEIGHT, gain),
					topOf(5000, gain));
				assertEquals("never lower than now", before, topOf(-20, gain));
			}
		}
	}

	/** The MAX pop doesn't follow Text height, in either look. */
	@Test
	public void textHeightLeavesMaxAlone() throws ReflectiveOperationException
	{
		Runnable hit = () -> sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 52, true);
		for (boolean look : new boolean[]
		{
			true, false
		})
		{
			hd = look;
			assertEquals(topOf(0, hit), topOf(40, hit));
		}
	}

	/** Plays something at a Text height, and gives the highest row of pixels its words use halfway through. */
	private int topOf(int setting, Runnable play) throws ReflectiveOperationException
	{
		overlay.clear();
		waitTicks(1);
		height = setting;
		play.run();
		BufferedImage picture = screen();
		Graphics2D g = picture.createGraphics();
		if (hd)
		{
			for (int i = 0; i < SplatOverlay.POP_SECONDS / 2 / FRAME_STEP; i++)
			{
				play(FRAME_STEP);
			}
			show().getPops().draw(g, show().getHd().getPainter(), new Font(Font.DIALOG, Font.BOLD, 16));
		}
		else
		{
			Field field = SplatOverlay.class.getDeclaredField("pops");
			field.setAccessible(true);
			Method draw = SplatOverlay.class.getDeclaredMethod("drawPop", Graphics2D.class, SplatOverlay.Pop.class,
				double.class);
			draw.setAccessible(true);
			draw.invoke(overlay, g, ((List<?>) field.get(overlay)).get(0), 0.5);
		}
		for (int y = 0; y < picture.getHeight(); y++)
		{
			for (int x = 0; x < picture.getWidth(); x++)
			{
				if (picture.getRGB(x, y) != 0)
				{
					return y;
				}
			}
		}
		throw new AssertionError("no words were drawn");
	}

	/** One point coming back on its own, and a level up, aren't gains. */
	@Test
	public void smallChangesAreNotGains()
	{
		game.setSkill(Skill.HITPOINTS, 99, 51);
		waitTicks(1);
		game.setSkill(Skill.PRAYER, 98, 60);
		waitTicks(1);
		assertTrue(show().isQuiet());
	}

	/** A second number in the same tick sits higher, and one that shows nothing still takes a place. */
	@Test
	public void theSecondNumberHasItsOwnPlace()
	{
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 52, true);
		play(FRAME_STEP);
		int first = game.shownHeights().get(0);
		sendState(GameState.LOADING);
		waitTicks(FakeGame.CYCLES_PER_TICK);
		sendHit(monster, HitsplatID.DAMAGE_ME, 3, true);
		assertTrue("a plain hit shows nothing", show().isQuiet());
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 52, true);
		play(FRAME_STEP);
		assertTrue("the second is higher", game.shownHeights().get(0) > first);
	}

	/** Four max hits in a tick play one burst, not four on top of each other. */
	@Test
	public void aSpecialPlaysOneBurst()
	{
		for (int i = 0; i < SplatSlots.SPLAT_PLACES; i++)
		{
			sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 30, true);
		}
		assertEquals("MAX", said());
	}

	/** The game has no room for a fifth number, so nothing plays round one. A max hit still says so. */
	@Test
	public void theFifthNumberIsLeftAlone()
	{
		for (int i = 0; i < SplatSlots.SPLAT_PLACES; i++)
		{
			sendHit(monster, HitsplatID.DAMAGE_ME, 3, true);
		}
		sendHit(monster, HitsplatID.VENOM, 6, true);
		assertTrue("no venom", show().isQuiet());
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 52, true);
		assertEquals("MAX", said());
		play(FRAME_STEP);
		assertEquals("no burst", 0, game.shownCount());
	}

	/** A boat that's gone takes its show and models along, and so does a change of floor. */
	@Test
	public void theOverlayStopsShowsThatAreOver()
	{
		game.addBoat(BOAT_VIEW, 1);
		game.move(monster, YOUR_SPOT, YOUR_SPOT, BOAT_VIEW);
		startHit();
		drawFrame();
		assertTrue("on the boat", game.shownCount() > 0);
		game.removeBoat(BOAT_VIEW);
		drawFrame();
		assertEquals("the boat is gone", 0, game.shownCount());
		game.move(monster, YOUR_SPOT, YOUR_SPOT, WorldView.TOPLEVEL);
		startHit();
		drawFrame();
		assertTrue("ashore", game.shownCount() > 0);
		game.climbTo(1);
		drawFrame();
		assertEquals("another floor", 0, game.shownCount());
	}

	/** The edge pulse colours the edge of the view and not the middle, in both looks. */
	@Test
	public void theEdgePulseDrawsInBothLooks() throws InterruptedException
	{
		Client client = game.getClient();
		for (boolean look : new boolean[]
		{
			true, false
		})
		{
			hd = look;
			pulse.clear();
			pulse.pulse(PULSE_COLOUR, EdgePulseOverlay.STRONG);
			Thread.sleep(PULSE_WAIT);
			BufferedImage picture = screen();
			pulse.render(picture.createGraphics());
			int across = client.getViewportXOffset() + client.getViewportWidth() / 2;
			int down = client.getViewportYOffset() + client.getViewportHeight() / 2;
			assertTrue("the edge", picture.getRGB(across, client.getViewportYOffset() + 1) != 0);
			assertEquals("the middle", 0, picture.getRGB(across, down));
		}
	}

	/** A picture as big as the game's view. */
	private BufferedImage screen()
	{
		Client client = game.getClient();
		return new BufferedImage(client.getViewportXOffset() + client.getViewportWidth(),
			client.getViewportYOffset() + client.getViewportHeight(), BufferedImage.TYPE_INT_ARGB);
	}

	private void startHit()
	{
		waitTicks(FakeGame.CYCLES_PER_TICK);
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 52, true);
	}

	/** Draws a frame the way RuneLite does. */
	private void drawFrame()
	{
		overlay.render(screen().createGraphics());
	}

	/** Other people's fights are left alone, unless it's what you're fighting too. */
	@Test
	public void otherFightsAreLeftAlone()
	{
		sendHit(monster, HitsplatID.POISON, 6, false);
		assertTrue(show().isQuiet());
		game.fight(monster);
		sendHit(monster, HitsplatID.POISON, 6, false);
		assertFalse(show().isQuiet());
	}

	/** In the Wilderness nothing plays on another player, but monsters and you carry on. */
	@Test
	public void noEffectOnOtherPlayersInTheWilderness()
	{
		Player other = game.addPlayer(YOUR_SPOT, YOUR_SPOT);
		game.fight(other);
		game.setWilderness(true);
		sendHit(other, HitsplatID.DAMAGE_MAX_ME, 52, true);
		sendHit(other, HitsplatID.VENOM, 6, false);
		assertTrue("not on them", show().isQuiet());
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 52, true);
		assertFalse("on a monster", show().isQuiet());
		overlay.clear();
		sendHit(game.getClient().getLocalPlayer(), HitsplatID.VENOM, 6, false);
		assertFalse("on you", show().isQuiet());
		overlay.clear();
		game.setWilderness(false);
		waitTicks(1);
		sendHit(other, HitsplatID.DAMAGE_MAX_ME, 52, true);
		assertFalse("and on them elsewhere", show().isQuiet());
	}

	/** Every preview button plays something, in both looks. */
	@Test
	public void everyPreviewPlays()
	{
		for (Hitsplats.Kind kind : Hitsplats.Kind.values())
		{
			if (kind == Hitsplats.Kind.NONE)
			{
				continue;
			}
			hd = true;
			plugin.previewSplat(kind);
			assertFalse(kind + " in HD", show().isQuiet());
			overlay.clear();
			hd = false;
			plugin.previewSplat(kind);
			assertFalse(kind + " in the original look", isOriginalQuiet());
			overlay.clear();
		}
		hd = true;
		plugin.previewHp();
		plugin.previewPrayer();
		assertEquals("+20 HP, +31 Prayer", said());
	}

	/** Loading, hopping and the login screen each stop the show and put its models away. */
	@Test
	public void leavingStopsTheShow()
	{
		for (GameState state : new GameState[]
		{
			GameState.LOADING, GameState.HOPPING, GameState.LOGIN_SCREEN
		})
		{
			startShow();
			sendState(state);
			assertStopped(state.toString());
			sendState(GameState.LOGGED_IN);
		}
	}

	/** Changing the look and turning the plugin off stop the show too. */
	@Test
	public void switchingOffStopsTheShow()
	{
		startShow();
		sendSetting("hdLook");
		assertStopped("the look button");
		startShow();
		plugin.shutDown();
		assertStopped("turning it off");
	}

	/** Turning Ground rings off ends the ring and nothing else. */
	@Test
	public void theRingSettingWorksAtOnce()
	{
		rings = true;
		startShow();
		int before = show().getHd().getParticles().getLive().size();
		rings = false;
		sendSetting("groundRings");
		play(0.01);
		assertEquals("one ring fewer", before - 1, show().getHd().getParticles().getLive().size());
	}

	/** Starts a max hit and lets it run for a moment. */
	private void startShow()
	{
		waitTicks(1);
		sendHit(monster, HitsplatID.DAMAGE_MAX_ME, 52, true);
		play(FRAME_STEP);
		assertTrue("models are out", game.shownCount() > 0);
	}

	/** Moves the HD look on. */
	private void play(double seconds)
	{
		show().update(seconds);
	}

	private void assertStopped(String why)
	{
		assertTrue(why, show().isQuiet());
		assertEquals(why, 0, game.shownCount());
	}
}
