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

import com.immersivehitsplats.kit.core.Motion;
import com.immersivehitsplats.kit.paint.Colours;
import com.immersivehitsplats.kit.paint.Fades;
import com.immersivehitsplats.kit.paint.HdPainter;
import com.immersivehitsplats.kit.paint.ParticlePainter;
import com.immersivehitsplats.kit.paint.Ramp;
import com.immersivehitsplats.kit.particles.Particle;
import java.awt.Graphics2D;

/**
 * WHAT: How each HD kind is drawn.
 * FUNCTION: ring() draws a ring on the ground, and air() draws every other kind at its screen spot. Sizes in pixels are
 * scaled by the painter's scaleAt(), so they follow the camera's zoom.
 * WHY: The approved demo's drawing, number for number.
 * PRE: Client thread, while rendering.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 */
final class HdDraw
{
	/** How far back a spark's trail reaches in seconds. */
	static final double SPARK_TAIL = 0.05;
	/** How thick a spark's trail is when its look doesn't say, in pixels at a scale of 1. */
	static final double SPARK_LINE = 1.4;
	/** How much of its life an ember takes to fade in. */
	static final double EMBER_FADE_IN = 0.1;
	/** Where in its life an ember starts to fade out. */
	static final double EMBER_FADE_OUT_FROM = 0.5;
	/** An ember's strength at the bottom of its flicker. */
	static final double EMBER_FLICKER_BASE = 0.55;
	/** How much an ember's flicker adds at its top. */
	static final double EMBER_FLICKER_SWING = 0.45;
	/** How thick an ember's trail is, in pixels at a scale of 1. */
	static final double EMBER_TRAIL_WIDTH = 1.1;
	/** How strong an ember's trail is, as a share of the ember. */
	static final double EMBER_TRAIL_ALPHA = 0.55;
	/** The smallest radius a puff is drawn at, in pixels. */
	static final double MIN_PUFF_RADIUS = 2;
	/** How far left of a puff's middle its lit top sits, as a share of its radius. */
	static final double LIT_TOP_LEFT = 0.18;
	/** How far above a puff's middle its lit top sits, as a share of its radius. */
	static final double LIT_TOP_UP = 0.26;
	/** The radius of a puff's lit top, as a share of its radius. */
	static final double LIT_TOP_SIZE = 0.62;
	/** How strong a lit top is, as a share of the puff. */
	static final double LIT_TOP_ALPHA = 0.5;
	/** How much white is mixed into a lit top. */
	static final double LIT_TOP_SHINE = 0.22;
	/** The colours a flame passes through as it rises. */
	static final Ramp FLAME_RAMP = new Ramp(0xFFF1B8).then(0.28, 0xFFB444).then(0.65, 0xF0621C).then(1, 0x8E2210);
	/** How much of its life a flame takes to fade in. */
	static final double FLAME_FADE_IN = 0.12;
	/** Where in its life a flame starts to fade out. */
	static final double FLAME_FADE_OUT_FROM = 0.5;
	/** The smallest size a flame is drawn at, in pixels. */
	static final double FLAME_MIN_SIZE = 1.5;
	/** The size a flame shrinks to by the end of its life, in local units. */
	static final double FLAME_END_SIZE = 3;
	/** The speed along x that leans a flame by a full share of its height, in local units per second. */
	static final double FLAME_LEAN_SPEED = 300;
	/** The furthest a flame leans, as a share of its height. */
	static final double FLAME_MAX_LEAN = 0.35;
	/** A flame's half-width at birth, as a share of its size. */
	static final double FLAME_HALF = 0.55;
	/** How much a flame's half-width narrows over its life, as a share of its size. */
	static final double FLAME_HALF_SHRINK = 0.2;
	/** A flame's height at birth, as a multiple of its size. */
	static final double FLAME_HEIGHT = 2.6;
	/** How much a flame's height grows over its life, as a multiple of its size. */
	static final double FLAME_HEIGHT_GROWTH = 1.1;
	/** How far up a flame its glow sits, as a share of its height. */
	static final double FLAME_GLOW_LIFT = 0.35;
	/** The half-width of a flame's glow, as a multiple of its size. */
	static final double FLAME_GLOW_WIDTH = 1.9;
	/** The half-height of a flame's glow, as a multiple of its height. */
	static final double FLAME_GLOW_HEIGHT = 1.1;
	/** How strong a flame's glow is, as a share of the flame. */
	static final double FLAME_GLOW_ALPHA = 0.12;
	/** How strong a flame's body is, as a share of its strength. */
	static final double FLAME_BODY_ALPHA = 0.85;
	/** The colour of a flame's hot core. */
	static final int FLAME_CORE_RGB = 0xFFF3C8;
	/** Until this share of its life a flame shows its hot core. */
	static final double FLAME_CORE_UNTIL = 0.6;
	/** How far below a flame's base its core sits, as a share of its half-width. */
	static final double FLAME_CORE_DROP = 0.15;
	/** The half-width of a flame's core, as a share of the flame's. */
	static final double FLAME_CORE_HALF = 0.5;
	/** The height of a flame's core, as a share of the flame's. */
	static final double FLAME_CORE_HEIGHT = 0.55;
	/** How strong a flame's core is at birth, as a share of the flame. */
	static final double FLAME_CORE_ALPHA = 0.75;
	/** A speck's radius, as a share of its size. */
	static final double SPECK_SHARE = 0.55;
	/** How strong dust is. */
	static final double DUST_ALPHA = 0.85;
	/** How much of its life dust takes to fade in. */
	static final double DUST_FADE_IN = 0.05;
	/** Where in its life dust starts to fade out. */
	static final double DUST_FADE_OUT_FROM = 0.6;
	/** How thick a ground ring is when its look doesn't say, in pixels. */
	static final double RING_LINE = 1.5;
	/** How steeply rings fade: their strength is (1 - age) to this power. */
	static final double RING_FADE_POWER = 1.3;
	/** The radius of a thick ring's inner echo, as a share of the ring. */
	static final double RING_ECHO_SIZE = 0.95;
	/** How strong a thick ring's inner echo is, as a share of the ring. */
	static final double RING_ECHO_ALPHA = 0.35;
	/**
	 * How many steps a ramp's colour moves through over a life. The baked-picture cache keeps one picture per colour,
	 * so a smooth ramp would bake a new one nearly every frame; at this many steps the change is too quick to see.
	 */
	static final int RAMP_STEPS = 16;

