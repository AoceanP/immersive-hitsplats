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

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Actor;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.RuneLiteObjectController;
import net.runelite.api.Skill;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldType;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.VarbitID;

/**
 * WHAT: A pretend game for tests: just enough of RuneLite's Client to show game models, people
 * and the numbers on them.
 * FUNCTION: getClient() is a stand-in made with java.lang.reflect.Proxy. It answers a few calls and throws for any
 * other, so a test notices if the code starts asking the game for something new. Every model is a box.
 * WHY: The HD look can then be tested frame by frame without the game running.
 * PRE: One thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: UnsupportedOperationException from any call it doesn't know.
 */
public final class FakeGame
{
	/** The ground's height everywhere, as the game has it: up is negative. */
	public static final int GROUND_HEIGHT = -40;
	/** How many cycles a tick has, and how many a hitsplat shows for. */
	static final int CYCLES_PER_TICK = 30;
	private static final int HITSPLAT_CYCLES = 70;
	/** How many tiles the pretend map is across. */
	private static final int MAP_TILES = 104;
	/** The corners of each face of a box. Corner n is east if n has a 1, north if it has a 2 and high if it has a 4. */
	private static final int[][] BOX_FACES =
	{
		{
			0, 1, 3
		},
		{
			0, 3, 2
		},
		{
			4, 7, 5
		},
		{
			4, 6, 7
		},
		{
			0, 5, 1
		},
		{
			0, 4, 5
		},
		{
			2, 3, 7
		},
		{
			2, 7, 6
		},
		{
			0, 2, 6
		},
		{
			0, 6, 4
		},
		{
			1, 5, 7
		},
		{
			1, 7, 3
		}
	};
	/** How many corners a box has. */
	private static final int BOX_CORNERS = 8;
	/** How many floors it has. */
	private static final int MAP_FLOORS = 4;

	/** How tall everyone is, in local units. */
	static final int ACTOR_HEIGHT = 200;
	/** How many moments every animation has, and how many client ticks each lasts. */
	private static final int ANIMATION_MOMENTS = 40;
	private static final int MOMENT_TICKS = 4;
	/** How many steps a full turn of the camera has. */
	static final int CAMERA_TURN = 16384;
	/** The spot the camera turns round, how far from it the camera is, and the height it looks at. */
	static final int CAMERA_SPOT = 6464;
	private static final int CAMERA_AWAY = 1500;
	private static final int CAMERA_HIGH = -140;
	/** How wide and tall the part of the window with the game in it is, in pixels. */
	private static final int WINDOW_WIDE = 765;
	private static final int WINDOW_TALL = 503;
	/** The size of every box that's made when everything exists. */
	private static final double PLAIN_SIZE = 90;

	/** The stand-in client. */
	private final Client client = fake(Client.class, (proxy, method, args) -> answer(method.getName(), args));
	/** The objects shown in the world now. */
	private final Set<Object> shown = Collections.newSetFromMap(new IdentityHashMap<>());
	/** The worldviews that exist, by id. */
	private final Map<Integer, WorldView> views = new HashMap<>();
	/** The game's own models, by id: their face colours. */
	private final Map<Integer, short[]> models = new HashMap<>();
	/** How wide, deep and tall each model is, by id. */
	private final Map<Integer, float[]> sizes = new HashMap<>();
	/** Whether every model and animation exists, whatever its number. */
	private boolean everything;
	/** The boats that exist, by the id of their worldview. */
	private final Map<Integer, WorldEntity> boats = new HashMap<>();
	/** Where everyone stands. */
	private final Map<Object, LocalPoint> places = new IdentityHashMap<>();
	/** Your real levels, and what they're boosted or drained to. */
	private final Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> boosted = new EnumMap<>(Skill.class);
	/** You, and who you're fighting, or null. */
	private Player you;
	private Actor target;
	/** The camera's turn, tilt and zoom, in the game's own units. */
	private int cameraYaw;
	private int cameraPitch;
	private int cameraZoom = 512;
	/** The floor you're on, and whether you're in the Wilderness. */
	private int floor;
	private boolean wilderness;
	/** Whether your thrall is out. */
	private boolean thrall;
	/** The game's two clocks: ticks, and the 20 ms cycles hitsplats are timed in. */
	private int tick = 100;
	private int cycle = 3000;

