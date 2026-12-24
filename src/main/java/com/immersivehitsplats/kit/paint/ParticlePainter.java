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
import com.immersivehitsplats.kit.particles.Particles;
import java.awt.BasicStroke;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/**
 * WHAT: The painter of the plain pieces every effect is built from.
 * FUNCTION: Holds a Glow (the baked soft and lit pictures) and the Projector. Its methods each draw one piece: a light,
 * a soft puff, a solid dot, a fading streak, a particle's trail, and an oval or ring lying flat on the ground.
 * lensScale() and pixelsPerUnit() size shapes drawn in pixels with the camera's zoom.
 * WHY: The same spark should look the same everywhere.
 * PRE: Client thread, while rendering. g is in plain screen pixels (no scaling).
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
public final class ParticlePainter
{
	/** How strong a trail is at its head. */
	public static final double TRAIL_ALPHA = 0.7;
	/** A streak shorter than this, in pixels, isn't drawn: it would be a blot. */
	public static final double TRAIL_MIN_PIXELS = 1;
	/** How many points a ring on the ground is drawn with. */
	public static final int GROUND_RING_POINTS = 32;
	/** The fewest points an oval on the ground can have. */
	public static final int MIN_OVAL_POINTS = 3;
	/** How far to the side pixelsPerUnit() measures, in local units: one tile. */
	public static final double LENS_STEP = 128;
	/** Pixels per local unit at which lensScale() returns 1. */
	public static final double LENS_REFERENCE = 0.35;
	/** The smallest lensScale(), however far the camera is zoomed out. */
	public static final double LENS_MIN = 0.6;
	/** The largest lensScale(), however far the camera is zoomed in. */
	public static final double LENS_MAX = 1.8;

	/** The baked soft and lit pictures. */
	private final Glow glow;
	/** Turns world spots into screen spots. */
	private final Projector projector;
	/**
	 * WHAT: A painter sharing a Glow with others.
	 * FUNCTION: Keeps both.
	 * WHY: The shows on land and on boats share one cache of pictures.
	 * PRE: Neither is null.
	 * POST: The painter is ready.
	 * RETURN: Not applicable.
	 * THROWS: NullPointerException if either is null.
	 */
	public ParticlePainter(Projector projector, Glow glow)
	{
		this.projector = Checks.notNull(projector, "projector");
		this.glow = Checks.notNull(glow, "glow");
	}

	/**
	 * WHAT: A glowing light at a spot, white-hot at its heart.
	 * FUNCTION: Glow.light().
	 * WHY: Embers and the halos of sparks.
	 * PRE: r in pixels; alpha 0 to 1.
	 * POST: The light is drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void light(Graphics2D g, double x, double y, double r, int rgb, double alpha)
	{
		glow.light(g, x, y, r, rgb, alpha);
	}

	/**
	 * WHAT: A soft round puff at a spot.
	 * FUNCTION: Glow.soft().
	 * WHY: Smoke and soft halos.
	 * PRE: r in pixels; alpha 0 to 1.
	 * POST: The puff is drawn; g's settings are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void soft(Graphics2D g, double x, double y, double r, int rgb, double alpha)
	{
		glow.soft(g, x, y, r, rgb, alpha);
	}

	/**
	 * WHAT: A solid round dot.
	 * FUNCTION: Fills a circle of radius r in the colour at the alpha, then puts g's paint back.
	 * WHY: Specks, drops and the shine on them.
	 * PRE: r in pixels; alpha 0 to 1.
	 * POST: The dot is drawn; g's paint is as it was.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void dot(Graphics2D g, double x, double y, double r, int rgb, double alpha)
	{
		if (!(r > 0) || !(alpha > 0))
		{
			return;
		}
		Paint before = g.getPaint();
		g.setColor(Colours.colour(rgb, alpha));
		g.fill(new Ellipse2D.Double(x - r, y - r, r + r, r + r));
		g.setPaint(before);
	}

	/**
	 * WHAT: A streak that fades from clear at its tail to the colour at its head.
	 * FUNCTION: Skips a streak shorter than TRAIL_MIN_PIXELS, or with a line width below 0 or NaN; otherwise draws
	 * a round-capped line that goes from fully clear at the tail to the colour at alpha at the head.
	 * WHY: Sparks, embers and anything fast leave a trail; a gradient makes it read as motion, not a stick.
	 * PRE: line in pixels, 0 or more; alpha 0 to 1.
	 * POST: The streak is drawn; g's paint and stroke are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void streak(Graphics2D g, double tailX, double tailY, double headX, double headY, float line, int rgb,
		double alpha)
	{
		if (!(alpha > 0) || !(line >= 0) || !(Math.hypot(headX - tailX, headY - tailY) >= TRAIL_MIN_PIXELS))
		{
			return;
		}
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		g.setStroke(new BasicStroke(line, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setPaint(new GradientPaint((float) tailX, (float) tailY, Colours.colour(rgb, 0), (float) headX,
			(float) headY, Colours.colour(rgb, alpha)));
		g.draw(new Line2D.Double(tailX, tailY, headX, headY));
		g.setStroke(stroke);
		g.setPaint(paint);
	}

	/**
	 * WHAT: A particle's trail: a streak back to where it was a moment ago.
	 * FUNCTION: Projects the spot seconds back along its velocity and draws streak() from there to (x, y). Skips it
	 * if that spot doesn't project.
	 * WHY: The trail follows the particle's real path in the world, so it bends with the camera.
	 * PRE: (x, y) is where p is on screen; seconds is not negative; line in pixels, 0 or more; alpha 0 to 1.
	 * POST: The trail may be drawn; g's paint and stroke are as they were.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void trail(Graphics2D g, Particle<?> p, double x, double y, double seconds, float line, int rgb,
		double alpha)
	{
		Point2D was = projector.project(p.x - p.vx * seconds, p.y - p.vy * seconds, p.z - p.vz * seconds);
		if (was == null)
		{
			return;
		}
		streak(g, was.getX(), was.getY(), x, y, line, rgb, alpha);
	}

	/**
	 * WHAT: An oval lying flat in the world, as a shape on the screen.
	 * FUNCTION: Projects points round the centre at height z, a long radius along the heading and a short one
	 * across it, and joins them. If any point doesn't project, there's no shape (an oval cut in half looks broken).
	 * WHY: Stains and rings lie on the ground, so they must tilt and shrink with the camera like the ground does.
	 * PRE: Radii in local units; heading in radians from +x; points is MIN_OVAL_POINTS or more.
	 * POST: Nothing changes.
	 * RETURN: the closed shape, or null when it can't be fully projected
	 * THROWS: IllegalArgumentException if points is below MIN_OVAL_POINTS.
	 */
	public Path2D groundOval(double x, double y, double z, double along, double across, double heading, int points)
	{
		Checks.atLeast(points, MIN_OVAL_POINTS, "points");
		Path2D path = new Path2D.Double();
		double cos = Math.cos(heading);
		double sin = Math.sin(heading);
		for (int i = 0; i < points; i++)
		{
			double angle = Particles.FULL_CIRCLE * i / points;
			double a = Math.cos(angle) * along;
			double b = Math.sin(angle) * across;
			Point2D p = projector.project(x + a * cos - b * sin, y + a * sin + b * cos, z);
			if (p == null)
			{
				return null;
			}
			if (i == 0)
			{
				path.moveTo(p.getX(), p.getY());
			}
			else
			{
				path.lineTo(p.getX(), p.getY());
			}
		}
		path.closePath();
		return path;
	}

	/**
	 * WHAT: A ring lying flat in the world, drawn true at any camera angle.
	 * FUNCTION: groundOval() as a circle of GROUND_RING_POINTS points, drawn with a plain line of the given width.
	 * Nothing is drawn if the ring can't be fully projected or the line width is below 0 or NaN.
	 * WHY: A ring should lie on the ground like a real one, not stand up as an oval stuck to the screen.
	 * PRE: radius in local units, above 0; line in pixels, 0 or more; alpha 0 to 1.
	 * POST: The ring may be drawn; g's paint and stroke are as they were.
	 * RETURN: true if it was drawn
	 * THROWS: Nothing.
	 */
	public boolean groundRing(Graphics2D g, double x, double y, double z, double radius, float line, int rgb,
		double alpha)
	{
		if (!(radius > 0) || !(alpha > 0) || !(line >= 0))
		{
			return false;
		}
		Path2D path = groundOval(x, y, z, radius, radius, 0, GROUND_RING_POINTS);
		if (path == null)
		{
			return false;
		}
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		g.setStroke(new BasicStroke(line));
		g.setColor(Colours.colour(rgb, alpha));
		g.draw(path);
		g.setStroke(stroke);
		g.setPaint(paint);
		return true;
	}

	/**
	 * WHAT: How many pixels one local unit covers at a spot, measured sideways to the camera.
	 * FUNCTION: Projects the spot moved LENS_STEP along (sideX, sideY) and divides the sideways (x) screen distance
	 * by LENS_STEP. Returns 0 if that spot doesn't project.
	 * WHY: The zoom reading lensScale() needs. Measuring sideways to the camera keeps it steady as the camera turns.
	 * PRE: (screenX, screenY) is where (x, y, z) is on screen; (sideX, sideY) is a unit direction across the view.
	 * POST: Nothing changes.
	 * RETURN: pixels per local unit, or 0
	 * THROWS: Nothing.
	 */
	public double pixelsPerUnit(double x, double y, double z, double screenX, double screenY, double sideX,
		double sideY)
	{
		Point2D side = projector.project(x + LENS_STEP * sideX, y + LENS_STEP * sideY, z);
		return side == null ? 0 : Math.abs(side.getX() - screenX) / LENS_STEP;
	}

	/**
	 * WHAT: How much to scale a shape drawn in pixels so it keeps its size in the world as the camera zooms.
	 * FUNCTION: pixelsPerUnit over LENS_REFERENCE, kept between LENS_MIN and LENS_MAX. With no reading (0, below
	 * or NaN) it's 1.
	 * WHY: A spark of a fixed pixel size looks huge zoomed out and tiny zoomed in. The bounds keep it readable.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the scale, LENS_MIN to LENS_MAX
	 * THROWS: Nothing.
	 */
	public static double lensScale(double pixelsPerUnit)
	{
		if (!(pixelsPerUnit > 0))
		{
			return 1;
		}
		return Math.max(LENS_MIN, Math.min(LENS_MAX, pixelsPerUnit / LENS_REFERENCE));
	}
}
