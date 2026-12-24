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
import com.immersivehitsplats.kit.hd.HdEffects;
import com.immersivehitsplats.kit.hd.HdKind;
import com.immersivehitsplats.kit.paint.Glow;
import com.immersivehitsplats.kit.paint.HdPainter;
import com.immersivehitsplats.kit.particles.Particle;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/** The whole HD look in one world: the main one, or a boat. It runs the effects and keeps them on whoever was hit. */
final class HdShow
{
	/** How long after its last effect someone is still followed. Every effect is over by then. */
	static final double FOLLOW_SECONDS = 4;

	/** Someone the effects are on, or a spot on the ground for a preview. */
	private static final class Follow
	{
		/** null for a preview. */
		private final Actor actor;
		private final Spot spot = new Spot();
		private double until;

		private Follow(Actor actor)
		{
			this.actor = actor;
		}
	}

	private final Client client;
	private final int view;
	private final Cues cues = new Cues();
	private final Lights lights = new Lights();
	private final HdPops pops = new HdPops();
	private final HdEffects hd;
	private final HdBits bits;
	private final Stage stage;
	private final HdSplats splats;
	private final HdGains gains;
	private final List<Follow> followed = new ArrayList<>();
	private int plane;
	private double clock;

	/** view is the id of the world it plays in. The pieces and the glow are shared with the other shows. */
	HdShow(Client client, GamePieces pieces, Glow glow, int view)
	{
		this.client = Checks.notNull(client, "client");
		this.view = view;
		hd = new HdEffects(new HdPainter(this::project, glow));
		bits = new HdBits(hd, lights, cues);
		stage = new Stage(pieces, view);
		splats = new HdSplats(bits, stage);
		gains = new HdGains(bits, stage);
	}

	/** Sets the floor it plays on. If that changes, whatever was showing on the old floor stops. */
	void setPlane(int newPlane)
	{
		if (newPlane != plane)
		{
			clear();
		}
		plane = newPlane;
		stage.setPlane(newPlane);
	}

	/** Sets the Effect size, 1 for 100%. */
	void setSize(double size)
	{
		bits.setSize(size);
	}

	/** Follows someone from now on, and returns their spot. */
	Spot follow(Actor actor)
	{
		Checks.notNull(actor, "actor");
		for (Follow follow : followed)
		{
			if (follow.actor == actor)
			{
				return ready(follow, actor.getLocalLocation(), actor.getLogicalHeight());
			}
		}
		Follow follow = new Follow(actor);
		followed.add(follow);
		return ready(follow, actor.getLocalLocation(), actor.getLogicalHeight());
	}

	/** A spot on the ground where nobody stands, as if someone this tall did. */
	Spot stand(LocalPoint at, int height)
	{
		Follow follow = new Follow(null);
		followed.add(follow);
		return ready(follow, at, height);
	}

	private Spot ready(Follow follow, LocalPoint at, int height)
	{
		follow.until = clock + FOLLOW_SECONDS;
		if (at != null)
		{
			follow.spot.moveTo(at.getX(), at.getY());
		}
		follow.spot.measure(height);
		aim();
		follow.spot.look(hd.getPainter(), CameraTurn.tilt(client));
		return follow.spot;
	}

	/** Plays the effect of one of the game's numbers. */
	void splat(Hitsplats.Kind kind, Mark mark, int hitRgb, boolean rings)
	{
		splats.play(kind, mark, hitRgb, rings);
	}

	/** Plays the lights of an HP or Prayer gain. */
	void gain(boolean prayer, Spot spot, int amount, int rgb)
	{
		if (prayer)
		{
			gains.pray(spot, amount, rgb);
		}
		else
		{
			gains.heal(spot, amount, rgb);
		}
	}

	void say(HdPops.Pop pop)
	{
		pops.add(pop);
	}

	/** Ends every ring on the ground at once, for when you turn Ground rings off. */
	void endRings()
	{
		for (Particle<HdKind> particle : hd.getParticles().getLive())
		{
			if (particle.kind == HdKind.RING)
			{
				particle.endSoon(0);
			}
		}
	}

	/** Moves everything on by one frame. */
	void update(double dt)
	{
		clock += dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		followed.removeIf(follow -> follow.until < clock);
		aim();
		for (Follow follow : followed)
		{
			moveOn(follow);
			follow.spot.look(hd.getPainter(), CameraTurn.tilt(client));
		}
		cues.update(dt);
		hd.update(dt);
		lights.update(dt);
		pops.update(dt);
	}

	/** Takes a spot along with its owner, unless they went to another world, such as onto a boat. */
	private void moveOn(Follow follow)
	{
		if (follow.actor == null)
		{
			return;
		}
		WorldView here = follow.actor.getWorldView();
		LocalPoint at = follow.actor.getLocalLocation();
		if (at != null && (here == null ? WorldView.TOPLEVEL : here.getId()) == view)
		{
			follow.spot.moveTo(at.getX(), at.getY());
		}
	}

	private void aim()
	{
		double angle = CameraTurn.angle(client, view);
		hd.getPainter().setCameraSide(Math.cos(angle), Math.sin(angle));
		stage.setFacing(angle);
	}

	void draw(Graphics2D g, Font font)
	{
		lights.drawGround(g, hd.getPainter());
		hd.draw(g);
		lights.drawAir(g, hd.getPainter());
		pops.draw(g, hd.getPainter(), font);
	}

	/** Where a spot in the world is on your screen, or null if you can't see it. */
	private Point2D project(double x, double y, double z)
	{
		if (!Double.isFinite(x + y + z))
		{
			return null;
		}
		Point at = Perspective.localToCanvas(client, new LocalPoint((int) Math.round(x), (int) Math.round(y), view),
			plane, (int) Math.round(z));
		return at == null ? null : new Point2D.Double(at.getX(), at.getY());
	}

	/** Whether there is nothing left to show. */
	boolean isQuiet()
	{
		return cues.count() == 0 && lights.getLive().isEmpty() && pops.getPops().isEmpty()
			&& hd.getParticles().getLive().isEmpty();
	}

	/** Stops everything at once. */
	void clear()
	{
		cues.clear();
		lights.clear();
		pops.clear();
		hd.clear();
		followed.clear();
	}

	HdEffects getHd()
	{
		return hd;
	}

	Lights getLights()
	{
		return lights;
	}

	HdPops getPops()
	{
		return pops;
	}
}