	/**
	 * WHAT: Makes a pretend game with only the main world in it.
	 * FUNCTION: Adds the top-level worldview.
	 * WHY: Every test starts from the same empty world.
	 * PRE: None.
	 * POST: There are no objects, and nobody is there.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	public FakeGame()
	{
		addView(WorldView.TOPLEVEL);
	}

	/**
	 * WHAT: The stand-in client to hand to the tested classes.
	 * FUNCTION: Returns the field.
	 * WHY: The tested classes take a Client.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the client
	 * THROWS: Nothing.
	 */
	public Client getClient()
	{
		return client;
	}

	/**
	 * WHAT: Adds a worldview, such as a boat.
	 * FUNCTION: Stores a flat one at GROUND_HEIGHT under its id.
	 * WHY: People can be on a boat.
	 * PRE: None.
	 * POST: The view exists.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void addView(int id)
	{
		int[][][] heights = new int[MAP_FLOORS][MAP_TILES + 1][MAP_TILES + 1];
		for (int[][] level : heights)
		{
			for (int[] row : level)
			{
				Arrays.fill(row, GROUND_HEIGHT);
			}
		}
		byte[][][] settings = new byte[MAP_FLOORS][MAP_TILES][MAP_TILES];
		views.put(id, fake(WorldView.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getId":
					return id;
				case "getSizeX":
				case "getSizeY":
					return MAP_TILES;
				case "getTileHeights":
					return heights;
				case "getTileSettings":
					return settings;
				case "getPlane":
					return floor;
				case "getTileHeight":
					return GROUND_HEIGHT;
				case "getCanvasProjection":
					// The game has none for a boat that's out of sight.
					return null;
				case "worldEntities":
					return boatSet();
				default:
					throw unknown(method.getName());
			}
		}));
	}

	/** Makes every model and animation exist. Each model is a box. */
	public void knowEverything()
	{
		everything = true;
	}

	/** Puts you on a spot of the main world. */
	public void standAt(int x, int y)
	{
		you = you == null ? someone(Player.class) : you;
		move(you, x, y, WorldView.TOPLEVEL);
	}

	/** Adds a monster on a spot of the main world. */
	public NPC addMonster(int x, int y)
	{
		NPC monster = someone(NPC.class);
		move(monster, x, y, WorldView.TOPLEVEL);
		return monster;
	}

	/** Adds another player on a spot of the main world. */
	public Player addPlayer(int x, int y)
	{
		Player other = someone(Player.class);
		move(other, x, y, WorldView.TOPLEVEL);
		return other;
	}

	/** Moves someone to a spot of the main world, or of a boat's deck. */
	public void move(Actor who, int x, int y, int view)
	{
		places.put(who, new LocalPoint(x, y, view));
	}

	/** Goes to another floor. */
	public void climbTo(int newFloor)
	{
		floor = newFloor;
	}

	/** Sets who you're fighting. */
	public void fight(Actor who)
	{
		target = who;
	}

	/** Summons your thrall, or sends it away. */
	public void setThrall(boolean out)
	{
		thrall = out;
	}

	/** Steps in or out of the Wilderness. */
	public void setWilderness(boolean inside)
	{
		wilderness = inside;
	}

	/** Lets this many ticks go by. */
	public void waitTicks(int ticks)
	{
		tick += ticks;
		cycle += ticks * CYCLES_PER_TICK;
	}

	/** Sets a skill: its real level, and what it's boosted or drained to. */
	public void setSkill(Skill skill, int level, int now)
	{
		levels.put(skill, level);
		boosted.put(skill, now);
	}

