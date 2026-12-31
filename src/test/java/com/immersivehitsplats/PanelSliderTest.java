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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.ui.PluginPanel;
import org.junit.Before;
import org.junit.Test;

/**
 * WHAT: Tests for the panel's two sliders.
 * FUNCTION: A real panel saves to a real ConfigManager that keeps everything in memory.
 * WHY: Each slider must save to its own setting, and following a setting must never save anything.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class PanelSliderTest
{
	private static final String SETTINGS_GROUP = ImmersiveHitsplatsConfig.CONFIG_GROUP;

	private static final int SHORT_WINDOW = 400;

	private int size = 100;
	private int height;
	private ConfigManager saved;
	private SplatPanel panel;

	/** Opens a panel whose settings are saved in memory only. */
	@Before
	public void openPanel() throws ReflectiveOperationException
	{
		Object timer = Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]
		{
			ScheduledExecutorService.class
		}, (proxy, method, args) -> null);
		Constructor<?> maker = ConfigManager.class.getDeclaredConstructors()[0];
		maker.setAccessible(true);
		saved = (ConfigManager) maker.newInstance(null, timer, new EventBus(), null, null, null, null, null);
		Field store = ConfigManager.class.getDeclaredField("configProfile");
		store.setAccessible(true);
		Constructor<?> storeMaker = store.getType().getDeclaredConstructor(File.class);
		storeMaker.setAccessible(true);
		store.set(saved, storeMaker.newInstance(new File("no-such-settings-file")));
		panel = new SplatPanel(new ImmersiveHitsplatsPlugin(), new ImmersiveHitsplatsConfig()
		{
			@Override
			public int effectSize()
			{
				return size;
			}

			@Override
			public int gainHeight()
			{
				return height;
			}
		}, saved);
	}

	/** Each slider saves to its own setting and leaves the other alone. */
	@Test
	public void eachSliderSavesItsOwnSetting()
	{
		sliders().get(1).setValue(37);
		assertEquals("37", saved.getConfiguration(SETTINGS_GROUP, "gainHeight"));
		assertNull(saved.getConfiguration(SETTINGS_GROUP, "effectSize"));
		assertEquals("37 px", valueOf(1));
		sliders().get(0).setValue(148);
		assertEquals("in steps of 5", "150", saved.getConfiguration(SETTINGS_GROUP, "effectSize"));
		assertEquals("150%", valueOf(0));
		assertEquals("37", saved.getConfiguration(SETTINGS_GROUP, "gainHeight"));
	}

	/** The sliders follow the settings, stay inside their ends, and save nothing by doing so. */
	@Test
	public void slidersFollowTheSettings()
	{
		assertEquals("0 px", valueOf(1));
		size = 200;
		height = 40;
		panel.refresh();
		assertEquals("200%", valueOf(0));
		assertEquals("40 px", valueOf(1));
		height = 5000;
		panel.refresh();
		assertEquals("100 px", valueOf(1));
		height = -3;
		panel.refresh();
		assertEquals("0 px", valueOf(1));
		assertNull(saved.getConfiguration(SETTINGS_GROUP, "effectSize"));
		assertNull(saved.getConfiguration(SETTINGS_GROUP, "gainHeight"));
	}

	/** A settings file edited by hand to a number past the ends still opens the panel. */
	@Test
	public void oddSettingsStillOpenThePanel() throws ReflectiveOperationException
	{
		size = -7;
		height = 5000;
		openPanel();
		assertEquals("25%", valueOf(0));
		assertEquals("100 px", valueOf(1));
		height = -3;
		openPanel();
		assertEquals("0 px", valueOf(1));
	}

	/** In a window too short for it, the panel scrolls, so the bottom buttons can be reached. */
	@Test
	public void aShortWindowScrolls()
	{
		Container wrapper = panel.getWrappedPanel();
		JScrollPane scroll = (JScrollPane) wrapper.getComponent(0);
		wrapper.setSize(PluginPanel.PANEL_WIDTH + PluginPanel.SCROLLBAR_WIDTH, SHORT_WINDOW);
		wrapper.doLayout();
		scroll.doLayout();
		assertTrue("the scroll bar shows", scroll.getVerticalScrollBar().isVisible());
		assertEquals("down to the last button", panel.getPreferredSize().height,
			scroll.getVerticalScrollBar().getMaximum());
	}

	/** The sliders from top to bottom: Effect size, then Text height. */
	private List<JSlider> sliders()
	{
		List<JSlider> found = new ArrayList<>();
		collect(panel, found);
		return found;
	}

	/** Adds every slider inside box to found, in order. */
	private static void collect(Container box, List<JSlider> found)
	{
		for (Component part : box.getComponents())
		{
			if (part instanceof JSlider)
			{
				found.add((JSlider) part);
			}
			else if (part instanceof Container)
			{
				collect((Container) part, found);
			}
		}
	}

	/** What a slider's value label says. It's the second label in the line above the slider. */
	private String valueOf(int slider)
	{
		Container top = (Container) sliders().get(slider).getParent().getComponent(0);
		return ((JLabel) top.getComponent(1)).getText();
	}
}
