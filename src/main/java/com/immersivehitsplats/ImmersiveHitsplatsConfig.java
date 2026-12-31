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

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

/**
 * WHAT: Immersive Hitsplats' settings.
 * FUNCTION: Each method is one setting in RuneLite's settings panel, with its default value; @ConfigSection groups
 * them into Gains, Hitsplats, Look and Panel.
 * WHY: Everyone likes a different amount of sparkle, so every effect can be turned off and recoloured.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@ConfigGroup(ImmersiveHitsplatsConfig.CONFIG_GROUP)
public interface ImmersiveHitsplatsConfig extends Config
{
	/** The settings group name. Never change it after release, or everyone's settings reset. */
	String CONFIG_GROUP = "immersivehitsplats";
	/** The Effect size slider's ends, in percent. */
	int MIN_EFFECT_SIZE = 25;
	int MAX_EFFECT_SIZE = 300;
	/** Effect size starts at normal: 100%. */
	int DEFAULT_EFFECT_SIZE = 100;
	/** The Text height slider's ends, in pixels. It starts at the lowest: just over your head. */
	int MIN_GAIN_HEIGHT = 0;
	int MAX_GAIN_HEIGHT = 100;
	/** HP comes back 1 point at a time on its own, so gains start popping at 2. */
	int DEFAULT_SMALLEST_GAIN = 2;
	/** A hit of this much or more is a big hit. */
	int DEFAULT_BIG_HIT = 40;
	/** With Edge pulse on: a hit on you of at least this much pulses red. */
	int DEFAULT_EDGE_HIT = 20;
	/** With Edge pulse on: an HP gain of at least this much pulses green. */
	int DEFAULT_EDGE_HEAL = 10;

	/**
	 * WHAT: How pops move.
	 * FUNCTION: RISE floats straight up; ARC drifts to one side and falls, like the floating numbers in many MMOs.
	 * toString() gives the name shown in the settings and the panel.
	 * WHY: Some people like a calm rise, some like numbers that fly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum PopStyle
	{
		RISE("Rise"), ARC("Arc");

		private final String label;

		/**
		 * WHAT: Makes a style with its shown name.
		 * FUNCTION: Stores label.
		 * WHY: The settings dropdown and the panel show the friendly name.
		 * PRE: label isn't null.
		 * POST: The style exists.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		PopStyle(String label)
		{
			this.label = label;
		}

		/**
		 * WHAT: The style's shown name.
		 * FUNCTION: return label;
		 * WHY: RuneLite's settings show an enum by its toString().
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the name, like "Arc"
		 * THROWS: Nothing.
		 */
		@Override
		public String toString()
		{
			return label;
		}
	}

	@ConfigSection(name = "Gains", description = "Pops over your head when your HP or Prayer goes up", position = 0)
	String gainSection = "gains";

	@ConfigSection(name = "Hitsplats", description = "Effects for poison, venom, burn, bleed, disease, max hits and big hits", position = 1)
	String splatSection = "hitsplats";

	@ConfigSection(name = "Look", description = "Size, colours and the ring on the ground", position = 2)
	String lookSection = "look";

	@ConfigSection(name = "Panel", description = "The sidebar panel", position = 3)
	String panelSection = "panel";

	/**
	 * WHAT: The "HP gains" setting.
	 * FUNCTION: On shows "+10 HP" over you, with a few motes, when your HP goes up.
	 * WHY: Eating and drinking deserve a little moment.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "hpGains", name = "HP gains", description = "Shows \"+10 HP\" over you when your HP goes up, from food, potions or anything else", section = gainSection, position = 0)
	default boolean hpGains()
	{
		return true;
	}

	/**
	 * WHAT: The "Prayer gains" setting.
	 * FUNCTION: On shows "+7 Prayer" over you when your Prayer goes up.
	 * WHY: Prayer sips and altars deserve a moment too.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "prayerGains", name = "Prayer gains", description = "Shows \"+7 Prayer\" over you when your Prayer goes up, from potions, altars or anything else", section = gainSection, position = 1)
	default boolean prayerGains()
	{
		return true;
	}

	/**
	 * WHAT: The "Gain words" setting.
	 * FUNCTION: On shows the stat's name after the number ("+6 Prayer"); off shows just the number ("+6").
	 * WHY: Some players find the bare number cleaner; the pop's colour still says which stat it was.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when the words show
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "gainWords", name = "Gain words",
		description = "Shows \"HP\" or \"Prayer\" after the number. Off shows just \"+6\" in the stat's colour.",
		section = gainSection, position = 2)
	default boolean gainWords()
	{
		return true;
	}

	/**
	 * WHAT: The "Smallest gain" setting.
	 * FUNCTION: Gains smaller than this don't pop.
	 * WHY: HP comes back 1 point at a time on its own; most people won't want a pop for that.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the smallest gain that pops
	 * THROWS: Nothing.
	 */
	@Range(min = 1)
	@ConfigItem(keyName = "smallestGain", name = "Smallest gain",
		description = "Gains smaller than this don't pop. 2 skips HP coming back on its own; set 1 to see every point.",
		section = gainSection, position = 3)
	default int smallestGain()
	{
		return DEFAULT_SMALLEST_GAIN;
	}

	/** How many pixels higher the +HP and +Prayer words sit. The MAX pop stays where it is. */
	@Range(min = MIN_GAIN_HEIGHT, max = MAX_GAIN_HEIGHT)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "gainHeight",
		name = "Text height",
		description = "Moves the +HP and +Prayer text higher. 15 clears your health bar, 40 clears a protection prayer"
			+ " icon too. Also a slider in the sidebar panel.",
		section = gainSection,
		position = 4
	)
	default int gainHeight()
	{
		return MIN_GAIN_HEIGHT;
	}

	/**
	 * WHAT: The "Poison" setting.
	 * FUNCTION: On plays green bubbles on a poison splat.
	 * WHY: Not everyone wants every effect.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "poisonEffects", name = "Poison", description = "Green bubbles rise from a poison splat", section = splatSection, position = 3)
	default boolean poisonEffects()
	{
		return true;
	}

	/**
	 * WHAT: The "Venom" setting.
	 * FUNCTION: On plays dark drips and bubbles on a venom splat.
	 * WHY: Not everyone wants every effect.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "venomEffects", name = "Venom", description = "Dark drips, bubbles and a wisp of smoke on a venom splat", section = splatSection, position = 4)
	default boolean venomEffects()
	{
		return true;
	}

	/**
	 * WHAT: The "Burn" setting.
	 * FUNCTION: On plays embers and smoke on a burn splat.
	 * WHY: Not everyone wants every effect.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "burnEffects",
		name = "Burn",
		description = "Glowing embers on a burn splat, with small flames in the HD look",
		section = splatSection,
		position = 5
	)
	default boolean burnEffects()
	{
		return true;
	}

	/**
	 * WHAT: The "Bleed and disease" setting.
	 * FUNCTION: On plays a red spatter on bleed and yellow bubbles on disease.
	 * WHY: The rarer damage-over-time splats get effects too.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "bleedEffects",
		name = "Bleed and disease",
		description = "A red spatter on bleed splats and sickly yellow bubbles or puffs on disease splats",
		section = splatSection,
		position = 6
	)
	default boolean bleedEffects()
	{
		return true;
	}

	/**
	 * WHAT: The "Max hits" setting.
	 * FUNCTION: On plays sparks, stars, a flash and a ring when you roll your max hit.
	 * WHY: Your max hit is the best moment in a fight.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "maxHitEffects",
		name = "Max hits",
		description = "A bright burst of sparks when you hit your max, with a ring on the ground if Ground rings is on",
		section = splatSection,
		position = 7
	)
	default boolean maxHitEffects()
	{
		return true;
	}

	/**
	 * WHAT: The "Ignore thrall max hits" setting.
	 * FUNCTION: On plays nothing for your thrall's max hits, and leaves them out of the session's count.
	 * WHY: A thrall often hits its max of 1 to 3, which takes away from your own.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "ignoreThralls",
		name = "Ignore thrall max hits",
		description = "While your thrall is out, max hits of 3 or less get no effect and aren't counted",
		section = splatSection,
		position = 8
	)
	default boolean ignoreThralls()
	{
		return true;
	}

	/**
	 * WHAT: The "MAX pop" setting.
	 * FUNCTION: On shows "MAX" over the target too, punching in big and shaking like a critical hit.
	 * WHY: Some people like the words, some just the sparks.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "maxHitPop", name = "MAX pop", description = "Shows \"MAX\" over the target with the max hit effect, punching in big like a critical hit", section = splatSection, position = 8)
	default boolean maxHitPop()
	{
		return true;
	}

	/**
	 * WHAT: The "Big hit from" setting.
	 * FUNCTION: A hit of at least this much gets a smaller burst of sparks. 0 turns it off.
	 * WHY: Big hits that aren't your max still feel good.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the damage that counts as big
	 * THROWS: Nothing.
	 */
	@Range(min = 0)
	@ConfigItem(keyName = "bigHitFrom", name = "Big hit from", description = "A hit of at least this much gets a burst of sparks. 0 turns it off.", section = splatSection, position = 9)
	default int bigHitFrom()
	{
		return DEFAULT_BIG_HIT;
	}

	/**
	 * WHAT: The "On you" setting.
	 * FUNCTION: On plays hitsplat effects on your own character.
	 * WHY: Some people only want effects on what they're fighting.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "onYou", name = "On you", description = "Hitsplat effects on your own character", section = splatSection, position = 10)
	default boolean onYou()
	{
		return true;
	}

	/**
	 * WHAT: The "On your target" setting.
	 * FUNCTION: On plays hitsplat effects on what you're fighting and on anything you hit.
	 * WHY: Some people only want effects on themselves. Effects on other players are always off in PvP areas, so
	 * they can't help anyone in a fight.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "onTarget", name = "On your target", description = "Hitsplat effects on what you're fighting and anything you hit. Other players' fights are left alone, and effects on other players are off in PvP areas.", section = splatSection, position = 11)
	default boolean onTarget()
	{
		return true;
	}

	/**
	 * WHAT: The "Edge pulse" setting.
	 * FUNCTION: On tints the edges of the game view for a moment: red for a big hit on you, green for a big heal, and
	 * the poison, venom or burn colour when those hit you. Off by default.
	 * WHY: It adds a sense of impact without touching any hitsplat. It's off by default because not everyone wants the
	 * screen to change colour, and it never flashes faster than EdgePulseOverlay allows.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "edgePulse", name = "Edge pulse", description = "Softly tints the edges of the game view: red for a big hit on you, green for a big heal, and the poison, venom or burn colour. Off by default.", section = splatSection, position = 12)
	default boolean edgePulse()
	{
		return false;
	}

	/**
	 * WHAT: The "Pulse on hits from" setting.
	 * FUNCTION: With Edge pulse on, a hit on you of at least this much pulses red.
	 * WHY: Small hits happen all the time; only the ones that hurt should pulse.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the damage that pulses
	 * THROWS: Nothing.
	 */
	@Range(min = 1)
	@ConfigItem(keyName = "edgeHitFrom", name = "Pulse on hits from", description = "With Edge pulse on, a hit on you of at least this much pulses red", section = splatSection, position = 13)
	default int edgeHitFrom()
	{
		return DEFAULT_EDGE_HIT;
	}

	/**
	 * WHAT: The "Pulse on heals from" setting.
	 * FUNCTION: With Edge pulse on, an HP gain of at least this much pulses green.
	 * WHY: Eating a shark should be felt; HP ticking back up shouldn't.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the heal that pulses
	 * THROWS: Nothing.
	 */
	@Range(min = 1)
	@ConfigItem(keyName = "edgeHealFrom", name = "Pulse on heals from", description = "With Edge pulse on, an HP gain of at least this much pulses green", section = splatSection, position = 14)
	default int edgeHealFrom()
	{
		return DEFAULT_EDGE_HEAL;
	}

	/**
	 * WHAT: The "Effect size" setting.
	 * FUNCTION: Every effect is scaled by this percent.
	 * WHY: Some people want a whisper, some want fireworks.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the size in percent
	 * THROWS: Nothing.
	 */
	@Range(min = MIN_EFFECT_SIZE, max = MAX_EFFECT_SIZE)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "effectSize", name = "Effect size", description = "How big every effect is, from 25% to 300%. Also a slider in the sidebar panel.", section = lookSection, position = 15)
	default int effectSize()
	{
		return DEFAULT_EFFECT_SIZE;
	}

	/**
	 * WHAT: The "Pop style" setting.
	 * FUNCTION: Rise floats pops straight up; Arc drifts them to one side and lets them fall.
	 * WHY: Some people like a calm rise, some like numbers that fly. Also buttons in the panel.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the style
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "popStyle", name = "Pop style", description = "How +HP, +Prayer and MAX pops move: Rise floats straight up, Arc drifts to one side and falls. Also buttons in the panel.", section = lookSection, position = 16)
	default PopStyle popStyle()
	{
		return PopStyle.RISE;
	}

	/**
	 * WHAT: The "HP colour" setting.
	 * FUNCTION: The colour of HP pops and their motes.
	 * WHY: Colours are personal.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "hpColour", name = "HP colour", description = "The colour of HP gain pops and their sparkle", section = lookSection, position = 17)
	default Color hpColour()
	{
		return new Color(0x6BE36B);
	}

	/**
	 * WHAT: The "Prayer colour" setting.
	 * FUNCTION: The colour of Prayer pops and their motes.
	 * WHY: Colours are personal.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "prayerColour", name = "Prayer colour", description = "The colour of Prayer gain pops and their sparkle", section = lookSection, position = 18)
	default Color prayerColour()
	{
		return new Color(0x5ED8F0);
	}

	/**
	 * WHAT: The "Max hit colour" setting.
	 * FUNCTION: The colour of max hit and big hit effects.
	 * WHY: Colours are personal.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "maxHitColour", name = "Max hit colour", description = "The colour of max hit and big hit effects", section = lookSection, position = 19)
	default Color maxHitColour()
	{
		return new Color(0xFF4A3A);
	}

	/**
	 * WHAT: The "Ground rings" setting.
	 * FUNCTION: On lets the max hit ring spread across the ground. Off by default in this plugin.
	 * WHY: Hits happen constantly in combat, so rings stay off unless you want them; the whole Immersive series has
	 * this switch.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "groundRings", name = "Ground rings", description = "The ring that spreads across the ground on a max hit. Off by default; everything else still plays.", section = lookSection, position = 20)
	default boolean groundRings()
	{
		return false;
	}

	/**
	 * WHAT: The "HD look" setting.
	 * FUNCTION: On, every effect hugs the edge of its hitsplat and is made with the game's own effects. Off brings back
	 * the original look. It's also the button at the top of the panel.
	 * WHY: Some people like it how it was.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "hdLook",
		name = "HD look",
		description = "Effects that hug the hitsplat, made with the game's own effects. Off is the original look",
		section = lookSection,
		position = 21
	)
	default boolean hdLook()
	{
		return true;
	}

	/**
	 * WHAT: The "Sidebar panel" setting.
	 * FUNCTION: On shows the plugin's button in RuneLite's sidebar.
	 * WHY: Some people keep their sidebar tidy.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "showPanel",
		name = "Sidebar panel",
		description = "Show the Immersive Hitsplats panel, with the sliders, previews, Report bug and Suggest",
		section = panelSection,
		position = 22
	)
	default boolean showPanel()
	{
		return true;
	}
}
