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
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.ModelData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Makes models for the HD look out of the game's own files. Models it has loaded once are kept. */
final class GamePieces
{
	private static final Logger LOG = LoggerFactory.getLogger(GamePieces.class);
	/** Leaves an effect in the game's colours. */
	static final int OWN_COLOURS = -1;

	private final Client client;
	private final Map<Integer, ModelData> loaded = new HashMap<>();

	GamePieces(Client client)
	{
		this.client = Checks.notNull(client, "client");
	}

	/** One of the game's effects in this colour, or null while the game is still loading it. */
	GamePiece effect(GameEffect effect, int rgb)
	{
		ModelData data = copy(effect.model);
		boolean still = effect.animation < 0;
		Animation moves = still ? null : client.loadAnimation(effect.animation);
		if (data == null || moves == null && !still)
		{
			return null;
		}
		int[] swaps = effect.getSwaps();
		for (int i = 0; i + 1 < swaps.length; i += 2)
		{
			data.recolor((short) swaps[i], (short) swaps[i + 1]);
		}
		if (rgb != OWN_COLOURS)
		{
			GameColours.tone(data.getFaceColors(), rgb);
		}
		GamePiece piece = new GamePiece(client, data.light(), moves, (int) Math.round(effect.middleX / effect.resize),
			(int) Math.round(-effect.middleZ() / effect.resize), (int) Math.round(effect.middleY / effect.resize));
		piece.madeAt(effect.resize);
		return piece;
	}

	/** Forgets the loaded models. */
	void clear()
	{
		loaded.clear();
	}

	/** A copy of a model that is safe to change, or null while the game is still loading it. */
	private ModelData copy(int modelId)
	{
		ModelData data = loaded.get(modelId);
		if (data == null)
		{
			data = client.loadModelData(modelId);
			if (data == null)
			{
				LOG.debug("Model {} isn't loaded yet", modelId);
				return null;
			}
			loaded.put(modelId, data);
		}
		return data.shallowCopy().cloneVertices().cloneColors().cloneTransparencies(true);
	}
}
