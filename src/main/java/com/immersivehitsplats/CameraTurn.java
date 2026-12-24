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

import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/** Works out how the camera looks at the ground: which way it's turned, on land and on a boat, and how far down. */
final class CameraTurn
{
	/** How far apart the two spots on deck are that show a boat's turn, in local units: 8 tiles. */
	static final int TURN_REACH = 1024;

	private CameraTurn()
	{
	}

	/** The camera's turn as seen from this world, in radians: less the turn of the boat, if it is one. */
	static double angle(Client client, int view)
	{
		return client.getCameraYaw() * Perspective.UNIT14 - boatTurn(client, view);
	}

	/** How far the camera looks down, in radians: 0 is level, and a quarter turn is straight down. */
	static double tilt(Client client)
	{
		return client.getCameraPitch() * Perspective.UNIT14;
	}

	private static double boatTurn(Client client, int view)
	{
		if (view == WorldView.TOPLEVEL)
		{
			return 0;
		}
		WorldEntity boat = client.getTopLevelWorldView().worldEntities().byIndex(view);
		if (boat == null)
		{
			return 0;
		}
		return between(boat.transformToMainWorld(new LocalPoint(0, 0, view)),
			boat.transformToMainWorld(new LocalPoint(TURN_REACH, 0, view)));
	}

	/** The direction from one spot to another in radians, or 0 if one is missing. */
	static double between(LocalPoint from, LocalPoint to)
	{
		return from == null || to == null ? 0 : Math.atan2(to.getY() - from.getY(), to.getX() - from.getX());
	}
}
