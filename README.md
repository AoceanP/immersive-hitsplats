# Immersive Hitsplats

The game's hitsplats are just numbers. Immersive Hitsplats adds a little life around them: green bubbles off a poison splat, dark drips from venom, embers from a burn, and a burst of sparks when you roll your max hit. When you eat or drink, a pop like "+10 HP" or "+7 Prayer" rises over your head. The game's own hitsplats are never changed or hidden. Everything is drawn on your client only: nobody else sees it, and nothing changes how the game plays.

Part of the Immersive series, with Immersive Skilling, Immersive Questing, Immersive Diaries and Immersive Drops.

## What you'll see

These are the moments it reacts to, as the original look shows them. The HD look, further down, plays the same moments in its own way.

- **+HP:** when your HP goes up, from food, potions, brews or anything else, "+20 HP" rises over you with a few soft motes. Bigger heals sparkle more.
- **+Prayer:** when your Prayer goes up, from potions, altars or anything else, "+31 Prayer" rises over you with motes and glints.
- **Poison:** green bubbles rise from the splat, with a soft green glow.
- **Venom:** dark drips fall, with dark green bubbles and a wisp of smoke.
- **Burn:** embers float up, with a puff of smoke and an orange glow.
- **Bleed:** a red spatter. **Disease:** sickly yellow bubbles.
- **Max hit:** a burst of sparks and stars, a flash, and "MAX" over the target, punching in big and shaking like a critical hit.
- **Big hit** (40 or more by default): a smaller burst of sparks.

- **Edge pulse** (off by default): the edges of the game view softly tint red when you take a big hit, green for a big heal, and the poison, venom or burn colour when those hit you. It fades smoothly and starts at most 2.5 times a second, so it never flashes quickly.
- **Pop style:** Rise floats pops straight up. Arc makes them drift to one side and fall, alternating left and right, like the floating numbers in many MMOs.

## HD look

The HD look is on by default. Small effects hug the edge of each hitsplat, and many of them are the game's own. The number always stays on top, so it's easy to read:

- **Poison:** bubbles fizz off the top edge and pop, over a small bubbling pool.
- **Venom:** thick drips hang from the bottom edge, fall and splash on the floor, with a little dark smoke at the sides.
- **Burn:** small flames sit on the edge, with embers drifting up.
- **Bleed:** a spray of blood, with drops that land and fade.
- **Disease:** round puffs open like a flower and blow off spores.
- **Max hit and big hit:** a burst snaps round the number with a thin circle, short rays and sparks that cool as they fall. A max hit is bigger, and can also spread a ring over the ground (Ground rings, off by default).
- **+HP and +Prayer:** the heart or prayer icon beats beside the number. Plus signs drift up around you for HP, and two thin lights climb through the stars of a healing spell for Prayer.
- **Edge pulse:** one soft frame with round corners.

The game can show four hitsplats on someone at once, each in its own place. The HD look works out which place each one got, so the effect sits round the right number and follows whoever was hit. When all four are in use the game doesn't show a new hitsplat, so nothing plays round it, though a max hit still says "MAX".

Prefer how it was before? Press **Use original look** at the top of the panel, and **Use HD look** to go back. It only changes how things look and move: the same moments set it off, and every setting works in both. In the HD look, Effect size sets how many pieces fly about, and the game's own effects grow more slowly so they don't hide the fight.

## Who it plays on

Effects play on you and on what you're fighting. Other players' fights are left alone, and in PvP areas no effect plays on another player at all (see Fair play).

Want the game's hitsplats replaced with floating numbers? Fancy Hitsplats on the Plugin Hub does exactly that, and it runs happily alongside Immersive Hitsplats: it changes the numbers, this adds everything around them.

## How it works

- **Hitsplats:** RuneLite tells plugins about every hitsplat the game shows, including its type. Poison, venom, burn, bleed, disease and max hits each have their own type. The one guess is thralls: the game shows their hits as yours, so with Ignore thrall max hits on, while your thrall is out, a max hit of 3 or less on a monster (the most a thrall can hit) counts as the thrall's.
- **Gains:** your HP and Prayer are read once a game tick. A rise is a gain. Level-ups, respawning and the first moments after logging in are skipped. HP comes back 1 point at a time on its own, so by default gains start at 2 (you can change that).

## Sidebar panel

