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

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Immersive Hitsplats: effects for hitsplats, and pops over you when your HP or Prayer goes up.
 * FUNCTION: onHitsplatApplied() reads each hitsplat the game shows. On you, or on what you're fighting, Hitsplats.kindOf()
 * picks an effect (poison, venom, burn, bleed, disease, max hit or big hit) and splat() plays it: from Effects in the
 * original look, or in an HdShow in the HD look, round the place on the body where SplatSlots says the game put it.
 * onGameTick() reads your HP and Prayer each tick, and Hitsplats.gain() finds real gains (not level-ups, not a
 * respawn, not just after logging in) for gainMoment(), which shows "+10 HP" or "+7 Prayer" (or just the number
 * with Gain words off) with a sparkle.
 * WHY: The game's hitsplats are just numbers. This adds a little life around them without replacing them, only reacts
 * to what the game already shows, changes nothing, and only you can see it.
 * PRE: RuneLite starts and stops it; every game event arrives on the client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@PluginDescriptor(
	name = "Immersive Hitsplats",
	description = "Visual only: effects for poison, venom, burn and max hits, and +HP and +Prayer pops over you",
	tags = {"immersive", "hitsplats", "hitsplat", "poison", "venom", "burn", "max hit", "heal", "prayer", "visual", "cosmetic", "effects"}
)
public class ImmersiveHitsplatsPlugin extends Plugin
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(ImmersiveHitsplatsPlugin.class);

	/** The size of the blank sidebar icon used if the real one can't be loaded. */
	static final int FALLBACK_ICON_PIXELS = 16;
	/** This release, for bug reports. A test keeps it equal to runelite-plugin.properties. */
	static final String PLUGIN_VERSION = "1.1.2";
	/** Where the sidebar button sits among the others; higher goes lower down. */
	static final int PANEL_PRIORITY = 9;
	/** Percent to a multiplier: the Effect size slider is in percent. */
	static final double PERCENT = 100.0;
	/** Keeps only the red, green and blue of a colour, as 0xRRGGBB. */
	static final int RGB_MASK = 0xFFFFFF;
	/** Used if a colour setting is somehow empty. */
	static final int FALLBACK_COLOUR = 0xFFFFFF;

	/** Effects play at this fraction of the actor's height: about the chest. */
	static final double BODY_HEIGHT = 0.55;
	/** Used when an actor's height isn't known, in local units (about a player's chest). */
	static final int FALLBACK_BODY_HEIGHT = 110;
	/** Pops start this far above an actor's head, in local units. */
	static final int POP_GAP = 20;
	/** Used when an actor's height isn't known, in local units (about a player's height). */
	static final int FALLBACK_HEIGHT = 200;
	/** After logging in or hopping, stats settle for this many ticks before gains count. */
	static final int SETTLE_TICKS = 3;

	/** The short names on gain pops. */
	static final String HP_NAME = "HP";
	static final String PRAYER_NAME = "Prayer";

	/** The Edge pulse colour for a big hit on you, as 0xRRGGBB. */
	static final int HIT_PULSE_COLOUR = 0xD0201E;

	/** What the preview buttons show: a shark's heal, a prayer potion sip, and a sample max hit. */
	static final int PREVIEW_HP = 20;
	static final int PREVIEW_PRAYER = 31;
	static final int PREVIEW_MAX_HIT = 52;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ImmersiveHitsplatsConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private SplatOverlay overlay;

	@Inject
	private EdgePulseOverlay pulseOverlay;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ConfigManager configManager;

	/** Keeps effects off other players' hitsplats in PvP areas. */
	@Inject
	private PvpGuard pvpGuard;

	private NavigationButton navButton;
	private SplatPanel panel;
	// Last tick's readings of HP and Prayer, boosted and real, or Hitsplats.UNKNOWN before the first one.
	private int lastHp = Hitsplats.UNKNOWN;
	private int lastHpReal = Hitsplats.UNKNOWN;
	private int lastPrayer = Hitsplats.UNKNOWN;
	private int lastPrayerReal = Hitsplats.UNKNOWN;
	// Gains count from this tick on; set a few ticks after logging in so loading stats don't pop.
	private int settledFrom = Integer.MAX_VALUE;
	// Which effects each actor has had this tick, so a multi-hit special plays one burst, not four on top of each other.
	private final Map<Actor, EnumSet<Hitsplats.Kind>> playedThisTick = new IdentityHashMap<>();
	// Where the game put each hitsplat, so the HD look can sit round the right one.
	private final SplatSlots slots = new SplatSlots();
	// This session's totals for the panel: HP healed, Prayer restored, your max hits and your biggest hit.
	private long healed;
	private long restored;
	private int maxHits;
	private int biggestHit;
	// Which way the next Arc pop drifts: 1 right, -1 left. It swaps each pop so two in a row don't overlap.
	private int nextSide = 1;

	/**
	 * WHAT: Runs a piece of the plugin and catches anything unexpected, so one surprise can't break the game client.
	 * FUNCTION: job.run() does the work inside a try. A RuntimeException (a bug, or game data that wasn't what we
	 * expected) is caught and logged at debug level with what, the name of the step, so it can be traced without
	 * filling anyone's log. Errors like running out of memory are not caught; those should never be hidden.
	 * WHY: Every event and button goes through here. It's a visual-only plugin, so the right response to a surprise is
	 * to skip that one effect and carry on.
	 * PRE: what names the step, for the log.
	 * POST: The job has run, or was skipped after an error.
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private static void safely(String what, Runnable job)
	{
		try
		{
			job.run();
		}
		catch (RuntimeException e)
		{
			LOG.debug("Skipped {} after an error", what, e);
		}
	}

	/**
	 * WHAT: Runs a piece of the plugin on the client thread, inside safely().
	 * FUNCTION: clientThread.invokeLater() moves the job to the client thread, where game data may be read, and
	 * safely() catches anything unexpected there.
	 * WHY: The panel's buttons run on Swing's thread, and shutting down clears the overlay, which belongs to the
	 * client thread.
	 * PRE: Any thread.
	 * POST: The job is queued.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void onClientThread(String what, Runnable job)
	{
		clientThread.invokeLater(() -> safely(what, job));
	}

	/**
	 * WHAT: Gives RuneLite the plugin's settings.
	 * FUNCTION: configManager.getConfig(ImmersiveHitsplatsConfig.class) makes the settings object, and @Provides lets
	 * RuneLite hand it to anything that asks.
	 * WHY: That's how the plugin reads your choices.
	 * PRE: Called by RuneLite's injector.
	 * POST: Nothing changes.
	 * RETURN: the settings
	 * THROWS: Nothing.
	 */
	@Provides
	ImmersiveHitsplatsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ImmersiveHitsplatsConfig.class);
	}

	/**
	 * WHAT: The sidebar button's picture, or a blank one if it can't be loaded.
	 * FUNCTION: ImageUtil.loadImageResource(getClass(), "panel_icon.png") reads the picture from the plugin's jar. If
	 * that throws, or gives null, it logs at debug level and returns a blank FALLBACK_ICON_PIXELS square instead.
	 * WHY: A missing or broken picture should cost you the icon, not the whole plugin failing to start.
	 * PRE: Called from startUp().
	 * POST: Nothing changes.
	 * RETURN: the icon, never null
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private BufferedImage panelIcon()
	{
		try
		{
			BufferedImage icon = ImageUtil.loadImageResource(getClass(), "panel_icon.png");
			if (icon != null)
			{
				return icon;
			}
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not load the sidebar icon", e);
		}
		return new BufferedImage(FALLBACK_ICON_PIXELS, FALLBACK_ICON_PIXELS, BufferedImage.TYPE_INT_ARGB);
	}

	/**
	 * WHAT: Starts the plugin.
	 * FUNCTION: It adds the effects overlay and the edge pulse overlay, sets the rings flag, builds the sidebar panel
	 * with its NavigationButton (shown if config.showPanel() is on), and starts fresh with resetState(). The overlays
	 * need no clearing: shutDown() leaves them empty.
	 * WHY: RuneLite calls this when the plugin is turned on.
	 * PRE: Called by RuneLite.
	 * POST: The plugin is listening to game events.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
		overlayManager.add(pulseOverlay);
		overlay.getParticles().rings = config.groundRings();
		panel = new SplatPanel(this, config, configManager);
		navButton = NavigationButton.builder()
			.tooltip("Immersive Hitsplats")
			.icon(panelIcon())
			.priority(PANEL_PRIORITY)
			.panel(panel)
			.build();
		if (config.showPanel())
		{
			clientToolbar.addNavigation(navButton);
		}
		resetState();
		// Turned on while already logged in: let the first readings settle like a fresh login.
		onClientThread("startUp", () -> settledFrom = client.getTickCount() + SETTLE_TICKS);
	}

	/**
	 * WHAT: Stops the plugin and removes everything it made.
	 * FUNCTION: It removes both overlays and the sidebar button, then clears the overlays and slots on the client
	 * thread with onClientThread(), because the HD look's models may only be taken out of the game there.
	 * WHY: Turning the plugin off must leave nothing behind.
	 * PRE: Called by RuneLite.
	 * POST: Nothing the plugin made is left showing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		overlayManager.remove(pulseOverlay);
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
		}
		onClientThread("shutDown", () ->
		{
			overlay.clear();
			pulseOverlay.clear();
			slots.clear();
		});
	}

	/**
	 * WHAT: Starts fresh: no readings of HP or Prayer yet, and gains don't count until stats settle.
	 * FUNCTION: It sets all four readings to Hitsplats.UNKNOWN and settledFrom to Integer.MAX_VALUE, and forgets which
	 * actors had effects this tick.
	 * WHY: Old readings from before a logout or hop would make the first new reading look like a gain.
	 * PRE: None.
	 * POST: The next tick takes fresh readings.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void resetState()
	{
		lastHp = Hitsplats.UNKNOWN;
		lastHpReal = Hitsplats.UNKNOWN;
		lastPrayer = Hitsplats.UNKNOWN;
		lastPrayerReal = Hitsplats.UNKNOWN;
		settledFrom = Integer.MAX_VALUE;
		playedThisTick.clear();
	}

	/**
	 * WHAT: Clears effects and readings when you log out, hop or load a new area, and lets stats settle after a login.
	 * FUNCTION: LOGGED_IN sets settledFrom SETTLE_TICKS ahead. Anything else clears the overlay and resetState().
	 * WHY: Effects only make sense in the area that was loaded, and stats load in over the first ticks after a login,
	 * which would otherwise look like huge gains.
	 * PRE: Client thread.
	 * POST: Effects are cleared, or the settle countdown has started.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		safely("onGameStateChanged", () ->
		{
			if (event.getGameState() == GameState.LOGGED_IN)
			{
				settledFrom = client.getTickCount() + SETTLE_TICKS;
				return;
			}
			overlay.clear();
			pulseOverlay.clear();
			resetState();
		});
	}

	/**
	 * WHAT: Reads your HP and Prayer once a tick and pops any real gain.
	 * FUNCTION: It reads the boosted and real levels of both. Once stats have settled and it isn't a respawn
	 * (Hitsplats.respawned()), Hitsplats.gain() finds how much each rose, and Hitsplats.worthShowing() checks it
	 * against Smallest gain before gainMoment() plays it. Every gain is added to the session totals. The readings are
	 * always saved for next tick, the per-tick effect list is emptied, and slots forgets hitsplats that are gone.
	 * WHY: The game changes stats on the tick, so once a tick catches every gain: food, potions, altars, healing
	 * specials and anything else, with no list of items to keep up to date.
	 * PRE: Client thread.
	 * POST: A gain may pop; the readings are current.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onGameTick(GameTick event)
	{
		safely("onGameTick", () ->
		{
			int hp = client.getBoostedSkillLevel(Skill.HITPOINTS);
			int hpReal = client.getRealSkillLevel(Skill.HITPOINTS);
			int prayer = client.getBoostedSkillLevel(Skill.PRAYER);
			int prayerReal = client.getRealSkillLevel(Skill.PRAYER);
			boolean counting = client.getTickCount() >= settledFrom && !Hitsplats.respawned(lastHp, hp);
			if (counting)
			{
				int hpGain = Hitsplats.gain(lastHp, hp, lastHpReal, hpReal);
				healed += hpGain;
				if (config.edgePulse() && hpGain >= config.edgeHealFrom())
				{
					pulseOverlay.pulse(rgb(config.hpColour()), EdgePulseOverlay.STRONG);
				}
				if (config.hpGains() && Hitsplats.worthShowing(hpGain, config.smallestGain()))
				{
					gainMoment(false, hpGain);
				}
				int prayerGain = Hitsplats.gain(lastPrayer, prayer, lastPrayerReal, prayerReal);
				restored += prayerGain;
				if (config.prayerGains() && Hitsplats.worthShowing(prayerGain, config.smallestGain()))
				{
					gainMoment(true, prayerGain);
				}
				if (hpGain > 0 || prayerGain > 0)
				{
					pushSession();
				}
			}
			playedThisTick.clear();
			slots.tidy(client.getGameCycle());
			lastHp = hp;
			lastHpReal = hpReal;
			lastPrayer = prayer;
			lastPrayerReal = prayerReal;
		});
	}

	/**
	 * WHAT: Plays an effect for a hitsplat on you or on what you're fighting, and the Edge pulse for ones on you.
	 * FUNCTION: slots.take() notes where the game put the hitsplat. With Edge pulse on, any hitsplat on you goes to
	 * pulseFor(). A hitsplat on you counts for effects when On you is on. One on anything else counts when On your
	 * target is on and it's yours (hitsplat.isMine()) or on what you're attacking (getInteracting()). Your own hits on
	 * others are counted for the session with countHit(), but your thrall's max hits are skipped with Ignore thrall max
	 * hits on. Hitsplats.kindOf() picks the effect, and splat() plays it
	 * unless that actor already had the same effect this tick (firstThisTick()), or the actor is another player and
	 * you're in a PvP area (PvpGuard.hides()).
	 * WHY: Effects on everyone's fights at a busy boss would be noise; yours are the ones that matter.
	 * PRE: Client thread.
	 * POST: An effect may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		safely("onHitsplatApplied", () ->
		{
			Actor actor = event.getActor();
			Hitsplat hitsplat = event.getHitsplat();
			if (actor == null || hitsplat == null)
			{
				return;
			}
			// Every hitsplat the game shows takes a place, so every one is noted, even one that gets no effect.
			int place = slots.take(actor, client.getGameCycle(), hitsplat.getDisappearsOnGameCycle());
			Player me = client.getLocalPlayer();
			if (me == null)
			{
				return;
			}
			boolean onMe = actor == me;
			if (onMe && config.edgePulse())
			{
				pulseFor(hitsplat.getHitsplatType(), hitsplat.getAmount());
			}
			boolean mine = onMe ? config.onYou()
				: config.onTarget() && (hitsplat.isMine() || me.getInteracting() == actor);
			if (!mine)
			{
				return;
			}
			int type = hitsplat.getHitsplatType();
			int amount = hitsplat.getAmount();
			// A thrall can't attack players, so a small max hit on one is always yours.
			if (!(actor instanceof Player) && config.ignoreThralls()
				&& Hitsplats.isThrallMax(type, amount, isThrallOut()))
			{
				return;
			}
			Hitsplats.Kind kind = Hitsplats.kindOf(type, amount, config.bigHitFrom());
			if (!onMe && hitsplat.isMine() && Hitsplats.isDamage(type))
			{
				countHit(kind == Hitsplats.Kind.MAX_HIT, amount);
			}
			// Effects on another player's hitsplats could help in a PvP fight, so they stay off where PvP is possible.
			if (enabled(kind) && !pvpGuard.hides(actor) && firstThisTick(actor, kind))
			{
				splat(kind, actor, place, amount);
			}
		});
	}

	/** Whether you have a thrall out, as the game keeps track of it. Client thread. */
	private boolean isThrallOut()
	{
		return client.getVarbitValue(VarbitID.ARCEUUS_RESURRECTION_ACTIVE) != 0;
	}

	/**
	 * WHAT: Starts the Edge pulse for a hitsplat on you, if it deserves one.
	 * FUNCTION: Poison, venom and burn pulse gently in their own colours. Other damage of at least Pulse on hits from
	 * pulses strongly in HIT_PULSE_COLOUR. Everything else is ignored. EdgePulseOverlay's cooldown stops it ever
	 * flashing quickly.
	 * WHY: You feel the hits that matter; small ones don't touch the screen.
	 * PRE: Client thread. Edge pulse is on.
	 * POST: A pulse may be showing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void pulseFor(int type, int amount)
	{
		switch (Hitsplats.kindOf(type, amount, 0))
		{
			case POISON:
				pulseOverlay.pulse(Effects.POISON_COLOUR, EdgePulseOverlay.GENTLE);
				return;
			case VENOM:
				pulseOverlay.pulse(Effects.VENOM_COLOUR, EdgePulseOverlay.GENTLE);
				return;
			case BURN:
				pulseOverlay.pulse(Effects.BURN_GLOW_COLOUR, EdgePulseOverlay.GENTLE);
				return;
			default:
				break;
		}
		if (Hitsplats.isDamage(type) && amount >= config.edgeHitFrom())
		{
			pulseOverlay.pulse(HIT_PULSE_COLOUR, EdgePulseOverlay.STRONG);
		}
	}

	/**
	 * WHAT: Which way the next Arc pop drifts.
	 * FUNCTION: Returns nextSide and swaps it, so pops alternate right and left.
	 * WHY: Two pops in a row (HP and Prayer, say) fly apart instead of over each other.
	 * PRE: Client thread.
	 * POST: The next call returns the other side.
	 * RETURN: 1 or -1
	 * THROWS: Nothing.
	 */
	private int takeSide()
	{
		int side = nextSide;
		nextSide = -nextSide;
		return side;
	}

	/**
	 * WHAT: Whether an actor hasn't had this effect yet this tick, and marks it as had.
	 * FUNCTION: playedThisTick holds each actor's effects since the last tick; EnumSet.add() says whether it was new.
	 * WHY: Specials like dragon claws land several hits on one tick. One burst reads better than four stacked up.
	 * PRE: Client thread.
	 * POST: The effect is marked for this actor until the next tick.
	 * RETURN: true the first time this tick
	 * THROWS: Nothing.
	 */
	private boolean firstThisTick(Actor actor, Hitsplats.Kind kind)
	{
		return playedThisTick.computeIfAbsent(actor, a -> EnumSet.noneOf(Hitsplats.Kind.class)).add(kind);
	}

	/**
	 * WHAT: Counts one of your hits for the session.
	 * FUNCTION: A max hit adds one to maxHits, and biggestHit keeps the largest amount. The panel is updated.
	 * WHY: The Session card shows how your fights are going.
	 * PRE: Client thread. amount is 0 or more.
	 * POST: The totals are current.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void countHit(boolean max, int amount)
	{
		if (max)
		{
			maxHits++;
		}
		if (max || amount > biggestHit)
		{
			biggestHit = Math.max(biggestHit, amount);
			pushSession();
		}
	}

	/**
	 * WHAT: Sends the session totals to the panel.
	 * FUNCTION: It copies the four totals and calls panel.showSession() on Swing's thread with SwingUtilities.invokeLater().
	 * WHY: The totals change on the client thread, but the panel may only be touched on Swing's.
	 * PRE: Client thread.
	 * POST: The panel will show the totals.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void pushSession()
	{
		SplatPanel shown = panel;
		if (shown == null)
		{
			return;
		}
		long h = healed;
		long r = restored;
		int m = maxHits;
		int b = biggestHit;
		SwingUtilities.invokeLater(() -> safely("session", () -> shown.showSession(h, r, m, b)));
	}

	/**
	 * WHAT: Starts the session totals again from zero, for the panel's Reset button.
	 * FUNCTION: onClientThread() hops to the client thread, zeroes the four totals and pushSession() shows them.
	 * WHY: Handy before a boss trip, to see just that trip.
	 * PRE: Any thread.
	 * POST: The totals are zero.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void resetSession()
	{
		onClientThread("resetSession", () ->
		{
			healed = 0;
			restored = 0;
			maxHits = 0;
			biggestHit = 0;
			pushSession();
		});
	}

	/**
	 * WHAT: Whether the setting for an effect is on.
	 * FUNCTION: A switch on kind picks its setting; bleed and disease share one. NONE is never on.
	 * WHY: Every effect can be turned off on its own.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when that effect should play
	 * THROWS: Nothing.
	 */
	private boolean enabled(Hitsplats.Kind kind)
	{
		switch (kind)
		{
			case POISON:
				return config.poisonEffects();
			case VENOM:
				return config.venomEffects();
			case BURN:
				return config.burnEffects();
			case BLEED:
			case DISEASE:
				return config.bleedEffects();
			case MAX_HIT:
				return config.maxHitEffects();
			case BIG_HIT:
				return config.bigHitFrom() > 0;
			default:
				return false;
		}
	}

	/**
	 * WHAT: Applies Ground rings at once, keeps the panel in step, and shows or hides the sidebar button when "Sidebar
	 * panel" changes.
	 * FUNCTION: It ignores other plugins' settings (CONFIG_GROUP). For groundRings, the particles' rings flag follows
	 * it. Turning edgePulse off clears any pulse showing, and changing hdLook clears everything, so the two looks
	 * never mix. For any of our settings, panel.refresh() runs on Swing's thread so its switches and sliders agree.
	 * For showPanel, clientToolbar.addNavigation() or removeNavigation() puts the button in or takes it out.
	 * WHY: The setting should work straight away.
	 * PRE: Any thread.
	 * POST: The sidebar matches the setting.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		safely("onConfigChanged", () ->
		{
			if (!ImmersiveHitsplatsConfig.CONFIG_GROUP.equals(event.getGroup()))
			{
				return;
			}
			if ("groundRings".equals(event.getKey()))
			{
				// Applies at once: new rings stop, and rings already showing vanish.
				overlay.getParticles().rings = config.groundRings();
				if (!config.groundRings())
				{
					onClientThread("ground rings off", () -> overlay.endRings());
				}
			}
			if ("hdLook".equals(event.getKey()))
			{
				onClientThread("hdLook", () ->
				{
					overlay.clear();
					pulseOverlay.clear();
				});
			}
			if ("edgePulse".equals(event.getKey()) && !config.edgePulse())
			{
				// Turned off: a pulse already showing goes too. The overlay belongs to the client thread.
				onClientThread("edge pulse off", () -> pulseOverlay.clear());
			}
			SplatPanel shown = panel;
			if (shown != null)
			{
				// The panel's switches and sliders follow changes made in RuneLite's settings.
				SwingUtilities.invokeLater(() -> safely("panel refresh", shown::refresh));
			}
			if (!"showPanel".equals(event.getKey()) || navButton == null)
			{
				return;
			}
			if (config.showPanel())
			{
				clientToolbar.addNavigation(navButton);
			}
			else
			{
				clientToolbar.removeNavigation(navButton);
			}
		});
	}

	/**
	 * WHAT: Shows an HP gain, for the panel's +HP button.
	 * FUNCTION: onClientThread() hops to the client thread; if you're logged in, gainMoment() plays PREVIEW_HP, a
	 * shark's heal. It plays even if HP gains is off.
	 * WHY: So you can see it without eating.
	 * PRE: Any thread.
	 * POST: The pop shows when you're logged in.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewHp()
	{
		onClientThread("previewHp", () ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				gainMoment(false, PREVIEW_HP);
			}
		});
	}

	/**
	 * WHAT: Shows a Prayer gain, for the panel's +Prayer button.
	 * FUNCTION: onClientThread() hops to the client thread; if you're logged in, gainMoment() plays PREVIEW_PRAYER, a
	 * prayer potion sip. It plays even if Prayer gains is off.
	 * WHY: So you can see it without drinking.
	 * PRE: Any thread.
	 * POST: The pop shows when you're logged in.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewPrayer()
	{
		onClientThread("previewPrayer", () ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				gainMoment(true, PREVIEW_PRAYER);
			}
		});
	}

	/**
	 * WHAT: Shows the Edge pulse, for the panel's Edge pulse button.
	 * FUNCTION: onClientThread() hops to the client thread; if you're logged in, a strong pulse in HIT_PULSE_COLOUR
	 * starts, the one a big hit on you gives. It plays even if Edge pulse is off, so you can try it before turning it on.
	 * WHY: The pulse is off by default; this lets you see it first.
	 * PRE: Any thread.
	 * POST: The pulse shows when you're logged in (unless one started a moment ago).
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewPulse()
	{
		onClientThread("previewPulse", () ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				pulseOverlay.pulse(HIT_PULSE_COLOUR, EdgePulseOverlay.STRONG);
			}
		});
	}

	/**
	 * WHAT: Plays a hitsplat effect, for the panel's preview buttons.
	 * FUNCTION: onClientThread() hops to the client thread. If you're logged in, it plays splat() on you, or for a max
	 * or big hit one tile east of you, where a monster would stand, with PREVIEW_MAX_HIT as the amount. It plays even
	 * if that effect is off. The HD look plays it with playHd() instead.
	 * WHY: So you can see every effect without getting poisoned or set on fire.
	 * PRE: Any thread. kind isn't NONE.
	 * POST: The effect plays when you're logged in.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewSplat(Hitsplats.Kind kind)
	{
		onClientThread("previewSplat", () ->
		{
			Player me = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || me == null || me.getLocalLocation() == null)
			{
				return;
			}
			LocalPoint at = me.getLocalLocation();
			boolean onMonster = kind == Hitsplats.Kind.MAX_HIT || kind == Hitsplats.Kind.BIG_HIT;
			if (onMonster)
			{
				at = new LocalPoint(at.getX() + Units.TILE_SIZE, at.getY(), at.getWorldView());
			}
			if (config.hdLook())
			{
				HdShow show = showFor(me);
				playHd(kind, show, onMonster ? show.stand(at, me.getLogicalHeight()) : show.follow(me), 0);
				return;
			}
			play(kind, at, bodyHeight(me), popHeight(me), viewOf(me), PREVIEW_MAX_HIT);
		});
	}

	/**
	 * WHAT: Plays a hitsplat effect on an actor.
	 * FUNCTION: In the HD look, playHd() plays it round the hitsplat's place. In the original look, it finds the
	 * actor's tile and chest height and passes them to play().
	 * WHY: The effect belongs on whoever took the hit.
	 * PRE: Client thread. place is where the game put the hitsplat, or NOT_SHOWN, from slots.
	 * POST: The effect plays if the actor is on screen.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void splat(Hitsplats.Kind kind, Actor actor, int place, int amount)
	{
		LocalPoint at = actor.getLocalLocation();
		if (at == null)
		{
			return;
		}
		if (config.hdLook())
		{
			HdShow show = showFor(actor);
			playHd(kind, show, show.follow(actor), place);
			return;
		}
		play(kind, at, bodyHeight(actor), popHeight(actor), viewOf(actor), amount);
	}

	/**
	 * WHAT: The HD look in the world this actor is in, at the Effect size.
	 * FUNCTION: overlay.showIn() with the actor's worldview, then setSize().
	 * WHY: Hitsplats, gains and previews all start here.
	 * PRE: Client thread. actor isn't null.
	 * POST: The show is ready to play something.
	 * RETURN: the show
	 * THROWS: Nothing.
	 */
	private HdShow showFor(Actor actor)
	{
		HdShow show = overlay.showIn(viewOf(actor));
		show.setSize(effectSize());
		return show;
	}

	/**
	 * WHAT: Plays one hitsplat effect in the HD look.
	 * FUNCTION: show.splat() plays it round the hitsplat's place on spot, in the Max hit colour for hits and with a
	 * ring if Ground rings is on. A hitsplat the game had no room to show gets nothing round it, or the effect would
	 * sit on someone else's number. A max hit also pops "MAX" if MAX pop is on, even without its number.
	 * WHY: Live hitsplats and previews both come through here, so they always look the same.
	 * PRE: Client thread. spot comes from show. place is 0 to 3, or SplatSlots.NOT_SHOWN.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void playHd(Hitsplats.Kind kind, HdShow show, Spot spot, int place)
	{
		int colour = rgb(config.maxHitColour());
		if (place != SplatSlots.NOT_SHOWN)
		{
			show.splat(kind, new Mark(spot, place), colour, config.groundRings());
		}
		if (kind == Hitsplats.Kind.MAX_HIT && config.maxHitPop())
		{
			show.say(new HdPops.Pop(spot, Hitsplats.MAX_TEXT, colour, null, popStyle(), takeSide(), true));
		}
	}

	/**
	 * WHAT: Plays one hitsplat effect at a spot, in the original look.
	 * FUNCTION: It points the overlay at the worldview and floor, then a switch on kind calls the matching Effects
	 * method at the Effect size. A max hit also pops "MAX", punching in like a critical hit, if MAX pop is on.
	 * WHY: Live hitsplats and previews both come through here, so they always look the same.
	 * PRE: Client thread. height is the chest height and popHeight where a pop starts, in local units.
	 * POST: The effect plays.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void play(Hitsplats.Kind kind, LocalPoint at, int height, int popHeight, WorldView wv, int amount)
	{
		overlay.setView(wv.getId(), wv.getPlane());
		Particles p = overlay.getParticles();
		p.rings = config.groundRings();
		double size = effectSize();
		double x = at.getX();
		double y = at.getY();
		switch (kind)
		{
			case POISON:
				Effects.poison(p, x, y, height, size);
				break;
			case VENOM:
				Effects.venom(p, x, y, height, size);
				break;
			case BURN:
				Effects.burn(p, x, y, height, size);
				break;
			case BLEED:
				Effects.bleed(p, x, y, height, size);
				break;
			case DISEASE:
				Effects.disease(p, x, y, height, size);
				break;
			case MAX_HIT:
				Effects.maxHit(p, x, y, height, rgb(config.maxHitColour()), size);
				if (config.maxHitPop())
				{
					overlay.addPop(new SplatOverlay.Pop(Hitsplats.MAX_TEXT, rgb(config.maxHitColour()), x, y,
						popHeight, wv.getPlane(), seconds(), popStyle(), takeSide(), true));
				}
				break;
			case BIG_HIT:
				Effects.bigHit(p, x, y, height, rgb(config.maxHitColour()), size);
				break;
			default:
				break;
		}
	}

	/**
	 * WHAT: Shows an HP or Prayer gain over you: the pop and a sparkle.
	 * FUNCTION: It finds you, then Effects.hpGain() or prayerGain() plays at your chest in that stat's colour, and a pop
	 * like "+10 HP" (or just "+10" with Gain words off) rises over your head. The HD look has its own lights and pops,
	 * with the game's HP or Prayer picture in front. The Text height setting moves the pop up in both looks.
	 * WHY: Eating, sipping and praying at an altar deserve to feel like something.
	 * PRE: Client thread. amount is more than 0.
	 * POST: The pop shows.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void gainMoment(boolean prayer, int amount)
	{
		Player me = client.getLocalPlayer();
		if (me == null || me.getLocalLocation() == null)
		{
			return;
		}
		int colour = rgb(prayer ? config.prayerColour() : config.hpColour());
		String text = Hitsplats.gainText(amount, prayer ? PRAYER_NAME : HP_NAME, config.gainWords());
		if (config.hdLook())
		{
			HdShow show = showFor(me);
			Spot spot = show.follow(me);
			show.gain(prayer, spot, amount, colour);
			show.say(new HdPops.Pop(spot, text, colour, overlay.getPictures().gain(prayer), popStyle(), takeSide(),
				false).raisedBy(gainHeight()));
			return;
		}
		WorldView wv = viewOf(me);
		overlay.setView(wv.getId(), wv.getPlane());
		LocalPoint at = me.getLocalLocation();
		Particles p = overlay.getParticles();
		if (prayer)
		{
			Effects.prayerGain(p, at.getX(), at.getY(), bodyHeight(me), colour, amount, effectSize());
		}
		else
		{
			Effects.hpGain(p, at.getX(), at.getY(), bodyHeight(me), colour, amount, effectSize());
		}
		overlay.addPop(new SplatOverlay.Pop(text, colour, at.getX(), at.getY(), popHeight(me), wv.getPlane(), seconds(),
			popStyle(), takeSide(), false).raisedBy(gainHeight()));
	}

	/** The Text height setting in pixels, kept inside its ends in case the settings file was edited by hand. */
	private int gainHeight()
	{
		return Math.max(ImmersiveHitsplatsConfig.MIN_GAIN_HEIGHT,
			Math.min(ImmersiveHitsplatsConfig.MAX_GAIN_HEIGHT, config.gainHeight()));
	}

	/**
	 * WHAT: The Pop style setting, never null.
	 * FUNCTION: config.popStyle(), or RISE if a hand-edited settings file left it empty.
	 * WHY: Pop's constructor refuses a null style, and a broken setting shouldn't stop pops.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the style
	 * THROWS: Nothing.
	 */
	private ImmersiveHitsplatsConfig.PopStyle popStyle()
	{
		ImmersiveHitsplatsConfig.PopStyle style = config.popStyle();
		return style != null ? style : ImmersiveHitsplatsConfig.PopStyle.RISE;
	}

	/**
	 * WHAT: The chest height of an actor, in local units.
	 * FUNCTION: BODY_HEIGHT of its logical height, or FALLBACK_BODY_HEIGHT if that isn't known.
	 * WHY: Effects look right coming off the body, not the feet, and big monsters are taller than players.
	 * PRE: actor isn't null.
	 * POST: Nothing changes.
	 * RETURN: the height
	 * THROWS: Nothing.
	 */
	private static int bodyHeight(Actor actor)
	{
		int tall = actor.getLogicalHeight();
		return tall > 0 ? (int) Math.round(tall * BODY_HEIGHT) : FALLBACK_BODY_HEIGHT;
	}

	/**
	 * WHAT: Where a pop over an actor starts, in local units: just above its head.
	 * FUNCTION: Its logical height (or FALLBACK_HEIGHT if unknown) plus POP_GAP.
	 * WHY: A fixed height would put pops inside big monsters and float them far over small ones.
	 * PRE: actor isn't null.
	 * POST: Nothing changes.
	 * RETURN: the height
	 * THROWS: Nothing.
	 */
	private static int popHeight(Actor actor)
	{
		int tall = actor.getLogicalHeight();
		return (tall > 0 ? tall : FALLBACK_HEIGHT) + POP_GAP;
	}

	/**
	 * WHAT: A colour setting as 0xRRGGBB.
	 * FUNCTION: c.getRGB() & RGB_MASK drops the alpha; an empty setting gives FALLBACK_COLOUR.
	 * WHY: Particles store colours as plain numbers.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	private static int rgb(Color c)
	{
		return c == null ? FALLBACK_COLOUR : c.getRGB() & RGB_MASK;
	}

	/**
	 * WHAT: The Effect size as a multiplier.
	 * FUNCTION: config.effectSize() clamped to MIN_EFFECT_SIZE..MAX_EFFECT_SIZE, divided by PERCENT.
	 * WHY: A hand-edited settings file could hold anything.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the multiplier, 0.25 to 3
	 * THROWS: Nothing.
	 */
	private double effectSize()
	{
		int clamped = Math.max(ImmersiveHitsplatsConfig.MIN_EFFECT_SIZE, Math.min(ImmersiveHitsplatsConfig.MAX_EFFECT_SIZE,
			config.effectSize()));
		return clamped / PERCENT;
	}

	/**
	 * WHAT: The worldview an actor is in.
	 * FUNCTION: actor.getWorldView(), or the top-level one if that's null.
	 * WHY: On a boat everything belongs to the boat's worldview, and effects must be placed in it.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the worldview
	 * THROWS: Nothing.
	 */
	private WorldView viewOf(Actor actor)
	{
		WorldView wv = actor == null ? null : actor.getWorldView();
		return wv != null ? wv : client.getTopLevelWorldView();
	}

	/**
	 * WHAT: Now, in seconds.
	 * FUNCTION: System.nanoTime() / 1e9.
	 * WHY: Pops are timed in seconds on the same clock the overlay draws with.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: seconds since some fixed point
	 * THROWS: Nothing.
	 */
	private static double seconds()
	{
		return System.nanoTime() / SplatOverlay.NANOS_PER_SECOND;
	}
}
