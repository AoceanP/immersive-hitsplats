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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.immersivehitsplats.kit.paint.Glow;
import com.immersivehitsplats.kit.paint.HdPainter;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Actor;
import net.runelite.api.Perspective;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import org.junit.Test;

/**
 * WHAT: Tests for the parts the HD look is made of.
 * FUNCTION: Each test uses one part on its own: the places of the numbers, the spots round them, the game's models, the
 * words, the edge pulse, the camera on a boat, the cues and the look button.
 * WHY: A small part is easier to check alone than inside a whole show.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class HdPartsTest
{
	private static final int MONSTER_SPOT = FakeGame.CAMERA_SPOT;
	private static final int BOAT_VIEW = 3;
	private static final int CAMERA_PITCH = 1024;
	/** From nearly level to the steepest the game allows, about 67 degrees. */
	private static final int[] CAMERA_PITCHES =
	{
		1024, 2000, 3064
	};
	private static final int QUARTER_TURN = FakeGame.CAMERA_TURN / 4;
	private static final int HIT_COLOUR = 0xFF4A3A;
	private static final int BYTE_MASK = 0xFF;
	private static final int ALPHA_SHIFT = 24;
	private static final double SMALL_ERROR = 1e-9;
	/** Whole pixels and whole local units both round, so a spot on the screen can be a little off. */
	private static final double PIXEL_ERROR = 2.5;

	/** Numbers fill the four places in turn. With all four in use the game shows no new one. */
	@Test
	public void placesAreFilledLikeTheGameDoes()
	{
		SplatSlots slots = new SplatSlots();
		FakeGame game = new FakeGame();
		Actor monster = game.addMonster(MONSTER_SPOT, MONSTER_SPOT);
		Actor other = game.addMonster(MONSTER_SPOT, MONSTER_SPOT);
		assertEquals(0, slots.take(monster, 0, 70));
		assertEquals(1, slots.take(monster, 0, 60));
		assertEquals("someone else starts at the first", 0, slots.take(other, 0, 70));
		assertEquals(2, slots.take(monster, 30, 100));
		assertEquals(3, slots.take(monster, 30, 100));
		assertEquals("all busy", SplatSlots.NOT_SHOWN, slots.take(monster, 30, 500));
		assertEquals("the second is free first", 1, slots.take(monster, 65, 100));
		assertEquals("only the first is free", 0, slots.take(monster, 80, 150));
		assertEquals("all free again", 0, slots.take(monster, 200, 270));
		assertEquals("after the one in use", 1, slots.take(monster, 230, 300));
		assertEquals("not back to the first", 2, slots.take(monster, 280, 350));
		slots.tidy(280);
		assertEquals("the other one is forgotten", 1, slots.count());
		slots.clear();
		assertEquals(0, slots.count());
	}

	/** Spots round a number are the same distance from it on your screen, however you turn, tilt or zoom. */
	@Test
	public void effectsHugTheNumberAtAnyZoom()
	{
		FakeGame game = new FakeGame();
		for (int zoom : new int[]
		{
			256, 512, 1024
		})
		{
			for (int pitch : CAMERA_PITCHES)
			{
				for (int yaw = 0; yaw < FakeGame.CAMERA_TURN; yaw += 1500)
				{
					game.setCamera(yaw, pitch, zoom);
					checkEdges(game, MONSTER_SPOT, MONSTER_SPOT, "zoom " + zoom + ", pitch " + pitch + ", yaw " + yaw);
				}
			}
		}
	}

	/** The same goes for someone who isn't in the middle of your screen. */
	@Test
	public void effectsHugTheNumberAwayFromTheMiddle()
	{
		FakeGame game = new FakeGame();
		for (int pitch : CAMERA_PITCHES)
		{
			for (int yaw = 0; yaw < FakeGame.CAMERA_TURN; yaw += 3000)
			{
				game.setCamera(yaw, pitch, 512);
				for (int tiles = -5; tiles <= 5; tiles++)
				{
					int away = tiles * Perspective.LOCAL_TILE_SIZE;
					String where = tiles + " tiles off, pitch " + pitch + ", yaw " + yaw;
					checkEdges(game, MONSTER_SPOT + away, MONSTER_SPOT, where + ", east");
					checkEdges(game, MONSTER_SPOT, MONSTER_SPOT + away, where + ", north");
				}
			}
		}
	}

	/** Checks a circle round each of the four places on someone who stands here. */
	private static void checkEdges(FakeGame game, int x, int y, String where)
	{
		HdPainter painter = painter(game);
		Spot spot = new Spot();
		spot.moveTo(x, y);
		spot.measure(FakeGame.ACTOR_HEIGHT);
		spot.look(painter, CameraTurn.tilt(game.getClient()));
		for (int place = 0; place < SplatSlots.SPLAT_PLACES; place++)
		{
			Mark mark = new Mark(spot, place);
			Point2D number = mark.onScreen(painter);
			assertNotNull(where, number);
			for (double angle = 0; angle < 2 * Math.PI; angle += 0.5)
			{
				Vec edge = mark.edge(angle, Mark.NUMBER_EDGE);
				Point2D seen = painter.project(edge.x, edge.y, edge.z);
				double wantX = number.getX() + Math.cos(angle) * Mark.NUMBER_EDGE;
				double wantY = number.getY() - Math.sin(angle) * Mark.NUMBER_EDGE;
				assertEquals("place " + place + ", angle " + angle + ", " + where, 0, seen.distance(wantX, wantY),
					PIXEL_ERROR);
			}
		}
	}

	/** A painter that sees this game, turned the way the camera is. */
	private static HdPainter painter(FakeGame game)
	{
		HdPainter painter = new HdPainter((x, y, z) ->
		{
			net.runelite.api.Point at = Perspective.localToCanvas(game.getClient(), new LocalPoint((int) Math.round(x),
				(int) Math.round(y), WorldView.TOPLEVEL), 0, (int) Math.round(z));
			return at == null ? null : new Point2D.Double(at.getX(), at.getY());
		}, new Glow());
		double angle = CameraTurn.angle(game.getClient(), WorldView.TOPLEVEL);
		painter.setCameraSide(Math.cos(angle), Math.sin(angle));
		return painter;
	}

	/** Pieces by the number grow as you zoom out, but never by more than double. */
	@Test
	public void piecesByTheNumberFollowTheZoom()
	{
		FakeGame game = new FakeGame();
		Spot spot = new Spot();
		spot.moveTo(MONSTER_SPOT, MONSTER_SPOT);
		double before = 0;
		for (int zoom : new int[]
		{
			4096, 1024, 512, 1
		})
		{
			game.setCamera(0, CAMERA_PITCH, zoom);
			spot.look(painter(game), CameraTurn.tilt(game.getClient()));
			assertTrue("bigger at " + zoom, spot.near() > before);
			before = spot.near();
		}
		assertEquals(Spot.MOST_NEAR, before, SMALL_ERROR);
	}

	/** Every effect of the game's loads, moves and fades, and a hidden one has no model. */
	@Test
	public void gameModelsShowAndFade()
	{
		FakeGame game = new FakeGame();
		game.knowEverything();
		GamePieces pieces = new GamePieces(game.getClient());
		for (GameEffect effect : GameEffect.values())
		{
			GamePiece piece = pieces.effect(effect, HIT_COLOUR);
			assertNotNull(effect + " loads", piece);
			piece.play(effect.seconds / 2, false);
			piece.look(1, 0.5);
			assertEquals(effect + " is half there", 128, piece.getModel().getFaceTransparencies()[0] & BYTE_MASK);
			piece.look(1, 1);
			assertEquals(effect + " comes back", 0, piece.getModel().getFaceTransparencies()[0] & BYTE_MASK);
			piece.look(0, 1);
			assertNull(effect + " starts from nothing", piece.getModel());
			assertNull(effect + " isn't loaded yet", new GamePieces(new FakeGame().getClient()).effect(effect,
				GamePieces.OWN_COLOURS));
		}
	}

	/** Words end at their own size: MAX is a third bigger than the others, and lands bigger still. */
	@Test
	public void wordsBounceOnce()
	{
		assertEquals(1.85, HdPops.sizeAt(true, 0), SMALL_ERROR);
		assertEquals(1.3, HdPops.sizeAt(true, 0.5), SMALL_ERROR);
		assertEquals(1, HdPops.sizeAt(false, 0), SMALL_ERROR);
		assertEquals(1.2, HdPops.sizeAt(false, 0.1), SMALL_ERROR);
		assertEquals(1, HdPops.sizeAt(false, 0.5), SMALL_ERROR);
	}

	/** The edge pulse is as strong on every side, no stronger in the corners, and never reaches the middle. */
	@Test
	public void theEdgePulseLeavesTheMiddleClear()
	{
		int wide = 400;
		int tall = 300;
		BufferedImage picture = new BufferedImage(wide, tall, BufferedImage.TYPE_INT_ARGB);
		SoftFrame.draw(picture.createGraphics(), new Rectangle(0, 0, wide, tall), HIT_COLOUR, EdgePulseOverlay.STRONG);
		int side = alpha(picture, 0, tall / 2);
		assertTrue("you can see it", side > 40);
		assertEquals("top", side, alpha(picture, wide / 2, 0), 2);
		assertEquals("right", side, alpha(picture, wide - 1, tall / 2), 2);
		assertEquals("bottom", side, alpha(picture, wide / 2, tall - 1), 2);
		int deep = (int) Math.ceil(tall * SoftFrame.DEPTH_PART) + 1;
		for (int y = 0; y < tall; y++)
		{
			for (int x = 0; x < wide; x++)
			{
				int here = alpha(picture, x, y);
				assertTrue("nowhere is stronger: " + x + ", " + y, here <= side + 2);
				boolean middle = x >= deep * 2 && x < wide - deep * 2 && y >= deep && y < tall - deep;
				assertTrue("the middle is clear: " + x + ", " + y, !middle || here == 0);
			}
		}
		SoftFrame.draw(picture.createGraphics(), new Rectangle(0, 0, 0, 0), HIT_COLOUR, 1);
	}

	private static int alpha(BufferedImage picture, int x, int y)
	{
		return picture.getRGB(x, y) >>> ALPHA_SHIFT;
	}

	/** On a boat the camera's turn is counted from the deck. */
	@Test
	public void theCameraCountsFromTheDeck()
	{
		FakeGame game = new FakeGame();
		game.addBoat(BOAT_VIEW, Math.PI / 2);
		game.setCamera(QUARTER_TURN, 0, 512);
		double ashore = CameraTurn.angle(game.getClient(), WorldView.TOPLEVEL);
		assertEquals(Math.PI / 2, ashore, 0.01);
		assertEquals(ashore - Math.PI / 2, CameraTurn.angle(game.getClient(), BOAT_VIEW), 0.01);
		assertEquals("a boat that has gone", ashore, CameraTurn.angle(game.getClient(), BOAT_VIEW + 1), SMALL_ERROR);
	}

	/** Things come in the order they're due, and one that fails doesn't stop the next. */
	@Test
	public void cuesComeInOrder()
	{
		Cues cues = new Cues();
		List<String> order = new ArrayList<>();
		cues.after(0.2, () -> order.add("later"));
		cues.after(0.1, () ->
		{
			throw new IllegalStateException("a step that fails");
		});
		cues.after(0.1, () -> order.add("first"));
		cues.after(-1, () -> order.add("now"));
		for (int i = 0; i < 5; i++)
		{
			cues.update(0.05);
		}
		assertEquals("[now, first, later]", order.toString());
		assertEquals(0, cues.count());
	}

	/** The look button offers the look you don't have. */
	@Test
	public void theLookButtonSaysWhatItDoes()
	{
		assertEquals("Use original look", SplatPanel.lookText(true));
		assertEquals("Use HD look", SplatPanel.lookText(false));
	}
}