- **Use original look / Use HD look:** switches between the two looks.
- **Effect size slider:** make every effect smaller or bigger, from 25% to 300%.
- **Text height slider:** move the +HP and +Prayer text higher, from 0 to 100 pixels. 15 clears your health bar, and 40 clears a protection prayer icon too.
- **Pop style buttons:** Rise or Arc.
- **Ground rings switch:** off by default. Turn it on for a ring that spreads across the ground on a max hit; turning it off again hides rings already showing too.
- **Session card:** HP healed, Prayer restored, your max hits and your biggest hit since the client started, with a Reset button.
- **Effects switches:** turn effects on or off right from the panel. Big hits have a number in the settings instead (Big hit from; 0 turns them off).
- **Previews:** Gains (+HP, +Prayer), Damage over time (Poison, Venom, Burn, Bleed, Disease) and Hits (Max hit, Big hit, Edge pulse). Each plays where you stand (hits play one tile east of you), even if that effect is turned off.
- **Report bug** and **Suggest:** open a new GitHub issue. Bug reports come with the plugin version filled in.

## Settings

- **Gains:** HP gains (on), Prayer gains (on), Gain words (on; off shows just "+6"), Smallest gain (2), Text height (0)
- **Hitsplats:** Poison (on), Venom (on), Burn (on), Bleed and disease (on), Max hits (on), Ignore thrall max hits (on), MAX pop (on), Big hit from (40, and 0 turns it off), On you (on), On your target (on), Edge pulse (off), Pulse on hits from (20), Pulse on heals from (10)
- **Look:** Effect size, Pop style (Rise), HP colour, Prayer colour, Max hit colour, Ground rings (off), HD look (on)
- **Panel:** Sidebar panel (on)

## Fair play

Immersive Hitsplats only reacts to hitsplats the game already shows and to your own stats. It doesn't change, hide or move any hitsplat, doesn't show anything the game doesn't already tell you, doesn't change your character, other players or NPCs, and doesn't automate anything.

In PvP areas (the Wilderness, and PvP, Deadman, high-risk, PvP Arena, Last Man Standing and Bounty worlds), no effect plays on another player's hitsplats, so nothing helps you read someone else's fight. Effects on you and on monsters carry on. This is automatic and has no setting.

## More plugins

All free on the Plugin Hub. Click a name to see it, or search for it in RuneLite's Plugin Hub.

| Plugin | What it does |
|---|---|
| [Immersive Skilling](https://runelite.net/plugin-hub/show/immersive-skilling) | Logs pile up, catches fly into a basket, ore bounces out and metal comes out red-hot, across every skill. |
| [Immersive Drops](https://runelite.net/plugin-hub/show/immersive-drops) | A celebration around you for valuable drops, pets and new collection log slots. |
| [Immersive World](https://runelite.net/plugin-hub/show/immersive-world) | The ground reacts to you, rain changes by region, and the world comes alive. |
| [Immersive Pets](https://runelite.net/plugin-hub/show/immersive-pets) | Your pet celebrates level ups, gasps at drops, cheers at bosses and naps when you're AFK. |
| [Immersive Diaries](https://runelite.net/plugin-hub/show/immersive-diaries) | A burst in each region's style when you finish an Achievement Diary task or tier. |
| [Immersive Questing](https://runelite.net/plugin-hub/show/immersive-questing) | A golden ceremony when you finish a quest, with your rewards floating down to you. |
| [Combat & XP Tracker](https://runelite.net/plugin-hub/show/combat-xp-tracker) | Your whole combat session in one panel: kills, loot, profit, luck and Slayer. |
| [Grindset](https://runelite.net/plugin-hub/show/grindset) | XP/hr, profit per hour and time to level for every skilling method you grind. |

## Support

These plugins are free and always will be. If one has added something to your game and you'd like to say thanks, you can leave a tip on Ko-fi. Prefer crypto? Add me on Discord: `quantumcat9875`. Tips are never expected, and they don't unlock anything.

<a href="https://ko-fi.com/aoceanp"><img src="https://storage.ko-fi.com/cdn/brandasset/v2/support_me_on_kofi_dark.png" alt="Support me on Ko-fi" height="48"></a>

<a href="https://discord.com/users/138443480169971712"><img src="https://img.shields.io/badge/Discord-quantumcat9875-5865F2?style=for-the-badge&logo=discord&logoColor=white" alt="Add me on Discord: quantumcat9875" height="48"></a>

## Feedback

Use the **Report bug** or **Suggest** buttons in the panel, or open an issue on GitHub.
