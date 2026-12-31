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

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.text.NumberFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.LinkBrowser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: The sidebar panel, in four cards: Session (what you've healed and hit), Look (size, text height and ground
 * rings), Effects (a switch for each effect) and Preview (a button for every effect), then Report bug and Suggest.
 * FUNCTION: The constructor stacks a header, the button that switches between the HD and the original look, and the
 * four cards made by card(). Switches and the sliders save straight
 * to RuneLite's settings with configManager.setConfiguration(), and refresh() makes them agree when a setting changes
 * elsewhere. showSession() fills in the Session numbers the plugin sends. The panel never reads the game; the
 * Preview and Reset buttons ask the plugin, which hops to the client thread itself.
 * WHY: Everything you'd want while playing is one click away, grouped so it reads at a glance, and every effect can
 * be seen without waiting for it.
 * PRE: Built on the Swing thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
class SplatPanel extends PluginPanel
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(SplatPanel.class);

	/** The page for a new GitHub issue on this plugin. */
	private static final String ISSUES_LINK = "https://github.com/AoceanP/immersive-hitsplats/issues/new";
	/** The darker colour behind buttons. */
	private static final Color BUTTON_COLOUR = new Color(22, 22, 22);
	/** A button under the mouse. */
	private static final Color HOVER_COLOUR = new Color(44, 44, 44);
	/** The chosen Pop style's button. */
	private static final Color CHOSEN_COLOUR = new Color(62, 82, 58);
	/** Labels and small print. */
	private static final Color SUBTLE_COLOUR = new Color(140, 140, 140);
	/** How round the button and card corners are. */
	private static final int BUTTON_ROUND = 8;
	private static final int CARD_ROUND = 10;
	/** Space around the panel's edge, inside a card, between cards and between rows, in pixels. */
	private static final int EDGE_GAP = 10;
	private static final int CARD_PAD = 8;
	private static final int CARD_GAP = 8;
	private static final int ROW_GAP = 5;
	private static final int BUTTON_GAP = 4;
	/** Padding inside a button, top and bottom then left and right. */
	private static final int BUTTON_PAD_Y = 4;
	private static final int BUTTON_PAD_X = 3;
	/** How wide the colour bar on a preview button is, in pixels. */
	private static final int ACCENT_WIDTH = 3;
	/** The Effect size slider moves in steps of this many percent, and Text height in steps of this many pixels. */
	private static final int SIZE_STEP = 5;
	private static final int HEIGHT_STEP = 1;
	/** A switch that's on, and one that's off: the same colours as Immersive Skilling's panel. */
	private static final Color ON_COLOUR = new Color(96, 220, 140);
	private static final Color OFF_COLOUR = new Color(70, 70, 70);
	/** A switch's size, the height of its track, and the gap around its knob, in pixels. */
	private static final int SWITCH_WIDTH = 28;
	private static final int SWITCH_HEIGHT = 16;
	private static final int TRACK_HEIGHT = 14;
	private static final int KNOB_GAP = 2;
	/** Halving a gap centres something in it; doubling KNOB_GAP covers both sides of the knob. */
	private static final int HALVES = 2;
	/** The header has two rows: the title and the "Visual only" line. */
	private static final int TITLE_ROWS = 2;

	/** Every switch, by its setting's key, so refresh() can make each agree with the settings. */
	private final Map<String, Toggle> switches = new LinkedHashMap<>();
	/** How each switch reads its setting. */
	private final Map<String, Predicate<ImmersiveHitsplatsConfig>> readers = new LinkedHashMap<>();
	private final ImmersiveHitsplatsConfig config;
	private final ConfigManager configManager;
	private final JSlider sizeBar;
	private final JSlider heightBar;
	/** Switches between the HD look and the original one. */
	private final JLabel lookButton;
	private final JLabel healedValue = value();
	private final JLabel restoredValue = value();
	private final JLabel maxHitsValue = value();
	private final JLabel biggestValue = value();
	/** The Pop style buttons, in PopStyle order, so refresh() can show which is chosen. */
	private final RoundLabel[] styleButtons = new RoundLabel[ImmersiveHitsplatsConfig.PopStyle.values().length];
	// True while refresh() moves the sliders, so they don't save the values straight back.
	private boolean refreshing;

	/**
	 * WHAT: Builds the panel.
	 * FUNCTION: super(true) lets RuneLite scroll it when the window is too short. A DynamicGridLayout stacks the
	 * header, the look button and four cards. The look button turns HD look on or off. Session has four label and value
	 * rows and a Reset button (plugin::resetSession). Look has the Effect size and Text height sliders, the Pop style
	 * buttons and the Ground rings switch. Effects has a switch for each effect, including Edge pulse. Preview has
	 * buttons in three groups: Gains (plugin::previewHp, plugin::previewPrayer), Damage over time and Hits
	 * (plugin.previewSplat(), plugin::previewPulse). Last come Report bug and Suggest, which open their links.
	 * WHY: Built once when the plugin starts.
	 * PRE: Swing thread. plugin is the running plugin.
	 * POST: The panel is ready to show in the sidebar.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	SplatPanel(ImmersiveHitsplatsPlugin plugin, ImmersiveHitsplatsConfig config, ConfigManager configManager)
	{
		super(true);
		setBorder(BorderFactory.createEmptyBorder());
		this.config = config;
		this.configManager = configManager;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JPanel stack = new JPanel(new DynamicGridLayout(0, 1, 0, CARD_GAP));
		stack.setBackground(ColorScheme.DARK_GRAY_COLOR);
		stack.setBorder(BorderFactory.createEmptyBorder(EDGE_GAP, EDGE_GAP, EDGE_GAP, EDGE_GAP));

		JPanel titles = new JPanel(new GridLayout(TITLE_ROWS, 1));
		titles.setOpaque(false);
		titles.add(label("Immersive Hitsplats", Color.WHITE, true));
		titles.add(label("Visual only. Only you can see it.", SUBTLE_COLOUR, false));
		stack.add(titles);

		lookButton = button("", null, "Switches between the HD look and the original one. Nothing else changes",
			() -> configManager.setConfiguration(ImmersiveHitsplatsConfig.CONFIG_GROUP, "hdLook", !config.hdLook()));
		showLook(config.hdLook());
		stack.add(lookButton);

		showSession(0, 0, 0, 0);
		stack.add(card("Session",
			valueRow("HP healed", healedValue),
			valueRow("Prayer restored", restoredValue),
			valueRow("Max hits", maxHitsValue),
			valueRow("Biggest hit", biggestValue),
			button("Reset", null, "Starts the session counts again from zero", plugin::resetSession)));

		sizeBar = new JSlider(ImmersiveHitsplatsConfig.MIN_EFFECT_SIZE, ImmersiveHitsplatsConfig.MAX_EFFECT_SIZE,
			clampSize(config.effectSize()));
		heightBar = new JSlider(ImmersiveHitsplatsConfig.MIN_GAIN_HEIGHT, ImmersiveHitsplatsConfig.MAX_GAIN_HEIGHT,
			clampHeight(config.gainHeight()));
		stack.add(card("Look",
			slider("Effect size", "How big every effect is", "effectSize", sizeBar, SIZE_STEP, "%"),
			slider("Text height", "Moves the +HP and +Prayer text higher. 15 clears your health bar",
				"gainHeight", heightBar, HEIGHT_STEP, " px"),
			label("Pop style", SUBTLE_COLOUR, false),
			styleRow(),
			switchRow("Ground rings", "Show or hide the max hit ring on the ground", "groundRings",
				ImmersiveHitsplatsConfig::groundRings)));

		stack.add(card("Effects",
			switchRow("HP gains", "\"+10 HP\" over you when your HP goes up", "hpGains", ImmersiveHitsplatsConfig::hpGains),
			switchRow("Prayer gains", "\"+7 Prayer\" over you when your Prayer goes up", "prayerGains",
				ImmersiveHitsplatsConfig::prayerGains),
			switchRow("Poison", "Green bubbles on a poison splat", "poisonEffects", ImmersiveHitsplatsConfig::poisonEffects),
			switchRow("Venom", "Dark drips and bubbles on a venom splat", "venomEffects", ImmersiveHitsplatsConfig::venomEffects),
			switchRow("Burn", "Glowing embers on a burn splat, with small flames in the HD look", "burnEffects",
				ImmersiveHitsplatsConfig::burnEffects),
			switchRow("Bleed and disease", "A red spatter on bleed, sickly yellow bubbles or puffs on disease",
				"bleedEffects", ImmersiveHitsplatsConfig::bleedEffects),
			switchRow("Max hits", "A bright burst of sparks when you hit your max", "maxHitEffects",
				ImmersiveHitsplatsConfig::maxHitEffects),
			switchRow("Ignore thralls", "Skips your thrall's max hits, in the count too", "ignoreThralls",
				ImmersiveHitsplatsConfig::ignoreThralls),
			switchRow("On you", "Hitsplat effects on your own character", "onYou", ImmersiveHitsplatsConfig::onYou),
			switchRow("On your target", "Hitsplat effects on what you're fighting", "onTarget",
				ImmersiveHitsplatsConfig::onTarget),
			switchRow("Edge pulse", "Softly tints the edges of the game view for big hits on you, big heals and damage over time",
				"edgePulse", ImmersiveHitsplatsConfig::edgePulse)));

		Color hp = config.hpColour();
		Color prayer = config.prayerColour();
		Color hit = config.maxHitColour();
		stack.add(card("Preview",
			label("Gains", SUBTLE_COLOUR, false),
			row(button("+HP", hp, "Shows an HP gain over you, like eating a shark", plugin::previewHp),
				button("+Prayer", prayer, "Shows a Prayer gain over you, like a prayer potion sip", plugin::previewPrayer)),
			label("Damage over time", SUBTLE_COLOUR, false),
			row(splatButton(plugin, "Poison", Effects.POISON_COLOUR, "Plays the poison effect on you", Hitsplats.Kind.POISON),
				splatButton(plugin, "Venom", Effects.VENOM_COLOUR, "Plays the venom effect on you", Hitsplats.Kind.VENOM),
				splatButton(plugin, "Burn", Effects.BURN_GLOW_COLOUR, "Plays the burn effect on you", Hitsplats.Kind.BURN)),
			row(splatButton(plugin, "Bleed", Effects.BLEED_COLOUR, "Plays the bleed effect on you", Hitsplats.Kind.BLEED),
				splatButton(plugin, "Disease", Effects.DISEASE_COLOUR, "Plays the disease effect on you", Hitsplats.Kind.DISEASE)),
			label("Hits", SUBTLE_COLOUR, false),
			row(button("Max hit", hit, "Plays the max hit effect one tile east of you",
					() -> plugin.previewSplat(Hitsplats.Kind.MAX_HIT)),
				button("Big hit", hit, "Plays the big hit effect one tile east of you",
					() -> plugin.previewSplat(Hitsplats.Kind.BIG_HIT)),
				button("Edge pulse", new Color(ImmersiveHitsplatsPlugin.HIT_PULSE_COLOUR),
					"Shows the edge pulse a big hit on you gives, even while Edge pulse is off", plugin::previewPulse))));

		stack.add(row(
			button("Report bug", null, "Opens the plugin's GitHub page to report a bug", () -> LinkBrowser.browse(bugLink())),
			button("Suggest", null, "Opens the plugin's GitHub page to suggest an idea",
				() -> LinkBrowser.browse(ISSUES_LINK + "?labels=enhancement"))));

		add(stack, BorderLayout.NORTH);
	}

	/**
	 * WHAT: The words on the look button.
	 * FUNCTION: With the HD look on it offers the original look, and the other way round.
	 * WHY: They say what pressing it does.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the words
	 * THROWS: Nothing.
	 */
	static String lookText(boolean hd)
	{
		return hd ? "Use original look" : "Use HD look";
	}

	/**
	 * WHAT: Makes the look button match the setting.
	 * FUNCTION: setText() with the words from lookText().
	 * WHY: The setting can also be changed in RuneLite's own settings.
	 * PRE: Swing thread.
	 * POST: The button says what pressing it does now.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void showLook(boolean hd)
	{
		lookButton.setText(lookText(hd));
	}

	/**
	 * WHAT: A rounded card with a bold title and its rows stacked under it.
	 * FUNCTION: A RoundPanel in ColorScheme.DARKER_GRAY_COLOR, CARD_PAD inside, rows ROW_GAP apart.
	 * WHY: Cards group the panel into parts you can find at a glance.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the card
	 * THROWS: Nothing.
	 */
	private static JPanel card(String title, JComponent... rows)
	{
		JPanel card = new RoundPanel(CARD_ROUND);
		card.setLayout(new DynamicGridLayout(0, 1, 0, ROW_GAP));
		card.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		card.setBorder(BorderFactory.createEmptyBorder(CARD_PAD, CARD_PAD, CARD_PAD, CARD_PAD));
		card.add(label(title, Color.WHITE, true));
		for (JComponent row : rows)
		{
			card.add(row);
		}
		return card;
	}

	/**
	 * WHAT: A label on the left and its value on the right.
	 * FUNCTION: A BorderLayout with the name WEST and value EAST.
	 * WHY: The Session numbers read like a list: name, then number.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private static JPanel valueRow(String name, JLabel value)
	{
		JPanel row = new JPanel(new BorderLayout());
		row.setOpaque(false);
		row.add(label(name, SUBTLE_COLOUR, false), BorderLayout.WEST);
		row.add(value, BorderLayout.EAST);
		return row;
	}

	/**
	 * WHAT: An empty white value label for a Session row.
	 * FUNCTION: label("", Color.WHITE, false).
	 * WHY: showSession() fills it in.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the label
	 * THROWS: Nothing.
	 */
	private static JLabel value()
	{
		return label("", Color.WHITE, false);
	}

	/**
	 * WHAT: Shows the Session numbers.
	 * FUNCTION: Each is written with thousands separators; HP and Prayer get their short names after, and a biggest
	 * hit of 0 reads "None yet".
	 * WHY: The plugin counts as you play and sends the totals here.
	 * PRE: Swing thread. Every number is 0 or more.
	 * POST: The four values show.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void showSession(long healed, long restored, int maxHits, int biggest)
	{
		NumberFormat f = NumberFormat.getIntegerInstance(Locale.ROOT);
		f.setGroupingUsed(true);
		healedValue.setText(f.format(healed) + " " + ImmersiveHitsplatsPlugin.HP_NAME);
		restoredValue.setText(f.format(restored) + " " + ImmersiveHitsplatsPlugin.PRAYER_NAME);
		maxHitsValue.setText(f.format(maxHits));
		biggestValue.setText(biggest > 0 ? f.format(biggest) : "None yet");
	}

	/**
	 * WHAT: The text a Session value shows, for tests.
	 * FUNCTION: Picks the label by row: 0 healed, 1 restored, 2 max hits, anything else biggest hit.
	 * WHY: Tests check showSession() writes the numbers the way people read them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the text
	 * THROWS: Nothing.
	 */
	String sessionText(int row)
	{
		JLabel[] all = {healedValue, restoredValue, maxHitsValue, biggestValue};
		return all[Math.max(0, Math.min(all.length - 1, row))].getText();
	}

	/**
	 * WHAT: A slider with its name and value above it.
	 * FUNCTION: Moving it shows the value rounded to step with its unit, and saves it to key when you let go, unless
	 * refresh() is the one moving it.
	 * WHY: Setting a size or a height while watching it is much easier than typing a number.
	 * PRE: Swing thread. key is the whole number setting that bar shows, and step is more than 0.
	 * POST: Nothing changes until it's moved.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private JPanel slider(String name, String tooltip, String key, JSlider bar, int step, String unit)
	{
		JLabel value = value();
		JPanel row = new JPanel(new BorderLayout(0, BUTTON_GAP));
		row.setOpaque(false);
		JPanel top = new JPanel(new BorderLayout());
		top.setOpaque(false);
		top.add(label(name, SUBTLE_COLOUR, false), BorderLayout.WEST);
		top.add(value, BorderLayout.EAST);
		row.add(top, BorderLayout.NORTH);
		value.setText(bar.getValue() + unit);
		bar.setOpaque(false);
		bar.setToolTipText(tooltip);
		bar.addChangeListener(e ->
		{
			try
			{
				int v = Math.round(bar.getValue() / (float) step) * step;
				value.setText(v + unit);
				if (!bar.getValueIsAdjusting() && !refreshing)
				{
					configManager.setConfiguration(ImmersiveHitsplatsConfig.CONFIG_GROUP, key, v);
				}
			}
			catch (RuntimeException ex)
			{
				LOG.debug("Slider {} failed", key, ex);
			}
		});
		row.add(bar, BorderLayout.CENTER);
		return row;
	}

	/**
	 * WHAT: An effect size kept inside the slider's ends.
	 * FUNCTION: Clamps to MIN_EFFECT_SIZE..MAX_EFFECT_SIZE.
	 * WHY: A hand-edited settings file can hold any number, and JSlider throws if it's out of range.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the clamped size
	 * THROWS: Nothing.
	 */
	private static int clampSize(int size)
	{
		return Math.max(ImmersiveHitsplatsConfig.MIN_EFFECT_SIZE, Math.min(ImmersiveHitsplatsConfig.MAX_EFFECT_SIZE, size));
	}

	/** A text height kept inside the slider's ends, for the same reason. */
	private static int clampHeight(int height)
	{
		return Math.max(ImmersiveHitsplatsConfig.MIN_GAIN_HEIGHT,
			Math.min(ImmersiveHitsplatsConfig.MAX_GAIN_HEIGHT, height));
	}

	/**
	 * WHAT: The Pop style buttons, one per PopStyle, side by side.
	 * FUNCTION: Each saves its style to popStyle with configManager.setConfiguration() and shows itself as chosen with
	 * showStyle(). The current setting starts chosen.
	 * WHY: Quicker than the settings dropdown, and both choices are visible at once.
	 * PRE: Swing thread.
	 * POST: Nothing changes until one is clicked.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private JPanel styleRow()
	{
		ImmersiveHitsplatsConfig.PopStyle[] styles = ImmersiveHitsplatsConfig.PopStyle.values();
		JComponent[] parts = new JComponent[styles.length];
		for (int i = 0; i < styles.length; i++)
		{
			ImmersiveHitsplatsConfig.PopStyle style = styles[i];
			String tip = style == ImmersiveHitsplatsConfig.PopStyle.ARC ? "Pops drift to one side and fall"
				: "Pops float straight up";
			RoundLabel b = (RoundLabel) button(style.toString(), null, tip, () ->
			{
				configManager.setConfiguration(ImmersiveHitsplatsConfig.CONFIG_GROUP, "popStyle", style.name());
				showStyle(style);
			});
			styleButtons[i] = b;
			parts[i] = b;
		}
		showStyle(config.popStyle());
		return row(parts);
	}

	/**
	 * WHAT: Shows which Pop style is chosen.
	 * FUNCTION: The chosen style's button rests in CHOSEN_COLOUR, the others in BUTTON_COLOUR. A null style (a broken
	 * settings file) is shown as RISE, the default.
	 * WHY: You can see the current choice at a glance.
	 * PRE: Swing thread.
	 * POST: The buttons show the choice.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void showStyle(ImmersiveHitsplatsConfig.PopStyle chosen)
	{
		ImmersiveHitsplatsConfig.PopStyle shown = chosen != null ? chosen : ImmersiveHitsplatsConfig.PopStyle.RISE;
		for (int i = 0; i < styleButtons.length; i++)
		{
			if (styleButtons[i] != null)
			{
				styleButtons[i].setResting(ImmersiveHitsplatsConfig.PopStyle.values()[i] == shown ? CHOSEN_COLOUR : BUTTON_COLOUR);
			}
		}
	}

	/**
	 * WHAT: Whether a Pop style button shows as chosen, for tests.
	 * FUNCTION: Compares that button's resting colour with CHOSEN_COLOUR.
	 * WHY: Tests check the buttons follow the setting.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when that style shows as chosen
	 * THROWS: Nothing.
	 */
	boolean isStyleChosen(ImmersiveHitsplatsConfig.PopStyle style)
	{
		RoundLabel b = styleButtons[style.ordinal()];
		return b != null && CHOSEN_COLOUR.equals(b.getResting());
	}

	/**
	 * WHAT: A row with a setting's name on the left and an on/off switch on the right.
	 * FUNCTION: The switch starts at read(config). Clicking it saves the opposite to key with
	 * configManager.setConfiguration(), the same setting as in RuneLite's settings, and flips to match. The switch
	 * and reader are kept so refresh() can update it.
	 * WHY: Turning an effect off mid-fight shouldn't mean digging through the settings.
	 * PRE: Swing thread. key is one of the config's boolean keys and read reads that same setting.
	 * POST: Nothing changes until you click it.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private JPanel switchRow(String name, String tooltip, String key, Predicate<ImmersiveHitsplatsConfig> read)
	{
		Toggle toggle = new Toggle();
		toggle.setOn(read.test(config));
		toggle.setToolTipText(tooltip);
		toggle.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseReleased(MouseEvent e)
			{
				try
				{
					boolean on = !read.test(config);
					configManager.setConfiguration(ImmersiveHitsplatsConfig.CONFIG_GROUP, key, on);
					toggle.setOn(on);
				}
				catch (RuntimeException ex)
				{
					LOG.debug("Switch {} failed", key, ex);
				}
			}
		});
		switches.put(key, toggle);
		readers.put(key, read);
		JPanel row = new JPanel(new BorderLayout(ROW_GAP, 0));
		row.setOpaque(false);
		JLabel text = label(name, SUBTLE_COLOUR, false);
		text.setToolTipText(tooltip);
		row.add(text, BorderLayout.CENTER);
		row.add(toggle, BorderLayout.EAST);
		return row;
	}

	/**
	 * WHAT: Makes every switch and slider agree with the settings.
	 * FUNCTION: Each switch is set from its reader, the look button from config.hdLook(), the Pop style buttons from
	 * config.popStyle(), and the sliders from config.effectSize() and config.gainHeight(), with refreshing on so they
	 * don't save the values straight back.
	 * WHY: Settings can change in RuneLite's own settings panel; the plugin calls this so both agree.
	 * PRE: Swing thread.
	 * POST: The panel shows the current settings.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void refresh()
	{
		for (Map.Entry<String, Toggle> e : switches.entrySet())
		{
			e.getValue().setOn(readers.get(e.getKey()).test(config));
		}
		showLook(config.hdLook());
		showStyle(config.popStyle());
		refreshing = true;
		try
		{
			sizeBar.setValue(clampSize(config.effectSize()));
			heightBar.setValue(clampHeight(config.gainHeight()));
		}
		finally
		{
			refreshing = false;
		}
	}

	/**
	 * WHAT: Whether a switch shows on, for tests.
	 * FUNCTION: Looks the switch up by its setting's key.
	 * WHY: Tests check the switches follow the settings.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when that switch is on; false if there's no such switch
	 * THROWS: Nothing.
	 */
	boolean isSwitchOn(String key)
	{
		Toggle t = switches.get(key);
		return t != null && t.isOn();
	}

	/**
	 * WHAT: A preview button for one hitsplat effect.
	 * FUNCTION: button() with the effect's colour as its bar, calling plugin.previewSplat(kind).
	 * WHY: Five of the previews are damage over time; this keeps their lines short.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the button
	 * THROWS: Nothing.
	 */
	private static JLabel splatButton(ImmersiveHitsplatsPlugin plugin, String text, int rgb, String tooltip, Hitsplats.Kind kind)
	{
		return button(text, new Color(rgb), tooltip, () -> plugin.previewSplat(kind));
	}

	/**
	 * WHAT: A row of equal-width parts.
	 * FUNCTION: A GridLayout with one row and a column per part, BUTTON_GAP apart.
	 * WHY: Buttons line up in neat rows.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private static JPanel row(JComponent... parts)
	{
		JPanel row = new JPanel(new GridLayout(1, parts.length, BUTTON_GAP, 0));
		row.setOpaque(false);
		for (JComponent part : parts)
		{
			row.add(part);
		}
		return row;
	}

	/**
	 * WHAT: The link for a new bug report, with the version and a few questions filled in.
	 * FUNCTION: It writes the version and two questions into body, runs it through encode(), and adds it to
	 * ISSUES_LINK with ?labels=bug.
	 * WHY: Reports are much more useful when they say which version and which hitsplat.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the link
	 * THROWS: Nothing.
	 */
	static String bugLink()
	{
		String body = "Plugin version: " + ImmersiveHitsplatsPlugin.PLUGIN_VERSION + "\n\n"
			+ "What happened:\n\n"
			+ "Which hitsplat, food or monster:\n";
		return ISSUES_LINK + "?labels=bug&body=" + encode(body);
	}

	/**
	 * WHAT: Makes text safe to put in a link.
	 * FUNCTION: Letters, digits and -_.~ stay; everything else becomes %XX.
	 * WHY: Spaces and new lines would break the link otherwise.
	 * PRE: text isn't null.
	 * POST: Nothing changes.
	 * RETURN: the encoded text
	 * THROWS: Nothing.
	 */
	static String encode(String text)
	{
		StringBuilder out = new StringBuilder();
		for (char c : text.toCharArray())
		{
			if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || "-_.~".indexOf(c) >= 0)
			{
				out.append(c);
			}
			else
			{
				out.append(String.format("%%%02X", (int) c));
			}
		}
		return out.toString();
	}

	/**
	 * WHAT: A label in RuneLite's font.
	 * FUNCTION: Bold uses the bold font, otherwise the small one, in colour.
	 * WHY: Matches the rest of RuneLite's sidebar.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the label
	 * THROWS: Nothing.
	 */
	private static JLabel label(String text, Color colour, boolean bold)
	{
		JLabel l = new JLabel(text);
		l.setFont(bold ? FontManager.getRunescapeBoldFont() : FontManager.getRunescapeSmallFont());
		l.setForeground(colour);
		return l;
	}

	/**
	 * WHAT: A rounded button, with an optional colour bar on its left edge.
	 * FUNCTION: A RoundLabel that lightens to HOVER_COLOUR under the mouse, goes back to its resting colour after, and
	 * runs onClick on a left click. Anything
	 * that goes wrong in onClick is logged at debug level so the panel keeps working.
	 * WHY: The bar shows each preview's colour at a glance; plain buttons have none.
	 * PRE: Swing thread. accent may be null.
	 * POST: Nothing changes until it's clicked.
	 * RETURN: the button
	 * THROWS: Nothing.
	 */
	private static JLabel button(String text, Color accent, String tooltip, Runnable onClick)
	{
		RoundLabel b = new RoundLabel(text, BUTTON_ROUND, accent);
		b.setFont(FontManager.getRunescapeSmallFont());
		b.setForeground(Color.WHITE);
		b.setBackground(BUTTON_COLOUR);
		b.setToolTipText(tooltip);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		b.setBorder(BorderFactory.createEmptyBorder(BUTTON_PAD_Y, BUTTON_PAD_X, BUTTON_PAD_Y, BUTTON_PAD_X));
		b.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				b.setBackground(HOVER_COLOUR);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				b.setBackground(b.getResting());
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (b.contains(e.getPoint()) && e.getButton() == MouseEvent.BUTTON1)
				{
					try
					{
						onClick.run();
					}
					catch (RuntimeException ex)
					{
						// A button that fails (say, no web browser for Report bug) mustn't break the panel.
						LOG.debug("Panel button {} failed", text, ex);
					}
				}
			}
		});
		return b;
	}

	/**
	 * WHAT: A panel painted as a rounded rectangle in its background colour.
	 * FUNCTION: paintComponent() fills a RoundRectangle2D with radius corners.
	 * WHY: Cards look softer and match the buttons.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class RoundPanel extends JPanel
	{
		private final int radius;

		/**
		 * WHAT: Makes a rounded panel.
		 * FUNCTION: Stores radius and turns off the square background.
		 * WHY: Only the rounded shape should be painted.
		 * PRE: radius is 0 or more.
		 * POST: The panel is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		RoundPanel(int radius)
		{
			this.radius = radius;
			setOpaque(false);
		}

		/**
		 * WHAT: Paints the rounded background.
		 * FUNCTION: Fills a rounded rectangle the size of the panel in getBackground().
		 * WHY: Custom painting is how the rounded corners are drawn.
		 * PRE: Swing thread.
		 * POST: The background is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(getBackground());
			g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/**
	 * WHAT: A label painted as a rounded button, with an optional colour bar on the left.
	 * FUNCTION: paintComponent() fills a rounded rectangle in the background colour, then the accent bar, then the text.
	 * WHY: Swing's own buttons look out of place in RuneLite's dark sidebar.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class RoundLabel extends JLabel
	{
		private final int radius;
		private final Color accent;
		// The colour it shows when the mouse isn't over it: BUTTON_COLOUR, or CHOSEN_COLOUR for a chosen style.
		private Color resting = BUTTON_COLOUR;

		/**
		 * WHAT: Makes a rounded button label.
		 * FUNCTION: Centres the text and stores radius and accent.
		 * WHY: Every panel button is one of these.
		 * PRE: accent may be null for no bar.
		 * POST: The label is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		RoundLabel(String text, int radius, Color accent)
		{
			super(text, SwingConstants.CENTER);
			this.radius = radius;
			this.accent = accent;
			setOpaque(false);
		}

		/**
		 * WHAT: Sets the colour the button shows when the mouse isn't over it, and shows it now.
		 * FUNCTION: Stores resting and calls setBackground(); a null colour means BUTTON_COLOUR.
		 * WHY: A chosen style button stays highlighted after the mouse leaves it.
		 * PRE: Swing thread.
		 * POST: The button shows the colour.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void setResting(Color colour)
		{
			resting = colour != null ? colour : BUTTON_COLOUR;
			setBackground(resting);
		}

		/**
		 * WHAT: The colour the button rests at.
		 * FUNCTION: return resting;
		 * WHY: The hover code puts it back after the mouse leaves.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the colour, never null
		 * THROWS: Nothing.
		 */
		Color getResting()
		{
			return resting;
		}

		/**
		 * WHAT: Paints the button.
		 * FUNCTION: A rounded rectangle in getBackground(), then an ACCENT_WIDTH bar in accent clipped to the same
		 * rounded shape, then the text on top.
		 * WHY: Custom painting is how the rounded look and the colour bar are drawn.
		 * PRE: Swing thread.
		 * POST: The button is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			RoundRectangle2D.Float shape = new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius);
			g2.setColor(getBackground());
			g2.fill(shape);
			if (accent != null)
			{
				g2.clip(shape);
				g2.setColor(accent);
				g2.fillRect(0, 0, ACCENT_WIDTH, getHeight());
			}
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/**
	 * WHAT: An on/off switch, the same as Immersive Skilling's.
	 * FUNCTION: on decides the look: ON_COLOUR with the knob on the right, or OFF_COLOUR with it on the left.
	 * WHY: A checkbox looks out of place in RuneLite's dark sidebar; a switch reads at a glance.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class Toggle extends JComponent
	{
		private boolean on;

		/**
		 * WHAT: Makes a switch.
		 * FUNCTION: SWITCH_WIDTH by SWITCH_HEIGHT makes it a small pill, with a hand cursor.
		 * WHY: The size fits neatly at the end of a row.
		 * PRE: None.
		 * POST: The switch is ready, showing off until setOn() is called.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Toggle()
		{
			setPreferredSize(new Dimension(SWITCH_WIDTH, SWITCH_HEIGHT));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		/**
		 * WHAT: Shows the switch as on or off.
		 * FUNCTION: It stores on and repaints.
		 * WHY: Called when you click it and when the setting changes elsewhere.
		 * PRE: Swing thread.
		 * POST: The switch repaints.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void setOn(boolean on)
		{
			this.on = on;
			repaint();
		}

		/**
		 * WHAT: Whether the switch shows on.
		 * FUNCTION: return on;
		 * WHY: For refresh() and tests.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: true when on
		 * THROWS: Nothing.
		 */
		boolean isOn()
		{
			return on;
		}

		/**
		 * WHAT: Paints the switch.
		 * FUNCTION: It fills a rounded track TRACK_HEIGHT tall in ON_COLOUR or OFF_COLOUR, then a white knob KNOB_GAP in
		 * from the right (on) or the left (off).
		 * WHY: Custom painting is how the switch is drawn.
		 * PRE: Swing thread.
		 * POST: The switch is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int y = (getHeight() - TRACK_HEIGHT) / HALVES;
			int w = getWidth();
			g2.setColor(on ? ON_COLOUR : OFF_COLOUR);
			g2.fill(new RoundRectangle2D.Float(0, y, w, TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT));
			g2.setColor(Color.WHITE);
			int knob = TRACK_HEIGHT - KNOB_GAP * HALVES;
			g2.fill(new Ellipse2D.Float(on ? w - TRACK_HEIGHT + KNOB_GAP : KNOB_GAP, y + KNOB_GAP, knob, knob));
			g2.dispose();
		}
	}
}