	private final HdPainter painter;

	/** Sets up the drawing with the painter that does it. */
	HdDraw(HdPainter painter)
	{
		this.painter = painter;
	}

	/**
	 * WHAT: Draws one particle's air pass, at its screen spot.
	 * FUNCTION: Picks it by kind.
	 * WHY: HdEffects.draw().
	 * PRE: Client thread, while rendering; (x, y) is its screen spot.
	 * POST: It may be drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	void air(Graphics2D g, Particle<HdKind> p, double x, double y)
	{
		HdLook look = HdEffects.look(p);
		switch (p.kind)
		{
			case SPARK:
				spark(g, p, look, x, y);
				break;
			case EMBER:
				ember(g, p, look, x, y);
				break;
			case SMOKE:
				smoke(g, p, look, x, y);
				break;
			case FLAME:
				flame(g, p, look, x, y);
				break;
			case DUST:
				painter.dot(g, x, y, p.size * scale(p, x, y) * SPECK_SHARE, p.rgb,
					DUST_ALPHA * Fades.fade(p.progress(), DUST_FADE_IN, DUST_FADE_OUT_FROM));
				break;
			case GLINT:
				painter.star(g, x, y, p.size * scale(p, x, y), Fades.swell(p.progress()) * look.alpha, p.rgb,
					p.angle);
				break;
			default:
				break;
		}
	}

	/**
	 * WHAT: A spark: a two-layer trail and a light, both cooling along its ramp.
	 * FUNCTION: Its strength is 1 minus its age cubed, so it stays bright, then dies quickly.
	 * WHY: Hot sparks go from white to their colour as they cool.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void spark(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double u = p.progress();
		int colour = look.ramp != null ? stepped(look.ramp, u) : p.rgb;
		double strength = 1 - u * u * u;
		double line = look.line > 0 ? look.line : SPARK_LINE;
		painter.trail(g, p, x, y, SPARK_TAIL, line * k, colour, strength);
		painter.light(g, x, y, p.size * k, colour, strength);
	}

	/**
	 * WHAT: An ember: a flickering light on a faint curving trail.
	 * FUNCTION: Fades in and out, flickering at its own rate, and draws its path as a ribbon.
	 * WHY: Embers drift up from a burn splat.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void ember(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double k = scale(p, x, y);
		double strength = Fades.fade(p.progress(), EMBER_FADE_IN, EMBER_FADE_OUT_FROM)
			* (EMBER_FLICKER_BASE + EMBER_FLICKER_SWING * Math.sin(p.age * look.flicker + p.phase));
		painter.pathRibbon(g, p.path, x, y, EMBER_TRAIL_WIDTH * k, p.rgb, strength * EMBER_TRAIL_ALPHA);
		painter.light(g, x, y, p.size * k, p.rgb, strength);
	}

	/**
	 * WHAT: A puff of smoke with a lit top.
	 * FUNCTION: Its radius grows from its start to its end radius (eased out), measured in the world, and is at least
	 * MIN_PUFF_RADIUS. It fades in and out as its look says. The lit top is a smaller, paler puff up and to the left.
	 * WHY: Smoke that reads as round and lit, not flat.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void smoke(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		double strength = look.alpha * Fades.fade(u, look.fadeIn, look.fadeOutFrom);
		double units = Motion.lerp(look.startRadius, look.endRadius, Motion.easeOut(u));
		double r = Math.max(MIN_PUFF_RADIUS, painter.pixels(p.x, p.y, p.z, x, y, units));
		painter.soft(g, x, y, r, p.rgb, strength);
		painter.soft(g, x - r * LIT_TOP_LEFT, y - r * LIT_TOP_UP, r * LIT_TOP_SIZE,
			Colours.blend(p.rgb, Colours.WHITE_RGB, LIT_TOP_SHINE), strength * LIT_TOP_ALPHA);
	}

	/**
	 * WHAT: A tongue of flame, with a tall soft glow and a hot core.
	 * FUNCTION: Its colour follows FLAME_RAMP. It shrinks toward FLAME_END_SIZE as it rises (eased in), narrows and
	 * grows taller, and leans with its sideways speed. The core shows for the first FLAME_CORE_UNTIL of its life.
	 * WHY: Small licks of fire round a burn splat.
	 * PRE: As air().
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void flame(Graphics2D g, Particle<HdKind> p, HdLook look, double x, double y)
	{
		double u = p.progress();
		int colour = stepped(FLAME_RAMP, u);
		double strength = Fades.fade(u, FLAME_FADE_IN, FLAME_FADE_OUT_FROM);
		double units = Motion.lerp(look.startRadius, FLAME_END_SIZE, u * u);
		double r = Math.max(FLAME_MIN_SIZE, painter.pixels(p.x, p.y, p.z, x, y, units));
		double lean = Math.max(-FLAME_MAX_LEAN, Math.min(FLAME_MAX_LEAN, p.vx / FLAME_LEAN_SPEED));
		double half = r * (FLAME_HALF - FLAME_HALF_SHRINK * u);
		double height = r * (FLAME_HEIGHT + FLAME_HEIGHT_GROWTH * u);
		painter.stretched(g, x, y - height * FLAME_GLOW_LIFT, r * FLAME_GLOW_WIDTH, height * FLAME_GLOW_HEIGHT,
			lean, colour, strength * FLAME_GLOW_ALPHA);
		painter.tongue(g, x, y, half, height, lean, colour, strength * FLAME_BODY_ALPHA);
		if (u < FLAME_CORE_UNTIL)
		{
			painter.tongue(g, x, y + half * FLAME_CORE_DROP, half * FLAME_CORE_HALF, height * FLAME_CORE_HEIGHT, lean,
				FLAME_CORE_RGB, strength * FLAME_CORE_ALPHA * (1 - u / FLAME_CORE_UNTIL));
		}
	}

	/**
	 * WHAT: A ring on the ground, with an inner echo when it's thick.
	 * FUNCTION: Its radius grows from its start to its end radius (eased out); it fades as (1 - age) to
	 * RING_FADE_POWER. A ring with a line over 1 pixel gets an echo just inside it.
	 * WHY: The ring of a max hit, and the ripple of a venom drip.
	 * PRE: Client thread, while rendering.
	 * POST: Drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void ring(Graphics2D g, Particle<HdKind> p)
	{
		HdLook look = HdEffects.look(p);
		double u = p.progress();
		double r = Motion.lerp(look.startRadius, look.endRadius, Motion.easeOut(u));
		double strength = look.alpha * Math.pow(1 - u, RING_FADE_POWER);
		double line = look.line > 0 ? look.line : RING_LINE;
		ParticlePainter base = painter.getBase();
		if (base.groundRing(g, p.x, p.y, p.z, r, (float) line, p.rgb, strength) && line > 1)
		{
			base.groundRing(g, p.x, p.y, p.z, r * RING_ECHO_SIZE, (float) line, p.rgb, strength * RING_ECHO_ALPHA);
		}
	}

	/**
	 * WHAT: A ramp's colour at a point in a life, moved on in RAMP_STEPS steps rather than smoothly.
	 * FUNCTION: Rounds u down to the nearest step (a step of 1 at the end) and asks the ramp for that colour.
	 * WHY: Sparks and flames draw baked pictures in their ramp colour; stepping keeps the pictures needed
	 * to a few dozen, so several effects at once don't push each other out of the cache.
	 * PRE: ramp isn't null.
	 * POST: Nothing changes.
	 * RETURN: the colour, 0xRRGGBB
	 * THROWS: Nothing.
	 */
	private static int stepped(Ramp ramp, double u)
	{
		return ramp.at(Math.floor(u * RAMP_STEPS) / RAMP_STEPS);
	}

	/**
	 * WHAT: The zoom scale at a particle's spot.
	 * FUNCTION: The HD painter's scaleAt().
	 * WHY: Every size drawn in pixels follows the camera.
	 * PRE: (x, y) is its screen spot.
	 * POST: Nothing changes.
	 * RETURN: the scale
	 * THROWS: Nothing.
	 */
	private double scale(Particle<HdKind> p, double x, double y)
	{
		return painter.scaleAt(p.x, p.y, p.z, x, y);
	}
}
