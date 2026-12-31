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
import com.immersivehitsplats.kit.core.Motion;
import com.immersivehitsplats.kit.paint.Glow;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: The drawing layer on top of the game: the hitsplat effects' particles and the pops that rise over you.
 * FUNCTION: Every frame RuneLite calls render(). It moves the particles by however much time has passed, draws
 * each one with drawParticle(), then draws the pops with drawPop(). It stops early when there's nothing to draw.
 * The HD look has its own effects and pops: drawShows() moves and draws the HdShow of each world.
 * WHY: Light, glints and rising text are cheap to draw as an overlay, and they move smoothly at any frame rate.
 * PRE: Everything runs on the client thread, the same thread that adds particles and pops.
 * POST: Particles and pops age with real time and are removed when they're done.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
class SplatOverlay extends Overlay
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(SplatOverlay.class);

	/** Each particle's colour, with its most solid opacity as the alpha. shade() and tinted() fade it. */
	private static final Color SPARK_TRAIL_COLOUR = new Color(255, 205, 90, 220); // a spark's streak
	private static final Color SPARK_HEAD_COLOUR = new Color(255, 250, 220, 240); // a spark's bright tip
	private static final Color DUST_COLOUR = new Color(205, 195, 180, 90); // dust clouds
	private static final Color SMOKE_COLOUR = new Color(50, 46, 44, 150); // smoke
	private static final Color DROPLET_COLOUR = new Color(205, 232, 255, 210); // drips and droplets
	private static final Color EMBER_GLOW_COLOUR = new Color(255, 160, 60, 160); // an ember's glow
	private static final Color EMBER_CORE_COLOUR = new Color(255, 220, 140, 230); // an ember's core
	private static final Color BUBBLE_COLOUR = new Color(190, 240, 210, 200); // bubbles
	private static final Color BUBBLE_SHINE_COLOUR = new Color(255, 255, 255, 180); // a bubble's shine
	private static final Color GLINT_COLOUR = new Color(255, 236, 170, 230); // glints and stars
	private static final Color MOTE_GLOW_COLOUR = new Color(255, 240, 190, 150); // a mote's halo
	private static final Color MOTE_CORE_COLOUR = new Color(255, 255, 235, 230); // a mote's core
	/** The alpha of a fully solid colour, and the mask that keeps one colour channel (0 to 255). */
	static final double OPAQUE = 255.0;
	static final int CHANNEL_MASK = 0xFF;
	/** Where red and green sit in a 0xRRGGBB colour, in bits from the right. */
	static final int RED_SHIFT = 16;
	static final int GREEN_SHIFT = 8;
	/** Nanoseconds in one second, for turning System.nanoTime() into seconds. */
	static final double NANOS_PER_SECOND = 1e9;
	/** The seed for the particles' random numbers. Any number works; a fixed one keeps tests repeatable. */
	static final long PARTICLE_SEED = 7;
	/** No worldview chosen yet. */
	static final int NO_VIEW = -1;
	/** Particles fade in over this first part of their life, and start fading out at this point. */
	static final double FADE_IN = 0.08;
	static final double FADE_OUT_FROM = 0.66;
	/** A gradient from a solid centre (0) to a clear edge (1). */
	private static final float[] CENTRE_TO_EDGE = {0f, 1f};

	/** Spark: its streak is as long as the distance it covers in this many seconds, and its tip's radius in pixels. */
	static final double SPARK_TAIL_SECONDS = 0.03;
	static final double SPARK_HEAD_RADIUS = 1;
	/** Dust: starts at this part of its size and grows by this much of its size over its life. */
	static final double DUST_START = 0.6;
	static final double DUST_GROWTH = 1.0;
	/** Smoke: starts at this part of its size and grows by this much of its size over its life. */
	static final double SMOKE_START = 0.5;
	static final double SMOKE_GROWTH = 1.5;
	/** A drip's radius, in pixels. */
	static final double DROPLET_RADIUS = 1.2;
	/** An ember's glow and bright core, as radii in pixels. */
	static final double EMBER_GLOW_RADIUS = 4;
	static final double EMBER_CORE_RADIUS = 1;
	/** A bubble's outline width, and its shine: how far left and up of centre (as parts of its size) and how wide. */
	static final float BUBBLE_LINE = 1f;
	static final double BUBBLE_SHINE_LEFT = 0.5;
	static final double BUBBLE_SHINE_UP = 0.6;
	static final double BUBBLE_SHINE_PIXELS = 1.2;
	/** A glint or star: its smallest arm length and line width, in pixels. Its size is added at full twinkle. */
	static final double GLINT_MIN_ARM = 1;
	static final float GLINT_LINE = 1.2f;
	/** A mote's halo and core, as radii in pixels. */
	static final double MOTE_GLOW_RADIUS = 6;
	static final double MOTE_CORE_RADIUS = 1.2;
	/** A ripple: starts at this part of its size, its smallest radius and line width in pixels, its most solid alpha,
	 * and how flat it is (height over width), since it lies on the ground. */
	static final double RIPPLE_START = 0.25;
	static final double RIPPLE_MIN_RADIUS = 2;
	static final float RIPPLE_LINE = 1.6f;
	static final double RIPPLE_ALPHA = 0.8;
	static final double RIPPLE_FLATNESS = 0.42;
	/** A glow: its radius as a part of its size when its edge is off screen, its smallest radius in pixels, the part
	 * of its radius it starts at, and its gradient stops and alphas (solid centre, softer middle, clear edge). */
	static final double GLOW_OFFSCREEN_PART = 0.25;
	static final double GLOW_MIN_RADIUS = 4;
	static final double GLOW_START = 0.6;
	private static final float[] GLOW_STOPS = {0f, 0.4f, 1f};
	static final double GLOW_CORE_ALPHA = 0.55;
	static final double GLOW_MIDDLE_ALPHA = 0.2;

	/** How long a pop lasts, in seconds. */
	static final double POP_SECONDS = 1.3;
	/** How far a Rise pop rises, in local units. It starts at the height it was given, just above the head. */
	static final int POP_RISE = 40;
	/** A pop fades in over this first part of its life, and starts fading out at this point. */
	static final double POP_FADE_IN = 0.12;
	static final double POP_FADE_OUT_FROM = 0.55;
	/** A normal pop's bounce: over BOUNCE_PART it grows from BOUNCE_START by BOUNCE_GROW, then settles back by
	 * BOUNCE_SETTLE, starting at BOUNCE_SETTLE_FROM and taking BOUNCE_SETTLE_PART. */
	static final double BOUNCE_PART = 0.18;
	static final double BOUNCE_START = 0.5;
	static final double BOUNCE_GROW = 0.7;
	static final double BOUNCE_SETTLE = 0.2;
	static final double BOUNCE_SETTLE_FROM = 0.1;
	static final double BOUNCE_SETTLE_PART = 0.08;
	/** An Arc pop: how high it climbs and how far it then drops (local units), and how far it drifts sideways (pixels). */
	static final double ARC_UP = 50;
	/** u * (1 - u) peaks at a quarter when u is a half, so ARC_PEAK_SCALE times it peaks at exactly 1. */
	static final double ARC_PEAK_SCALE = 4;
	static final double ARC_DROP = 45;
	static final double ARC_SIDE_PIXELS = 45;
	/** A MAX pop punches in at CRIT_PUNCH times normal size and settles to CRIT_SIZE over CRIT_PUNCH_PART of its life. */
	static final double CRIT_PUNCH = 2.6;
	static final double CRIT_SIZE = 1.6;
	static final double CRIT_PUNCH_PART = 0.15;
	/** A MAX pop shakes side to side this many pixels, this fast (radians per life), fading out by CRIT_SHAKE_PART. */
	static final double CRIT_SHAKE_PIXELS = 3;
	static final double CRIT_SHAKE_SPEED = 90;
	static final double CRIT_SHAKE_PART = 0.35;
	/** Pop text: how far its shadow sits from it, and where the text sits below the pop's point, in pixels. */
	static final int SHADOW_OFFSET = 1;
	static final int TEXT_BASELINE = 4;
	/** Halving a width centres it. */
	static final int HALVES = 2;

	/**
	 * WHAT: One pop: the text, its colour, where and when, how it moves, and whether it's a MAX.
	 * FUNCTION: lane is the row it rises in, so pops that arrive together don't overlap. style picks Rise or Arc, side
	 * is which way an Arc pop drifts (1 right, -1 left), and crit makes it punch in big and shake.
	 * WHY: A Saradomin brew or a combo food can raise HP on the same tick as a prayer sip, so each pop remembers its
	 * own row to keep them from overlapping.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Pop
	{
		final String text;
		final int rgb;
		final double x;
		final double y;
		final double z;
		final int plane;
		final double start;
		final ImmersiveHitsplatsConfig.PopStyle style;
		final int side;
		final boolean crit;
		// Its row when several arrive together: 0 is the lowest.
		int lane;
		/** How many pixels higher it sits, from the Text height setting. */
		private int lift;

		/**
		 * WHAT: Makes a pop.
		 * FUNCTION: It checks text, style and side, then stores everything.
		 * WHY: The plugin makes one for each HP or Prayer gain, and for max hits.
		 * PRE: rgb is the text colour as 0xRRGGBB. (x, y) are local units; z is the starting height above the ground,
		 * usually just above the head; start is in seconds. side is 1 or -1.
		 * POST: The pop exists; it shows once addPop() is called.
		 * RETURN: Nothing (a constructor).
		 * THROWS: NullPointerException if text or style is null; IllegalArgumentException if side isn't 1 or -1.
		 */
		Pop(String text, int rgb, double x, double y, double z, int plane, double start,
			ImmersiveHitsplatsConfig.PopStyle style, int side, boolean crit)
		{
			this.text = java.util.Objects.requireNonNull(text, "text");
			this.style = java.util.Objects.requireNonNull(style, "style");
			if (side != 1 && side != -1)
			{
				throw new IllegalArgumentException("side must be 1 or -1, not " + side);
			}
			this.side = side;
			this.crit = crit;
			this.rgb = rgb;
			this.x = x;
			this.y = y;
			this.z = z;
			this.plane = plane;
			this.start = start;
		}

		/** Moves it up by this many pixels, and returns it. */
		Pop raisedBy(int pixels)
		{
			lift = pixels;
			return this;
		}
	}

	private final Client client;
	private final Particles particles = new Particles(PARTICLE_SEED);
	private final List<Pop> pops = new ArrayList<>();
	/** The HD look in every world it has played in, by the world's id: the main world, and any boat. */
	private final Map<Integer, HdShow> shows = new HashMap<>();
	private final GamePieces pieces;
	private final Glow glow = new Glow();
	private final Pictures pictures;
	private int plane;
	private int view = NO_VIEW;
	private long lastNanos;

	/**
	 * WHAT: Sets the overlay up to draw over the world.
	 * FUNCTION: OverlayPosition.DYNAMIC and OverlayLayer.ABOVE_SCENE draw it over the game world, and PRIORITY_LOW
	 * keeps it under RuneLite's more important overlays. The HD look gets the game's models from GamePieces and its
	 * small HP and Prayer pictures from spriteManager.
	 * WHY: The effects belong in the world, on top of the game but out of the way of other overlays.
	 * PRE: Made by RuneLite's injector when the plugin starts.
	 * POST: The overlay is ready; it draws once the plugin adds it to the overlay manager.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	@Inject
	SplatOverlay(Client client, SpriteManager spriteManager)
	{
		this.client = client;
		pieces = new GamePieces(client);
		pictures = new Pictures(sprite -> spriteManager.getSprite(sprite, 0));
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(Overlay.PRIORITY_LOW);
	}

	/**
	 * WHAT: The overlay's particle system.
	 * FUNCTION: return particles; every effect adds its particles to this one list.
	 * WHY: Every effect in the plugin adds its particles here, so there is exactly one list being drawn.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the particle system
	 * THROWS: Nothing.
	 */
	Particles getParticles()
	{
		return particles;
	}

	/**
	 * WHAT: Sets which worldview and floor effects are drawn on.
	 * FUNCTION: It stores both; project() uses them to place things on screen.
	 * WHY: On a boat everything belongs to the boat's worldview, and on a different floor the projection must use
	 * that floor, or effects would appear in the wrong place.
	 * PRE: view is a worldview id; plane is the floor (0 to 3).
	 * POST: Drawing uses that view and floor from now on.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setView(int view, int plane)
	{
		this.view = view;
		this.plane = plane;
	}

	/**
	 * WHAT: The HD look in one world, ready to play something.
	 * FUNCTION: It finds that world's HdShow, or makes one the first time, and gives it the world's floor.
	 * WHY: A boat has its own floor and its own spots, so what plays on it must be kept apart from the main world.
	 * PRE: Client thread. world isn't null.
	 * POST: The show is drawn every frame until clear().
	 * RETURN: the show
	 * THROWS: NullPointerException if world is null.
	 */
	HdShow showIn(WorldView world)
	{
		Checks.notNull(world, "world");
		HdShow show = shows.computeIfAbsent(world.getId(), id -> new HdShow(client, pieces, glow, id));
		show.setPlane(world.getPlane());
		return show;
	}

	/**
	 * WHAT: The game's small HP and Prayer pictures.
	 * FUNCTION: return pictures; they're loaded when they're first asked for.
	 * WHY: The HD look puts one in front of "+20 HP" and "+7 Prayer".
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the pictures
	 * THROWS: Nothing.
	 */
	Pictures getPictures()
	{
		return pictures;
	}

	/**
	 * WHAT: Ends every HD ring on the ground at once.
	 * FUNCTION: It calls endRings() on every show.
	 * WHY: Turning Ground rings off should work straight away.
	 * PRE: Client thread.
	 * POST: No HD ring is showing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void endRings()
	{
		shows.values().forEach(HdShow::endRings);
	}

	/** At most this many pops at once, so a long fight doesn't stack a tower of them. */
	static final int MAX_POPS = 6;
	/** Pops starting this close together (seconds) share the screen, so they take separate rows. */
	static final double TOGETHER_SECONDS = 0.5;
	/** How far apart the rows are, in pixels. */
	static final int LANE_PIXELS = 18;

	/**
	 * WHAT: Shows a new pop.
	 * FUNCTION: If MAX_POPS are already showing, pops.remove(0) drops the oldest. freeLane() finds a row that isn't
	 * busy, and the pop is added.
	 * WHY: HP and Prayer can rise together, and pops drawn on top of each other can't be read.
	 * PRE: Client thread.
	 * POST: The pop is showing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void addPop(Pop pop)
	{
		if (pops.size() >= MAX_POPS)
		{
			pops.remove(0);
		}
		pop.lane = freeLane(pops, pop.start);
		pops.add(pop);
	}

	/**
	 * WHAT: The lowest free row for a new pop.
	 * FUNCTION: It collects the rows used by pops that started within TOGETHER_SECONDS, then counts up from 0 to
	 * the first free row.
	 * WHY: Pops that arrive together stack upward in neat rows instead of overlapping. Kept static so it can be
	 * tested.
	 * PRE: pops are the pops showing now; start is the new pop's start time.
	 * POST: Nothing changes.
	 * RETURN: the row number, 0 being the lowest
	 * THROWS: Nothing.
	 */
	static int freeLane(java.util.List<Pop> pops, double start)
	{
		java.util.Set<Integer> taken = new java.util.HashSet<>();
		for (Pop other : pops)
		{
			if (Math.abs(other.start - start) < TOGETHER_SECONDS)
			{
				taken.add(other.lane);
			}
		}
		int lane = 0;
		while (taken.contains(lane))
		{
			lane++;
		}
		return lane;
	}

	/**
	 * WHAT: Removes everything drawn.
	 * FUNCTION: It empties the particles and the pops, stops every HD show, and forgets the loaded models.
	 * WHY: Logging out, hopping worlds or a new map means none of it is in the right place any more.
	 * PRE: Client thread.
	 * POST: Nothing is drawn until new effects play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		particles.clear();
		pops.clear();
		shows.values().forEach(HdShow::clear);
		shows.clear();
		pieces.clear();
	}

	/**
	 * WHAT: Draws one frame of effects.
	 * FUNCTION: dt is the time since the last frame, from System.nanoTime(), and particles.update(dt) moves
	 * everything by that much. drawShows() does the same for the HD look. If there are no particles or pops it
	 * returns straight away. Otherwise it draws every particle, then every pop younger than POP_SECONDS, removing
	 * older ones. Each one is drawn through guardedDraw(), so one that fails is skipped and the rest still show.
	 * WHY: RuneLite calls this every frame. Moving things by real time keeps the motion smooth whatever the frame
	 * rate is.
	 * PRE: Client thread. g is the game's graphics.
	 * POST: Particles have moved and finished pops are gone.
	 * RETURN: null, because this overlay doesn't take up a box of its own
	 * THROWS: Nothing.
	 */
	@Override
	public Dimension render(Graphics2D g)
	{
		long nanos = System.nanoTime();
		double dt = lastNanos == 0 ? 0 : (nanos - lastNanos) / NANOS_PER_SECOND;
		lastNanos = nanos;
		particles.update(dt);
		drawShows(g, dt);
		if (particles.getLive().isEmpty() && pops.isEmpty())
		{
			return null;
		}
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		for (Particles.Particle p : particles.getLive())
		{
			guardedDraw(g, () -> drawParticle(g, p));
		}
		double now = nanos / NANOS_PER_SECOND;
		Iterator<Pop> it = pops.iterator();
		while (it.hasNext())
		{
			Pop pop = it.next();
			double age = (now - pop.start) / POP_SECONDS;
			if (age >= 1)
			{
				it.remove();
				continue;
			}
			guardedDraw(g, () -> drawPop(g, pop, age));
		}
		return null;
	}

	/**
	 * WHAT: Moves and draws the HD look in every world.
	 * FUNCTION: A world that is gone, like a boat you left behind, has its show stopped and taken out. Every other show
	 * gets its world's floor again, then update() and, if it has something to show, draw(). A show that fails is
	 * cleared, and guardedDraw() logs why.
	 * WHY: Clearing a broken show stops the same error coming back every frame, and takes its models out of the game.
	 * PRE: Client thread, while rendering.
	 * POST: Every show has moved on by dt seconds.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drawShows(Graphics2D g, double dt)
	{
		Iterator<Map.Entry<Integer, HdShow>> it = shows.entrySet().iterator();
		while (it.hasNext())
		{
			Map.Entry<Integer, HdShow> entry = it.next();
			HdShow show = entry.getValue();
			WorldView world = client.getWorldView(entry.getKey());
			if (world == null)
			{
				it.remove();
				show.clear();
				continue;
			}
			guardedDraw(g, () ->
			{
				try
				{
					show.setPlane(world.getPlane());
					show.update(dt);
					if (!show.isQuiet())
					{
						g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
						show.draw(g, FontManager.getRunescapeBoldFont());
					}
				}
				catch (RuntimeException e)
				{
					show.clear();
					throw e;
				}
			});
		}
	}

	/**
	 * WHAT: Draws one thing, and puts the drawing settings back afterwards even if it fails.
	 * FUNCTION: It saves g's transform, composite (transparency), paint and stroke, runs draw inside a try, and restores
	 * all four in finally. A RuntimeException is logged at debug level and that one thing is skipped.
	 * WHY: Drawing changes those settings as it goes; if one particle failed halfway, every later one would be drawn
	 * moved, tinted or see-through. This keeps one bad particle from spoiling the frame.
	 * PRE: Client thread, while rendering.
	 * POST: g's settings are as they were before.
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private static void guardedDraw(Graphics2D g, Runnable draw)
	{
		AffineTransform transform = g.getTransform();
		Composite composite = g.getComposite();
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		try
		{
			draw.run();
		}
		catch (RuntimeException e)
		{
			LOG.debug("Skipped drawing one effect after an error", e);
		}
		finally
		{
			g.setTransform(transform);
			g.setComposite(composite);
			g.setPaint(paint);
			g.setStroke(stroke);
		}
	}

	/**
	 * WHAT: Turns a spot in the world into a spot on the screen.
	 * FUNCTION: Perspective.localToCanvas() turns a world spot and height into a spot on your screen.
	 * WHY: Everything the overlay draws lives in the world but is painted on the flat screen.
	 * PRE: Client thread. (x, y) are local units; z is the height above the ground.
	 * POST: Nothing changes.
	 * RETURN: the screen point, or null when it's off screen or behind the camera
	 * THROWS: Nothing.
	 */
	private Point project(double x, double y, double z)
	{
		LocalPoint lp = new LocalPoint((int) x, (int) y, view);
		return Perspective.localToCanvas(client, lp, plane, (int) z);
	}

	/**
	 * WHAT: One of the named particle colours, faded.
	 * FUNCTION: It keeps the colour's red, green and blue, and sets its alpha to base.getAlpha() * fraction, so 1 is as
	 * solid as that particle gets and 0 is invisible.
	 * WHY: Every particle fades in and out; this keeps each colour named in one place.
	 * PRE: fraction is 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the faded colour
	 * THROWS: Nothing.
	 */
	private static Color shade(Color base, double fraction)
	{
		return new Color(base.getRed(), base.getGreen(), base.getBlue(), (int) (base.getAlpha() * fraction));
	}

	/**
	 * WHAT: Makes a see-through colour from a hex colour and an alpha.
	 * FUNCTION: It splits 0xRRGGBB into red, green and blue with RED_SHIFT, GREEN_SHIFT and CHANNEL_MASK, and turns
	 * alpha (0 to 1) into 0 to OPAQUE.
	 * WHY: Ripples and glows carry their own colour and fade, so they need a colour with a changing alpha.
	 * PRE: alpha is clamped to 0..1.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	private static Color colour(int rgb, double alpha)
	{
		return new Color((rgb >> RED_SHIFT) & CHANNEL_MASK, (rgb >> GREEN_SHIFT) & CHANNEL_MASK, rgb & CHANNEL_MASK,
			(int) Math.round(OPAQUE * Motion.clamp(alpha)));
	}

	/**
	 * WHAT: A particle's colour: its tint if it has one, or the kind's own colour, faded.
	 * FUNCTION: When p.rgb is Particles.NO_TINT it returns shade(base, fraction). Otherwise it uses the tint, with the
	 * same most-solid opacity as base, through colour().
	 * WHY: Poison bubbles, venom drips and burn embers are the same shapes as the skilling ones, just coloured. This
	 * keeps one drawing for each shape.
	 * PRE: fraction is 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	private static Color tinted(Color base, Particles.Particle p, double fraction)
	{
		if (p.rgb == Particles.NO_TINT)
		{
			return shade(base, fraction);
		}
		return colour(p.rgb, base.getAlpha() / OPAQUE * fraction);
	}

	/**
	 * WHAT: A circle around (x, y) with radius r, as a shape to fill or outline.
	 * FUNCTION: An Ellipse2D whose box runs from r left and up of the centre to r right and down.
	 * WHY: Almost every particle is a circle; this keeps each drawing line to its size alone.
	 * PRE: r is 0 or more.
	 * POST: Nothing changes.
	 * RETURN: the circle
	 * THROWS: Nothing.
	 */
	private static Ellipse2D circle(double x, double y, double r)
	{
		return new Ellipse2D.Double(x - r, y - r, r + r, r + r);
	}

	/**
	 * WHAT: A soft round light: solid colour at the centre fading to clear at radius r.
	 * FUNCTION: Fills circle(x, y, r) with a RadialGradientPaint from centre to clear over CENTRE_TO_EDGE.
	 * WHY: Dust, smoke, embers and motes are all soft lights of different sizes and colours.
	 * PRE: Client thread, while rendering. r is more than 0.
	 * POST: The light is drawn; g's paint is left changed (guardedDraw() puts it back).
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void softLight(Graphics2D g, double x, double y, double r, Color centre)
	{
		Color clear = new Color(centre.getRed(), centre.getGreen(), centre.getBlue(), 0);
		g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, CENTRE_TO_EDGE, new Color[]{centre, clear}));
		g.fill(circle(x, y, r));
	}

	/**
	 * WHAT: How much a particle has swelled: 0 at birth, 1 halfway, 0 again at the end.
	 * FUNCTION: The first half of a sine wave over its life.
	 * WHY: Embers, motes, glints and glows breathe in and out once as they live.
	 * PRE: life is 0..1.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	static double swell(double life)
	{
		return Math.sin(Motion.clamp(life) * Math.PI);
	}

	/**
	 * WHAT: Draws one particle in the style of its kind.
	 * FUNCTION: It projects the particle to the screen and works out alpha, which fades in over FADE_IN and fades out
	 * from FADE_OUT_FROM. Then a switch on p.kind draws its shape: SPARK a short streak with a bright tip, DUST and
	 * SMOKE soft clouds that swell, DROPLET a dot, EMBER and MOTE breathing lights with bright cores, BUBBLE a ring
	 * with a shine, GLINT and STAR a four-point twinkle, RIPPLE a flat ring on the ground and GLOW a soft flash. Every
	 * size is a named constant above.
	 * WHY: Each kind has its own look so a burst of sparks looks nothing like a puff of smoke or a bubble.
	 * PRE: Client thread, while rendering.
	 * POST: The particle is drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing; guardedDraw() catches anything that goes wrong.
	 */
	private void drawParticle(Graphics2D g, Particles.Particle p)
	{
		Point at = project(p.x, p.y, p.z);
		if (at == null)
		{
			return;
		}
		double life = p.progress();
		float alpha = (float) (Math.min(1, life / FADE_IN)
			* (life > FADE_OUT_FROM ? 1 - (life - FADE_OUT_FROM) / (1 - FADE_OUT_FROM) : 1));
		int x = at.getX();
		int y = at.getY();
		switch (p.kind)
		{
			case SPARK:
			{
				Point tail = project(p.x - p.vx * SPARK_TAIL_SECONDS, p.y - p.vy * SPARK_TAIL_SECONDS, p.z - p.vz * SPARK_TAIL_SECONDS);
				g.setStroke(new BasicStroke(p.size, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.setColor(tinted(SPARK_TRAIL_COLOUR, p, alpha));
				if (tail != null)
				{
					g.draw(new Line2D.Double(tail.getX(), tail.getY(), x, y));
				}
				g.setColor(shade(SPARK_HEAD_COLOUR, alpha));
				g.fill(circle(x, y, SPARK_HEAD_RADIUS));
				break;
			}
			case DUST:
				softLight(g, x, y, p.size * (DUST_START + DUST_GROWTH * life), tinted(DUST_COLOUR, p, alpha));
				break;
			case SMOKE:
				softLight(g, x, y, p.size * (SMOKE_START + SMOKE_GROWTH * life), tinted(SMOKE_COLOUR, p, alpha));
				break;
			case DROPLET:
				g.setColor(tinted(DROPLET_COLOUR, p, alpha));
				g.fill(circle(x, y, DROPLET_RADIUS));
				break;
			case EMBER:
			{
				double pulse = swell(life);
				softLight(g, x, y, EMBER_GLOW_RADIUS, tinted(EMBER_GLOW_COLOUR, p, pulse));
				g.setColor(shade(EMBER_CORE_COLOUR, pulse));
				g.fill(circle(x, y, EMBER_CORE_RADIUS));
				break;
			}
			case BUBBLE:
				g.setStroke(new BasicStroke(BUBBLE_LINE));
				g.setColor(tinted(BUBBLE_COLOUR, p, alpha));
				g.draw(circle(x, y, p.size));
				g.setColor(shade(BUBBLE_SHINE_COLOUR, alpha));
				g.fill(new Ellipse2D.Double(x - p.size * BUBBLE_SHINE_LEFT, y - p.size * BUBBLE_SHINE_UP,
					BUBBLE_SHINE_PIXELS, BUBBLE_SHINE_PIXELS));
				break;
			case GLINT:
			case STAR:
			{
				// A four-point twinkle that grows and shrinks.
				double arm = GLINT_MIN_ARM + p.size * swell(life);
				g.setStroke(new BasicStroke(GLINT_LINE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.setColor(tinted(GLINT_COLOUR, p, alpha));
				g.draw(new Line2D.Double(x - arm, y, x + arm, y));
				g.draw(new Line2D.Double(x, y - arm, x, y + arm));
				break;
			}
			case MOTE:
			{
				// A soft halo with a bright core, breathing as it rises.
				double glow = swell(life);
				softLight(g, x, y, MOTE_GLOW_RADIUS, tinted(MOTE_GLOW_COLOUR, p, glow));
				g.setColor(shade(MOTE_CORE_COLOUR, glow));
				g.fill(circle(x, y, MOTE_CORE_RADIUS));
				break;
			}
			case RIPPLE:
			{
				if (!particles.rings)
				{
					// Ground rings was turned off: rings already spreading disappear at once.
					break;
				}
				// A flat ring on the ground, sized by projecting its edge.
				double r = p.size * (RIPPLE_START + (1 - RIPPLE_START) * Motion.easeOut(life));
				Point edge = project(p.x + r, p.y, p.z);
				if (edge != null)
				{
					double rx = Math.max(RIPPLE_MIN_RADIUS, Math.hypot(edge.getX() - x, edge.getY() - y));
					double ry = rx * RIPPLE_FLATNESS;
					g.setStroke(new BasicStroke(RIPPLE_LINE));
					g.setColor(colour(p.rgb, RIPPLE_ALPHA * (1 - life)));
					g.draw(new Ellipse2D.Double(x - rx, y - ry, rx + rx, ry + ry));
				}
				break;
			}
			case GLOW:
			{
				// A flash of light: swells and fades.
				double k = swell(life);
				Point edge = project(p.x + p.size, p.y, p.z);
				double r = edge == null ? p.size * GLOW_OFFSCREEN_PART
					: Math.max(GLOW_MIN_RADIUS, Math.hypot(edge.getX() - x, edge.getY() - y)) * (GLOW_START + (1 - GLOW_START) * k);
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, GLOW_STOPS,
					new Color[]{colour(p.rgb, GLOW_CORE_ALPHA * k), colour(p.rgb, GLOW_MIDDLE_ALPHA * k), colour(p.rgb, 0)}));
				g.fill(circle(x, y, r));
				break;
			}
			default:
				// A kind with no drawing yet: draw nothing rather than guess.
				break;
		}
	}

	/**
	 * WHAT: How high a pop is above its start, part way through its life, in local units.
	 * FUNCTION: Rise eases up to POP_RISE with Motion.smooth(). Arc climbs to ARC_UP and falls, ending ARC_DROP lower
	 * than that climb: ARC_PEAK_SCALE * ARC_UP * age * (1 - age) - ARC_DROP * age * age.
	 * WHY: The two pop styles move differently; keeping the maths here, static, lets tests check it.
	 * PRE: age is 0..1. style isn't null.
	 * POST: Nothing changes.
	 * RETURN: the height
	 * THROWS: Nothing.
	 */
	static double popRise(ImmersiveHitsplatsConfig.PopStyle style, double age)
	{
		if (style == ImmersiveHitsplatsConfig.PopStyle.ARC)
		{
			return ARC_PEAK_SCALE * ARC_UP * age * (1 - age) - ARC_DROP * age * age;
		}
		return Motion.smooth(age) * POP_RISE;
	}

	/**
	 * WHAT: How far a pop has drifted sideways, in pixels.
	 * FUNCTION: Rise pops don't drift. Arc pops ease out to ARC_SIDE_PIXELS on their side: fast at first, then slowing.
	 * WHY: Drifting off to the side is what makes Arc numbers feel like they fly.
	 * PRE: age is 0..1. side is 1 or -1.
	 * POST: Nothing changes.
	 * RETURN: the offset in pixels
	 * THROWS: Nothing.
	 */
	static double popDrift(ImmersiveHitsplatsConfig.PopStyle style, double age, int side)
	{
		if (style != ImmersiveHitsplatsConfig.PopStyle.ARC)
		{
			return 0;
		}
		double t = Motion.clamp(age);
		return side * ARC_SIDE_PIXELS * (1 - (1 - t) * (1 - t));
	}

	/**
	 * WHAT: How big a pop is drawn, part way through its life.
	 * FUNCTION: A MAX pop punches in at CRIT_PUNCH and settles to CRIT_SIZE over CRIT_PUNCH_PART. A normal pop bounces
	 * in from BOUNCE_START, overshoots a little and settles to 1 by BOUNCE_PART.
	 * WHY: The punch is what makes a MAX read like a critical hit.
	 * PRE: age is 0..1.
	 * POST: Nothing changes.
	 * RETURN: the scale, 1 being normal
	 * THROWS: Nothing.
	 */
	static double popScale(boolean crit, double age)
	{
		if (crit)
		{
			return age < CRIT_PUNCH_PART
				? CRIT_PUNCH + (CRIT_SIZE - CRIT_PUNCH) * Motion.smooth(age / CRIT_PUNCH_PART) : CRIT_SIZE;
		}
		if (age >= BOUNCE_PART)
		{
			return 1;
		}
		return BOUNCE_START + BOUNCE_GROW * Motion.smooth(age / BOUNCE_PART)
			- BOUNCE_SETTLE * Motion.smooth((age - BOUNCE_SETTLE_FROM) / BOUNCE_SETTLE_PART);
	}

	/**
	 * WHAT: How far a MAX pop is shaken sideways, in pixels.
	 * FUNCTION: A sine wave CRIT_SHAKE_PIXELS wide at CRIT_SHAKE_SPEED, fading to nothing by CRIT_SHAKE_PART. Normal
	 * pops don't shake.
	 * WHY: A short shake sells the impact; it stops quickly so the text is easy to read.
	 * PRE: age is 0..1.
	 * POST: Nothing changes.
	 * RETURN: the offset in pixels
	 * THROWS: Nothing.
	 */
	static double popShake(boolean crit, double age)
	{
		if (!crit || age >= CRIT_SHAKE_PART)
		{
			return 0;
		}
		return CRIT_SHAKE_PIXELS * Math.sin(age * CRIT_SHAKE_SPEED) * (1 - age / CRIT_SHAKE_PART);
	}

	/**
	 * WHAT: How see-through a pop is, part way through its life.
	 * FUNCTION: It fades in over POP_FADE_IN, holds, then fades out smoothly from POP_FADE_OUT_FROM, clamped to 0..1.
	 * WHY: Pops appear and leave gently instead of popping in and out.
	 * PRE: age is 0..1.
	 * POST: Nothing changes.
	 * RETURN: the alpha, 0 to 1
	 * THROWS: Nothing.
	 */
	static float popAlpha(double age)
	{
		double a = age < POP_FADE_IN ? age / POP_FADE_IN
			: 1 - Motion.smooth((age - POP_FADE_OUT_FROM) / (1 - POP_FADE_OUT_FROM));
		return (float) Motion.clamp(a);
	}

	/**
	 * WHAT: Draws one pop, moving and fading.
	 * FUNCTION: popRise() and popDrift() place it for its style, popScale() and popShake() size and shake it (MAX pops
	 * punch in and shake), and popAlpha() fades it. Its row and its lift move it up. The text is drawn centred, in the
	 * pop's colour with a black shadow.
	 * WHY: Pops say what just happened at a glance, like "+10 HP", "+7 Prayer" or "MAX".
	 * PRE: Client thread, while rendering. age is 0..1 through the pop's life.
	 * POST: The pop is drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drawPop(Graphics2D g, Pop pop, double age)
	{
		Point at = project(pop.x, pop.y, pop.z + popRise(pop.style, age));
		if (at == null)
		{
			return;
		}
		double scale = popScale(pop.crit, age);
		double dx = popDrift(pop.style, age, pop.side) + popShake(pop.crit, age);
		Composite old = g.getComposite();
		AffineTransform t = g.getTransform();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, popAlpha(age)));
		g.translate(at.getX() + dx, at.getY() - pop.lane * LANE_PIXELS - pop.lift);
		g.scale(scale, scale);
		g.setFont(FontManager.getRunescapeBoldFont());
		int textX = -g.getFontMetrics().stringWidth(pop.text) / HALVES;
		g.setColor(Color.BLACK);
		g.drawString(pop.text, textX + SHADOW_OFFSET, TEXT_BASELINE + SHADOW_OFFSET);
		g.setColor(colour(pop.rgb, 1));
		g.drawString(pop.text, textX, TEXT_BASELINE);
		g.setTransform(t);
		g.setComposite(old);
	}
}