	/** A hitsplat that shows for as long as the game's own do. */
	public Hitsplat hitsplat(int type, int amount, boolean mine)
	{
		int until = cycle + HITSPLAT_CYCLES;
		return fake(Hitsplat.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getHitsplatType":
					return type;
				case "getAmount":
					return amount;
				case "getDisappearsOnGameCycle":
					return until;
				case "isMine":
					return mine;
				default:
					throw unknown(method.getName());
			}
		});
	}

	/** Adds a boat that's turned this far, in radians. Its deck is a worldview with the same number. */
	public void addBoat(int id, double turn)
	{
		addView(id);
		boats.put(id, fake(WorldEntity.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "transformToMainWorld":
					LocalPoint deck = (LocalPoint) args[0];
					double east = deck.getX() * Math.cos(turn) - deck.getY() * Math.sin(turn);
					double north = deck.getX() * Math.sin(turn) + deck.getY() * Math.cos(turn);
					return new LocalPoint((int) Math.round(east), (int) Math.round(north), WorldView.TOPLEVEL);
				case "getLocalLocation":
					return new LocalPoint(CAMERA_SPOT, CAMERA_SPOT, WorldView.TOPLEVEL);
				case "getWorldView":
					return views.get(id);
				default:
					throw unknown(method.getName());
			}
		}));
	}

	/** Takes a boat away, deck and all. */
	public void removeBoat(int id)
	{
		boats.remove(id);
		views.remove(id);
	}

	/** The boats, as the game lists them. */
	private Object boatSet()
	{
		return fake(IndexedObjectSet.class, (proxy, method, args) ->
		{
			if ("byIndex".equals(method.getName()))
			{
				return boats.get((Integer) args[0]);
			}
			throw unknown(method.getName());
		});
	}

	/** Turns, tilts and zooms the camera. It stays pointed at CAMERA_SPOT. */
	public void setCamera(int yaw, int pitch, int zoom)
	{
		cameraYaw = yaw;
		cameraPitch = pitch;
		cameraZoom = zoom;
	}

	/** Someone who stands wherever move() puts them. */
	private <T extends Actor> T someone(Class<T> type)
	{
		return fake(type, (proxy, method, args) ->
		{
			LocalPoint spot = places.get(proxy);
			switch (method.getName())
			{
				case "getLocalLocation":
					return spot;
				case "getWorldView":
					return views.get(spot.getWorldView());
				case "getLogicalHeight":
					return ACTOR_HEIGHT;
				case "getInteracting":
					return proxy == you ? target : null;
				default:
					throw unknown(method.getName());
			}
		});
	}

	/**
	 * WHAT: Adds one of the game's own models.
	 * FUNCTION: Stores its face colours; the array itself is kept, so a test can check it's never changed.
	 * WHY: Effects point at models by id.
	 * PRE: None.
	 * POST: The model can be loaded.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void addModel(int id, short[] faces)
	{
		models.put(id, faces);
	}

	/** Adds a box of this size, standing on the ground, whose sides all have this colour. */
	public void addBox(int id, double wide, double deep, double tall, int colour)
	{
		short[] faces = new short[BOX_FACES.length];
		Arrays.fill(faces, (short) colour);
		float[] size =
		{
			(float) wide, (float) deep, (float) tall
		};
		sizes.put(id, size);
		addModel(id, faces);
	}

	/**
	 * WHAT: How many objects are shown in the world now.
	 * FUNCTION: The shown set's size.
	 * WHY: Proves nothing is left behind.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the count
	 * THROWS: Nothing.
	 */
	public int shownCount()
	{
		return shown.size();
	}

	/** How high above the ground each object is that's shown now, lowest first. */
	public List<Integer> shownHeights()
	{
		return shown.stream().map(object -> GROUND_HEIGHT - ((RuneLiteObjectController) object).getZ()).sorted()
			.collect(Collectors.toList());
	}

	/** Asks every object that's shown for its model, as the game does on each frame. */
	public void drawObjects()
	{
		for (Object object : shown)
		{
			((RuneLiteObjectController) object).getModel();
		}
	}

	/**
	 * WHAT: Makes a stand-in for one of the game's interfaces.
	 * FUNCTION: A Proxy that answers toString(), equals() and hashCode() plainly and hands the rest to handler.
	 * WHY: The game's interfaces have hundreds of methods; tests need a few.
	 * PRE: type is an interface.
	 * POST: Nothing changes.
	 * RETURN: the stand-in
	 * THROWS: Nothing.
	 */
	public static <T> T fake(Class<T> type, InvocationHandler handler)
	{
		Class<?>[] types = new Class<?>[1];
		types[0] = type;
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), types, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "equals":
					return proxy == args[0];
				case "hashCode":
					return System.identityHashCode(proxy);
				default:
					return handler.invoke(proxy, method, args);
			}
		}));
	}

	/**
	 * WHAT: Answers one call to the client.
	 * FUNCTION: A switch on the method's name.
	 * WHY: Everything the tested classes may ask of the game is listed here.
	 * PRE: None.
	 * POST: Objects may be shown or hidden.
	 * RETURN: the answer
	 * THROWS: UnsupportedOperationException for a call it doesn't know.
	 */
	private Object answer(String call, Object[] args)
	{
		switch (call)
		{
			case "toString":
				return "the fake game";
			case "registerRuneLiteObject":
				shown.add(args[0]);
				return null;
			case "removeRuneLiteObject":
				shown.remove(args[0]);
				return null;
			case "isRuneLiteObjectRegistered":
				return shown.contains(args[0]);
			case "getWorldView":
				return views.get((Integer) args[0]);
			case "getTopLevelWorldView":
				return views.get(WorldView.TOPLEVEL);
			case "getRealSkillLevel":
				return levels.getOrDefault((Skill) args[0], 1);
			case "getBoostedSkillLevel":
				return boosted.getOrDefault((Skill) args[0], 1);
			case "getGameState":
				return GameState.LOGGED_IN;
			case "getTickCount":
				return tick;
			case "getGameCycle":
				return cycle;
			case "getWorldType":
				return EnumSet.of(WorldType.MEMBERS);
			case "getVarbitValue":
				return wilderness && (Integer) args[0] == VarbitID.INSIDE_WILDERNESS
					|| thrall && (Integer) args[0] == VarbitID.ARCEUUS_RESURRECTION_ACTIVE ? 1 : 0;
			case "loadAnimation":
				return everything ? animation() : null;
			case "applyTransformations":
				return args[0];
			case "loadModelData":
				addMissing((Integer) args[0]);
				return load((Integer) args[0]);
			case "getLocalPlayer":
				return you;
			case "getCameraYaw":
				return cameraYaw;
			case "getViewportXOffset":
			case "getViewportYOffset":
				return 0;
			case "getViewportWidth":
				return WINDOW_WIDE;
			case "getViewportHeight":
				return WINDOW_TALL;
			case "isGpu":
				return false;
			case "getScale":
				return cameraZoom;
			case "getCameraPitch":
				return cameraPitch;
			case "getCameraX":
				return CAMERA_SPOT + (int) Math.round(cameraBack() * Math.sin(cameraYaw * Perspective.UNIT14));
			case "getCameraY":
				return CAMERA_SPOT - (int) Math.round(cameraBack() * Math.cos(cameraYaw * Perspective.UNIT14));
			case "getCameraZ":
				return CAMERA_HIGH - (int) Math.round(CAMERA_AWAY * Math.sin(cameraPitch * Perspective.UNIT14));
			default:
				throw unknown(call);
		}
	}

	/** How far back the camera is, seen from above. */
	private double cameraBack()
	{
		return CAMERA_AWAY * Math.cos(cameraPitch * Perspective.UNIT14);
	}

	/** Makes a box for a number that has none yet, when everything exists. */
	private void addMissing(int id)
	{
		if (everything && !models.containsKey(id))
		{
			addBox(id, PLAIN_SIZE, PLAIN_SIZE / 2, PLAIN_SIZE * 2, id);
		}
	}

	/** An animation of ANIMATION_MOMENTS moments. */
	private static Animation animation()
	{
		int[] lengths = new int[ANIMATION_MOMENTS];
		Arrays.fill(lengths, MOMENT_TICKS);
		return fake(Animation.class, (proxy, method, args) ->
		{
			if ("getFrameLengths".equals(method.getName()))
			{
				return lengths;
			}
			throw unknown(method.getName());
		});
	}

	/**
	 * WHAT: Loads one of the game's own models.
	 * FUNCTION: Wraps its face colours, not cloned, or null if there's no such model.
	 * WHY: The plugin must clone before it changes anything.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the model's data, or null
	 * THROWS: Nothing.
	 */
	private ModelData load(int id)
	{
		short[] faces = models.get(id);
		return faces == null ? null : data(faces, sizes.get(id), false, false);
	}

	/**
	 * WHAT: One model's data, which can be cloned, recoloured, resized and lit.
	 * FUNCTION: A stand-in over the face colours. It refuses to recolour or resize anything that wasn't cloned first.
	 * WHY: Changing the game's own copy would recolour every such item in the game.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the data
	 * THROWS: IllegalStateException, from its own methods, if something not cloned is changed.
	 */
	private static ModelData data(short[] faces, float[] size, boolean ownColours, boolean ownShape)
	{
		byte[] through = new byte[faces.length];
		float[][] at =
		{
			corners(size[0], 1, true), corners(-size[2], 2 * 2, false), corners(size[1], 2, true)
		};
		return fake(ModelData.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getFaceColors":
					return faces;
				case "shallowCopy":
					return data(faces, size, false, false);
				case "cloneVertices":
					return data(faces, size, ownColours, true);
				case "cloneColors":
					return data(faces.clone(), size, true, ownShape);
				case "recolor":
					needClone(ownColours);
					for (int i = 0; i < faces.length; i++)
					{
						faces[i] = faces[i] == (Short) args[0] ? (Short) args[1] : faces[i];
					}
					return proxy;
				case "cloneTransparencies":
					return proxy;
				case "getFaceTransparencies":
					return through;
				case "getVerticesCount":
					return BOX_CORNERS;
				case "getFaceCount":
					return faces.length;
				case "getVerticesX":
					return at[0];
				case "getVerticesY":
					return at[1];
				case "getVerticesZ":
					return at[2];
				case "getFaceIndices1":
					return cornersOf(0);
				case "getFaceIndices2":
					return cornersOf(1);
				case "getFaceIndices3":
					return cornersOf(2);
				case "light":
					return model(at, through);
				default:
					throw unknown(method.getName());
			}
		});
	}

	/**
	 * WHAT: Where a box's corners are in one direction.
	 * FUNCTION: A corner with the bit is on the far side, the others on the near side.
	 * WHY: A model lists its corners one direction at a time.
	 * PRE: bit is 1, 2 or 4.
	 * POST: Nothing changes.
	 * RETURN: one number per corner
	 * THROWS: Nothing.
	 */
	private static float[] corners(float size, int bit, boolean middled)
	{
		float[] at = new float[BOX_CORNERS];
		for (int i = 0; i < at.length; i++)
		{
			at[i] = ((i & bit) != 0 ? size : 0) - (middled ? size / 2 : 0);
		}
		return at;
	}

	/**
	 * WHAT: One corner of every face.
	 * FUNCTION: Reads that column of BOX_FACES.
	 * WHY: A model lists its faces one corner at a time.
	 * PRE: nth is 0, 1 or 2.
	 * POST: Nothing changes.
	 * RETURN: one corner per face
	 * THROWS: Nothing.
	 */
	private static int[] cornersOf(int nth)
	{
		int[] found = new int[BOX_FACES.length];
		for (int i = 0; i < found.length; i++)
		{
			found[i] = BOX_FACES[i][nth];
		}
		return found;
	}

	/**
	 * WHAT: Refuses a change to something that wasn't cloned.
	 * FUNCTION: Throws unless cloned is true.
	 * WHY: See data().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: IllegalStateException if cloned is false.
	 */
	private static void needClone(boolean cloned)
	{
		if (!cloned)
		{
			throw new IllegalStateException("this would change the game's own model");
		}
	}

	/** A finished model, which can be moved and resized as often as the game asks. */
	private static Model model(float[][] at, byte[] through)
	{
		return fake(Model.class, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "getFaceTransparencies":
					return through;
				case "getFaceCount":
					return through.length;
				case "getVerticesCount":
					return BOX_CORNERS;
				case "getVerticesX":
					return at[0];
				case "getVerticesY":
					return at[1];
				case "getVerticesZ":
					return at[2];
				case "translate":
				case "scale":
					return proxy;
				default:
					throw unknown(method.getName());
			}
		});
	}

	/**
	 * WHAT: The error for a call the pretend game doesn't know.
	 * FUNCTION: Names the call.
	 * WHY: The message says what to add.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the error, for the caller to throw
	 * THROWS: Nothing.
	 */
	private static UnsupportedOperationException unknown(String call)
	{
		return new UnsupportedOperationException("the fake game doesn't answer " + call + "()");
	}
}
