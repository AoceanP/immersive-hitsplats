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
package com.immersivehitsplats.kit.paint;

import com.immersivehitsplats.kit.core.Checks;
import com.immersivehitsplats.kit.particles.Particle;
import com.immersivehitsplats.kit.particles.PathMemory;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/**
 * WHAT: The HD painter: the finer drawing pieces the HD effects are built from, on top of the shared painter.
 * FUNCTION: Wraps a ParticlePainter (its lights, puffs, dots, trails and ground shapes) and adds: two-layer trails,
 * ribbons that follow a particle's real path, turning star glints with tapered arms, stretched glows, flame
 * tongues, glows lying flat on the ground, and a size for any spot that follows the camera's zoom.
 * WHY: The HD effects need curves, tapers and layers the plain pieces don't have.
 * PRE: Client thread, while rendering. Unless a method says otherwise, g is in plain screen pixels (no scaling).
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
public final class HdPainter
{
	/** How much longer the wide outer layer of a two-layer trail reaches back, as a multiple of the core's. */
	public static final double OUTER_TRAIL_REACH = 1.3;
	/** How much wider the outer layer of a two-layer trail is, as a multiple of the core's line. */
	public static final double OUTER_TRAIL_WIDTH = 3;
	/** How strong the outer layer of a two-layer trail is, as a share of the core's strength. */
	public static final double OUTER_TRAIL_ALPHA = 0.3;
	/** The thinnest a ribbon gets at its tail, in pixels. */
	public static final double RIBBON_MIN_WIDTH = 0.4;
	/** A ribbon's width at its tail, as a share of its width at the head (it widens evenly from there). */
	public static final double RIBBON_TAIL_SHARE = 0.25;
	/** How much wider the faint outer layer of a trace is, as a multiple of its core. */
	public static final double TRACE_GLOW_WIDTH = 3;
	/** How strong the faint outer layer of a trace is, as a share of its core. */
	public static final double TRACE_GLOW_ALPHA = 0.18;
	/** A star's halo radius, as a multiple of its arm's length. */
	public static final double STAR_HALO = 1.5;
	/** How strong a star's halo is, as a share of its shine. */
	public static final double STAR_HALO_ALPHA = 0.38;
	/** How wide a star's arm is where it meets the middle, as a share of the arm's length. */
	public static final double STAR_WAIST = 0.11;
	/** The narrowest a star's arm is at the middle, in pixels, so a small star still shows. */
	public static final double STAR_MIN_WAIST = 0.55;
	/** How long a star's diagonal arms are, as a share of its straight arms. */
	public static final double STAR_DIAGONAL = 0.45;
	/** How wide a diagonal arm is at the middle, as a share of its length. */
	public static final double STAR_DIAGONAL_WAIST = 0.08;
	/** The narrowest a diagonal arm is at the middle, in pixels. */
	public static final double STAR_DIAGONAL_MIN_WAIST = 0.45;
	/** How strong a star's diagonal arms are, as a share of its shine. */
	public static final double STAR_DIAGONAL_ALPHA = 0.8;
	/** The radius of a star's white heart at size 0, in pixels. */
	public static final double STAR_HEART = 0.7;
	/** How much a star's white heart grows with its size, per pixel of size. */
	public static final double STAR_HEART_GROWTH = 0.05;
	/** The turn between a star's straight arms and its diagonal ones, in radians. */
	public static final double EIGHTH_TURN = Math.PI / 4;
	/** How far out a flame's sides bulge, as a multiple of its half-width, at the curve's control point. */
	public static final double TONGUE_BULGE = 1.15;
	/** How much of the tip's lean the bulge follows. */
	public static final double TONGUE_LEAN_SHARE = 0.3;
	/** How far up a flame its sides bulge, as a share of its height. */
	public static final double TONGUE_BULGE_HEIGHT = 0.4;
	/** How far below its base a flame's round bottom reaches, as a share of its half-width. */
	public static final double TONGUE_BOTTOM = 0.95;
	/** Where a flame's strength begins to drop off, as a share of the way from its bottom to its tip. */
	public static final float TONGUE_BODY_STOP = 0.6f;
	/** How strong a flame is at TONGUE_BODY_STOP, as a share of its strength. */
	public static final double TONGUE_BODY_ALPHA = 0.85;
	/** How strong a flame is at its tip, as a share of its strength. */
	public static final double TONGUE_TIP_ALPHA = 0.1;
	/** How many colour stops each gradient in this painter has: a start, a middle and an end. */
	private static final int GRADIENT_STOPS = 3;
	/** The shared painter. */
	private final ParticlePainter base;
	/** Turns world spots into screen spots. */
	private final Projector projector;
	/** The baked soft and lit pictures. */
	private final Glow glow;
	/** Screen x of each spot of the path being drawn: kept between calls so drawing makes no garbage. */
	private final double[] pathXs = new double[PathMemory.MAX_SPOTS + 1];
	/** One ribbon segment, reused for every segment drawn (client thread only). */
	private final Line2D.Double segment = new Line2D.Double();
	/** Screen y of each spot of the path being drawn. */
	private final double[] pathYs = new double[PathMemory.MAX_SPOTS + 1];
	/** Across the ground, the x of the direction that points right on the screen. */
	private double sideX = 1;
	/** Across the ground, the y of the direction that points right on the screen. */
	private double sideY;

	/**
	 * WHAT: An HD painter sharing a Glow with others.
	 * FUNCTION: Keeps both and makes a ParticlePainter on them for the plain pieces.
	 * WHY: The shows on land and on boats share one cache of pictures.
	 * PRE: Neither is null.
	 * POST: The painter is ready.
	 * RETURN: Not applicable.
	 * THROWS: NullPointerException if either is null.
	 */
	public HdPainter(Projector projector, Glow glow)
	{
		this.projector = Checks.notNull(projector, "projector");
		this.glow = Checks.notNull(glow, "glow");
		base = new ParticlePainter(projector, glow);
	}

	/**
	 * WHAT: The shared painter this one draws its plain pieces with.
	 * FUNCTION: Returns it.
	 * WHY: The effects use its puffs, rings and ground shapes as they are.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the ParticlePainter
	 * THROWS: Nothing.
	 */
	public ParticlePainter getBase()
	{
		return base;
	}

	/**
	 * WHAT: Tells the painter which way is right on the screen, across the ground.
	 * FUNCTION: Keeps the direction, made a unit length; a zero or broken direction is ignored.
	 * WHY: scaleAt() and pixels() measure across the view, so sizes stay steady as the camera turns.
	 * PRE: Client thread, once a frame before drawing. (x, y) is the direction across the ground, in local units,
	 * that points right on the screen.
	 * POST: The direction is kept.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void setCameraSide(double x, double y)
	{
		double length = Math.hypot(x, y);
		if (!(length > 0) || Double.isInfinite(length))
		{
			return;
		}
		sideX = x / length;
		sideY = y / length;
	}

	/**
	 * WHAT: The x of the direction that points right on the screen, across the ground.
	 * FUNCTION: Returns it.
	 * WHY: The effects place their pieces to the right and left of a number along it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a number from -1 to 1
	 * THROWS: Nothing.
	 */
	public double getSideX()
	{
		return sideX;
	}

	/**
	 * WHAT: The y of the direction that points right on the screen, across the ground.
	 * FUNCTION: Returns it.
	 * WHY: As getSideX().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: a number from -1 to 1
	 * THROWS: Nothing.
	 */
	public double getSideY()
	{
		return sideY;
	}

	/**
	 * WHAT: How much to scale a shape drawn in pixels at a spot, so it keeps its size in the world.
	 * FUNCTION: ParticlePainter.lensScale() of the pixels one local unit covers there, measured sideways to the
	 * camera. 1 if that can't be measured.
	 * WHY: A glint near the camera is drawn bigger than one far off, and all of them grow as the camera zooms in.
	 * PRE: (screenX, screenY) is where (x, y, z) is on screen.
	 * POST: Nothing changes.
	 * RETURN: the scale, ParticlePainter.LENS_MIN to ParticlePainter.LENS_MAX
	 * THROWS: Nothing.
	 */
	public double scaleAt(double x, double y, double z, double screenX, double screenY)
	{
		return ParticlePainter.lensScale(base.pixelsPerUnit(x, y, z, screenX, screenY, sideX, sideY));
	}

	/**
	 * WHAT: How many pixels a length in the world covers at a spot.
	 * FUNCTION: The pixels one local unit covers there, measured sideways to the camera, times units.
	 * WHY: Smoke and flames are sized in the world, and must not change size as the camera turns.
	 * PRE: (screenX, screenY) is where (x, y, z) is on screen.
	 * POST: Nothing changes.
	 * RETURN: the length in pixels, or 0 if it can't be measured
	 * THROWS: Nothing.
	 */
	public double pixels(double x, double y, double z, double screenX, double screenY, double units)
	{
		return units * base.pixelsPerUnit(x, y, z, screenX, screenY, sideX, sideY);
	}

	/**
	 * WHAT: Where a spot in the world is on the screen.
	 * FUNCTION: Asks the Projector.
	 * WHY: The effects project spots of their own, such as the far end of a ray or a face's corners.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the screen spot, or null when it's off screen or behind the camera
	 * THROWS: Nothing of its own.
	 */
	public Point2D project(double x, double y, double z)
	{
		return projector.project(x, y, z);
	}

	/**
	 * WHAT: A glowing light at a spot, white-hot at its heart.
	 * FUNCTION: The shared painter's light().
	 * WHY: Sparks and embers.
	 * PRE: r in pixels; alpha 0 to 1.
	 * POST: The light is drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void light(Graphics2D g, double x, double y, double r, int rgb, double alpha)
	{
		base.light(g, x, y, r, rgb, alpha);
	}

	/**
	 * WHAT: A soft round puff at a spot.
	 * FUNCTION: The shared painter's soft().
	 * WHY: Smoke and soft halos.
	 * PRE: r in pixels; alpha 0 to 1.
	 * POST: The puff is drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void soft(Graphics2D g, double x, double y, double r, int rgb, double alpha)
	{
		base.soft(g, x, y, r, rgb, alpha);
	}

	/**
	 * WHAT: A solid round dot.
	 * FUNCTION: The shared painter's dot(), skipping a spot that isn't a real number.
	 * WHY: Specks, drops and the shine on them.
	 * PRE: r in pixels; alpha 0 to 1.
	 * POST: The dot is drawn; g's paint is as it was.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void dot(Graphics2D g, double x, double y, double r, int rgb, double alpha)
	{
		if (Double.isFinite(x + y))
		{
			base.dot(g, x, y, r, rgb, alpha);
		}
	}

	/**
	 * WHAT: A particle's trail in two layers: a wide faint one under a thin bright one.
	 * FUNCTION: First a trail OUTER_TRAIL_REACH times as long and OUTER_TRAIL_WIDTH times as wide at
	 * OUTER_TRAIL_ALPHA of the strength, then the core trail. Each is the shared painter's full
	 * trail() at ParticlePainter.TRAIL_ALPHA of the strength asked for.
	 * WHY: A single line reads as a scratch; a soft glow round a bright core reads as a hot spark in flight.
	 * PRE: (x, y) is where p is on screen; seconds is 0 or more; line in pixels; alpha 0 to 1.
	 * POST: The trail may be drawn; g's paint and stroke are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void trail(Graphics2D g, Particle<?> p, double x, double y, double seconds, double line, int rgb,
		double alpha)
	{
		double strength = alpha * ParticlePainter.TRAIL_ALPHA;
		base.trail(g, p, x, y, seconds * OUTER_TRAIL_REACH, (float) (line * OUTER_TRAIL_WIDTH), rgb,
			strength * OUTER_TRAIL_ALPHA);
		base.trail(g, p, x, y, seconds, (float) line, rgb, strength);
	}

	/**
	 * WHAT: A ribbon through points on the screen: thin and clear at the oldest, full and strong at the newest.
	 * FUNCTION: Draws each piece between two points with round ends; piece i of n - 1 (f = i / (n - 1)) has
	 * alpha times f squared and a width of width times (RIBBON_TAIL_SHARE + (1 - RIBBON_TAIL_SHARE) * f), at least
	 * RIBBON_MIN_WIDTH. Skips points that aren't real numbers, and anything with fewer than two points.
	 * WHY: A trail that follows a real curved path, and tapers as it fades, reads as motion; a straight
	 * streak can't spiral.
	 * PRE: xs and ys hold at least count points, oldest first; width in pixels; alpha 0 to 1.
	 * POST: The ribbon is drawn; g's paint and stroke are as they were.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException if xs or ys is null.
	 */
	public void ribbon(Graphics2D g, double[] xs, double[] ys, int count, double width, int rgb, double alpha)
	{
		Checks.notNull(xs, "xs");
		Checks.notNull(ys, "ys");
		int n = Math.min(count, Math.min(xs.length, ys.length));
		if (n < 2 || !(alpha > 0) || !(width > 0))
		{
			return;
		}
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		double growth = 1 - RIBBON_TAIL_SHARE;
		for (int i = 1; i < n; i++)
		{
			if (!Double.isFinite(xs[i - 1] + ys[i - 1] + xs[i] + ys[i]))
			{
				continue;
			}
			double f = (double) i / (n - 1);
			float line = (float) Math.max(RIBBON_MIN_WIDTH, width * (RIBBON_TAIL_SHARE + growth * f));
			g.setStroke(new BasicStroke(line, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.setColor(Colours.colour(rgb, alpha * f * f));
			segment.setLine(xs[i - 1], ys[i - 1], xs[i], ys[i]);
			g.draw(segment);
		}
		g.setStroke(stroke);
		g.setPaint(paint);
	}

	/**
	 * WHAT: A ribbon along where a particle has been, ending at where it is now.
	 * FUNCTION: Projects each remembered spot (skipping any that don't project), adds (headX, headY) as the newest
	 * point, and draws ribbon() through them. Nothing is drawn without a memory.
	 * WHY: Embers leave a single curving line.
	 * PRE: path may be null; (headX, headY) is where the particle is on screen; width in pixels; alpha 0 to 1.
	 * POST: The ribbon may be drawn; g's paint and stroke are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void pathRibbon(Graphics2D g, PathMemory path, double headX, double headY, double width, int rgb,
		double alpha)
	{
		int n = projectPath(path, headX, headY);
		ribbon(g, pathXs, pathYs, n, width, rgb, alpha);
	}

	/**
	 * WHAT: A curving trail in two layers: a wide faint ribbon under the bright one.
	 * FUNCTION: Projects the path once, then draws ribbon() at TRACE_GLOW_WIDTH times the width and TRACE_GLOW_ALPHA
	 * of the strength, then at the width and strength asked for.
	 * WHY: The lights of a Prayer gain climb round you on glowing curves.
	 * PRE: As pathRibbon().
	 * POST: As pathRibbon().
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void trace(Graphics2D g, PathMemory path, double headX, double headY, double width, int rgb, double alpha)
	{
		int n = projectPath(path, headX, headY);
		ribbon(g, pathXs, pathYs, n, width * TRACE_GLOW_WIDTH, rgb, alpha * TRACE_GLOW_ALPHA);
		ribbon(g, pathXs, pathYs, n, width, rgb, alpha);
	}

	/**
	 * WHAT: A star glint with tapered arms that can turn: a four-pointed star, with a smaller turned star across it and
	 * a white heart.
	 * FUNCTION: The arms reach 1 + size * shine. A light halo STAR_HALO times the arm in radius sits behind. The arms
	 * are a filled eight-point outline (narrow STAR_WAIST at the middle, at least STAR_MIN_WAIST), turned by angle. The
	 * diagonal arms are STAR_DIAGONAL as long, an eighth of a turn round.
	 * WHY: Tapered turning arms read as a real catch of light, where crossed lines read as a plus sign.
	 * PRE: size in pixels; shine 0 to 1 (both its length and its strength); angle in radians, clockwise.
	 * Nothing is drawn for a shine of 0 or NaN, or a spot or size that isn't a real number.
	 * POST: The star is drawn; g's paint and transform are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void star(Graphics2D g, double x, double y, double size, double shine, int rgb, double angle)
	{
		if (!(shine > 0) || !Double.isFinite(x + y + size + angle))
		{
			return;
		}
		double strength = Math.min(1, shine);
		double arm = 1 + size * strength;
		glow.light(g, x, y, arm * STAR_HALO, rgb, strength * STAR_HALO_ALPHA);
		Paint paint = g.getPaint();
		AffineTransform before = g.getTransform();
		g.translate(x, y);
		g.rotate(angle);
		g.setColor(Colours.colour(rgb, strength));
		g.fill(spikes(arm, Math.max(STAR_MIN_WAIST, arm * STAR_WAIST)));
		double diagonal = arm * STAR_DIAGONAL;
		g.rotate(EIGHTH_TURN);
		g.setColor(Colours.colour(rgb, strength * STAR_DIAGONAL_ALPHA));
		g.fill(spikes(diagonal, Math.max(STAR_DIAGONAL_MIN_WAIST, diagonal * STAR_DIAGONAL_WAIST)));
		double heart = STAR_HEART + size * STAR_HEART_GROWTH;
		g.setColor(Colours.colour(Colours.WHITE_RGB, strength));
		g.fill(new Ellipse2D.Double(-heart, -heart, heart + heart, heart + heart));
		g.setTransform(before);
		g.setPaint(paint);
	}

	/**
	 * WHAT: A soft puff stretched into a turned oval.
	 * FUNCTION: Glow.stretched(), as a plain puff.
	 * WHY: A flame's glow.
	 * PRE: rx and ry are half-widths in pixels; angle in radians, clockwise; alpha 0 to 1.
	 * POST: The oval is drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void stretched(Graphics2D g, double x, double y, double rx, double ry, double angle, int rgb, double alpha)
	{
		glow.stretched(g, x, y, rx, ry, angle, rgb, alpha, false);
	}

	/**
	 * WHAT: A tongue of flame: round at the bottom, pointed at the tip, fading towards the tip.
	 * FUNCTION: A teardrop outline standing on (x, y): two curves bulge out to half either side and meet at the tip,
	 * height above and leaning sideways by lean times height; the bottom rounds off TONGUE_BOTTOM of half below. It's
	 * filled with a gradient from alpha at the bottom, through TONGUE_BODY_ALPHA of it at TONGUE_BODY_STOP, to
	 * TONGUE_TIP_ALPHA of it at the tip.
	 * WHY: A round blob reads as a light; a tapered, leaning tongue reads as fire.
	 * PRE: half and height in pixels, above 0; lean is a share of the height (-0.35 to 0.35);
	 * alpha 0 to 1.
	 * POST: The flame is drawn; g's paint and transform are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void tongue(Graphics2D g, double x, double y, double half, double height, double lean, int rgb,
		double alpha)
	{
		if (!(alpha > 0) || !(half > 0) || !(height > 0) || !Double.isFinite(x + y + half + height + lean))
		{
			return;
		}
		double tipX = lean * height;
		double bulgeX = half * TONGUE_BULGE;
		double bulgeLean = tipX * TONGUE_LEAN_SHARE;
		double bulgeY = -height * TONGUE_BULGE_HEIGHT;
		double bottom = half * TONGUE_BOTTOM;
		Path2D flame = new Path2D.Double();
		flame.moveTo(tipX, -height);
		flame.quadTo(bulgeX + bulgeLean, bulgeY, half, 0);
		flame.quadTo(half, bottom, 0, bottom);
		flame.quadTo(-half, bottom, -half, 0);
		flame.quadTo(-bulgeX + bulgeLean, bulgeY, tipX, -height);
		flame.closePath();
		float[] stops = new float[GRADIENT_STOPS];
		stops[1] = TONGUE_BODY_STOP;
		stops[2] = 1;
		Color[] colours = new Color[GRADIENT_STOPS];
		colours[0] = Colours.colour(rgb, alpha);
		colours[1] = Colours.colour(rgb, alpha * TONGUE_BODY_ALPHA);
		colours[2] = Colours.colour(rgb, alpha * TONGUE_TIP_ALPHA);
		Paint paint = g.getPaint();
		AffineTransform before = g.getTransform();
		g.translate(x, y);
		g.setPaint(new LinearGradientPaint(0, (float) half, (float) tipX, (float) -height, stops, colours));
		g.fill(flame);
		g.setTransform(before);
		g.setPaint(paint);
	}

	/**
	 * WHAT: A soft glow lying flat on the ground, tilting and squashing with the ground as the camera moves.
	 * FUNCTION: Projects the middle and the points radius along x and along y from it at height z, and hands them to
	 * Glow.onGround(). Skips it if any doesn't project.
	 * WHY: The light under you when you gain Prayer lies on the ground, so it must look like it does.
	 * PRE: radius in local units; alpha 0 to 1.
	 * POST: The glow may be drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void groundGlow(Graphics2D g, double x, double y, double z, double radius, int rgb, double alpha)
	{
		if (!(alpha > 0) || !(radius > 0))
		{
			return;
		}
		Point2D middle = projector.project(x, y, z);
		Point2D right = projector.project(x + radius, y, z);
		Point2D down = projector.project(x, y + radius, z);
		if (middle == null || right == null || down == null)
		{
			return;
		}
		glow.onGround(g, middle.getX(), middle.getY(), right.getX(), right.getY(), down.getX(), down.getY(), rgb,
			alpha);
	}

	/**
	 * WHAT: Projects a particle's path, plus its head, into the scratch lists.
	 * FUNCTION: Adds each remembered spot that projects, oldest first, then (headX, headY).
	 * WHY: pathRibbon() and trace() share it.
	 * PRE: Client thread. path may be null.
	 * POST: pathXs and pathYs hold the points.
	 * RETURN: how many points were added (1 when there's no memory)
	 * THROWS: Nothing.
	 */
	private int projectPath(PathMemory path, double headX, double headY)
	{
		int n = 0;
		if (path != null)
		{
			for (int i = 0; i < path.size(); i++)
			{
				Point2D spot = projector.project(path.x(i), path.y(i), path.z(i));
				if (spot != null)
				{
					pathXs[n] = spot.getX();
					pathYs[n] = spot.getY();
					n++;
				}
			}
		}
		pathXs[n] = headX;
		pathYs[n] = headY;
		return n + 1;
	}

	/**
	 * WHAT: A four-pointed star outline with arms of a length, narrowing to a waist at the middle.
	 * FUNCTION: Eight corners: each arm's tip, then a waist point between it and the next.
	 * WHY: star() fills two of them.
	 * PRE: arm and waist are above 0, in pixels.
	 * POST: Nothing changes.
	 * RETURN: a new outline centred on 0, 0
	 * THROWS: Nothing.
	 */
	private static Path2D spikes(double arm, double waist)
	{
		Path2D star = new Path2D.Double();
		star.moveTo(arm, 0);
		star.lineTo(waist, waist);
		star.lineTo(0, arm);
		star.lineTo(-waist, waist);
		star.lineTo(-arm, 0);
		star.lineTo(-waist, -waist);
		star.lineTo(0, -arm);
		star.lineTo(waist, -waist);
		star.closePath();
		return star;
	}
}
