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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.immersivehitsplats.kit.hd.HdKind;
import com.immersivehitsplats.kit.paint.Glow;
import com.immersivehitsplats.kit.particles.Particles;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.stream.Collectors;
import net.runelite.api.NPC;
import net.runelite.api.WorldView;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

/**
 * WHAT: Tests for the HD look, played frame by frame.
 * FUNCTION: Each test plays effects on a FakeGame, moves the show on in small steps while the camera turns, draws it on
 * a small picture and checks what's there.
 * WHY: An effect that never ends, piles up or fails halfway would only be seen in the game.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class HdShowTest
{
	private static final int MONSTER_SPOT = FakeGame.CAMERA_SPOT;
	private static final int TILE_SIZE = 128;
	private static final int BOAT_VIEW = 3;
	private static final double FRAME_STEP = 0.05;
	private static final double SMALL_ERROR = 1e-9;
	private static final int DRAW_EVERY = 4;
	private static final int YAW_STEP = 320;
	private static final int CAMERA_PITCH = 1024;
	private static final int HIT_COLOUR = 0xFF4A3A;
	private static final int GAIN_COLOUR = 0x6BE36B;
	private static final double[] EFFECT_SIZES =
	{
		0.25, 1, 3
	};
	private static final int[] GAIN_AMOUNTS =
	{
		1, 20, 99
	};
	private static final Font BOLD_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);

	@Rule
	public final QuietErrors errors = new QuietErrors();

	private FakeGame game;
	private NPC monster;
	private HdShow show;
	private Graphics2D brush;
	private int frames;
	private int mostShown;

	/** Starts a show in a game where every model exists. */
	@Before
	public void setUp()
	{
		FakeGame full = new FakeGame();
		full.knowEverything();
		start(full);
		brush = new BufferedImage(765, 503, BufferedImage.TYPE_INT_ARGB).createGraphics();
	}

	/** Starts a show with one monster in this game. */
	private void start(FakeGame newGame)
	{
		game = newGame;
		monster = game.addMonster(MONSTER_SPOT, MONSTER_SPOT);
		show = new HdShow(game.getClient(), new GamePieces(game.getClient()), new Glow(), WorldView.TOPLEVEL);
	}

	/** Plays one effect on the monster, on the first number. */
	private void hit(Hitsplats.Kind kind)
	{
		show.splat(kind, new Mark(show.follow(monster), 0), HIT_COLOUR, true);
	}

	/** Every effect shows something at every size and place, never overflows, and puts all its models away. */
	@Test
	public void everyEffectFitsAndEnds()
	{
		for (Hitsplats.Kind kind : Hitsplats.Kind.values())
		{
			for (double size : EFFECT_SIZES)
			{
				for (int place = 0; place < SplatSlots.SPLAT_PLACES && kind != Hitsplats.Kind.NONE; place++)
				{
					show.setSize(size);
					show.splat(kind, new Mark(show.follow(monster), place), HIT_COLOUR, true);
					assertPlaysAndEnds(kind + " at " + size + " in place " + place);
					assertTrue(kind + " uses the game's own effects", mostShown > 0);
				}
			}
		}
	}

	/** Every gain does too, big or small. */
	@Test
	public void everyGainFitsAndEnds()
	{
		for (int amount : GAIN_AMOUNTS)
		{
			for (double size : EFFECT_SIZES)
			{
				show.setSize(size);
				show.gain(false, show.follow(monster), amount, GAIN_COLOUR);
				assertPlaysAndEnds("+" + amount + " HP at " + size);
				show.gain(true, show.follow(monster), amount, GAIN_COLOUR);
				assertPlaysAndEnds("+" + amount + " Prayer at " + size);
			}
		}
	}

	/** All of them at once, at the biggest size, still end. */
	@Test
	public void aBusyFightStillEnds()
	{
		show.setSize(3);
		for (Hitsplats.Kind kind : Hitsplats.Kind.values())
		{
			hit(kind);
		}
		play(HdShow.FOLLOW_SECONDS);
		assertTrue(show.isQuiet());
		assertEquals(0, game.shownCount());
	}

	/** Models that aren't loaded yet are left out; the rest of the effect still plays. */
	@Test
	public void missingModelsAreLeftOut()
	{
		start(new FakeGame());
		for (Hitsplats.Kind kind : Hitsplats.Kind.values())
		{
			if (kind != Hitsplats.Kind.NONE)
			{
				hit(kind);
				assertPlaysAndEnds(kind + " without models");
				assertEquals(0, mostShown);
			}
		}
	}

	/** A hit with nothing to show shows nothing. */
	@Test
	public void nothingShowsForAPlainHit()
	{
		hit(Hitsplats.Kind.NONE);
		assertTrue(show.isQuiet());
	}

	/** clear() stops everything at once and puts every model away. */
	@Test
	public void clearStopsEverything()
	{
		for (Hitsplats.Kind kind : Hitsplats.Kind.values())
		{
			hit(kind);
			say("MAX", null);
			play(0.3);
			show.clear();
			assertTrue(show.isQuiet());
			assertEquals(0, game.shownCount());
			play(1);
			assertTrue(kind + " stays away", show.isQuiet());
		}
	}

	/** Max hits only get a ring if you asked for one, and turning the setting off ends it. */
	@Test
	public void ringsAreOnlyThereWhenAsked()
	{
		show.splat(Hitsplats.Kind.MAX_HIT, new Mark(show.follow(monster), 0), HIT_COLOUR, false);
		assertEquals("not asked for", 0, rings());
		hit(Hitsplats.Kind.MAX_HIT);
		play(FRAME_STEP);
		assertEquals("asked for", 1, rings());
		show.endRings();
		play(FRAME_STEP);
		assertEquals("turned off", 0, rings());
		assertFalse("the rest goes on", show.isQuiet());
	}

	private long rings()
	{
		return show.getHd().getParticles().getLive().stream().filter(piece -> piece.kind == HdKind.RING).count();
	}

	/** Going to another floor stops what was showing. */
	@Test
	public void anotherFloorStopsEverything()
	{
		hit(Hitsplats.Kind.BURN);
		play(0.2);
		show.setPlane(0);
		assertFalse("the same floor", show.isQuiet());
		show.setPlane(1);
		assertTrue("upstairs", show.isQuiet());
		assertEquals(0, game.shownCount());
	}

	/** Effects go along with whoever was hit, and stay behind if they step onto a boat. */
	@Test
	public void effectsFollowWhoeverWasHit()
	{
		game.addBoat(BOAT_VIEW, 0);
		Spot spot = show.follow(monster);
		assertSame("one spot each", spot, show.follow(monster));
		game.move(monster, MONSTER_SPOT + TILE_SIZE, MONSTER_SPOT, WorldView.TOPLEVEL);
		frame();
		assertEquals("it follows", MONSTER_SPOT + TILE_SIZE, spot.getX(), SMALL_ERROR);
		game.move(monster, 0, 0, BOAT_VIEW);
		frame();
		assertEquals("it stays ashore", MONSTER_SPOT + TILE_SIZE, spot.getX(), SMALL_ERROR);
		play(HdShow.FOLLOW_SECONDS + 1);
		game.move(monster, MONSTER_SPOT, MONSTER_SPOT, WorldView.TOPLEVEL);
		frame();
		assertEquals("it lets go in the end", MONSTER_SPOT + TILE_SIZE, spot.getX(), SMALL_ERROR);
	}

	/** Words that come together each get a row, on each person, and there are never too many. */
	@Test
	public void wordsTakeRows()
	{
		say("+20 HP", null);
		say("+7 Prayer", new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB));
		NPC other = game.addMonster(MONSTER_SPOT + TILE_SIZE, MONSTER_SPOT);
		show.say(new HdPops.Pop(show.follow(other), "MAX", HIT_COLOUR, null, ImmersiveHitsplatsConfig.PopStyle.ARC, -1,
			true));
		assertEquals("[0, 1, 0]", rows());
		play(SplatOverlay.TOGETHER_SECONDS + FRAME_STEP);
		say("+3 HP", null);
		assertEquals("the lowest row is free again", "[0, 1, 0, 0]", rows());
		for (int i = 0; i < SplatOverlay.MAX_POPS * 2; i++)
		{
			say("+1", null);
		}
		assertEquals(SplatOverlay.MAX_POPS, show.getPops().getPops().size());
		play(SplatOverlay.POP_SECONDS + FRAME_STEP);
		assertTrue(show.isQuiet());
	}

	private void say(String text, BufferedImage picture)
	{
		show.say(new HdPops.Pop(show.follow(monster), text, GAIN_COLOUR, picture,
			ImmersiveHitsplatsConfig.PopStyle.RISE, 1, false));
	}

	private String rows()
	{
		return show.getPops().getPops().stream().map(HdPops.Pop::getLane).collect(Collectors.toList()).toString();
	}

	/** A bigger Effect size means more pieces. */
	@Test
	public void theSizeSettingCounts()
	{
		int before = 0;
		for (double size : EFFECT_SIZES)
		{
			show.setSize(size);
			hit(Hitsplats.Kind.MAX_HIT);
			int now = show.getHd().getParticles().getLive().size();
			assertTrue("more at " + size, now > before);
			before = now;
			show.clear();
		}
	}

	/** Plays on until everything is gone, checking each frame that nothing piles up. */
	private void assertPlaysAndEnds(String what)
	{
		mostShown = 0;
		boolean played = false;
		for (double time = 0; time < HdShow.FOLLOW_SECONDS && !(played && show.isQuiet()); time += FRAME_STEP)
		{
			frame();
			int pieces = show.getHd().getParticles().getLive().size();
			int lights = show.getLights().getLive().size();
			played |= pieces + lights > 0;
			assertTrue(what + " has too many pieces: " + pieces, pieces < Particles.MAX_PARTICLES);
			assertTrue(what + " has too many lights: " + lights, lights < Lights.MAX_LIGHTS);
			mostShown = Math.max(mostShown, game.shownCount());
		}
		assertTrue(what + " never showed", played);
		assertTrue(what + " goes on after its owner is let go", show.isQuiet());
		assertEquals(what + " leaves models behind", 0, game.shownCount());
	}

	/** Plays on for a while. */
	private void play(double seconds)
	{
		for (double time = 0; time < seconds; time += FRAME_STEP)
		{
			frame();
		}
	}

	/** Plays one frame while the camera turns, and draws it now and then. */
	private void frame()
	{
		game.setCamera(frames * YAW_STEP % FakeGame.CAMERA_TURN, CAMERA_PITCH, 512);
		show.update(FRAME_STEP);
		if (frames++ % DRAW_EVERY == 0)
		{
			game.drawObjects();
			show.draw(brush, BOLD_FONT);
		}
	}
}
