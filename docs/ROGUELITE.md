# The roguelite layer

DeutschQuest is a small roguelite: a **camp** that grows, **expeditions** that are won or lost, and **research** of enchantments. German is only the language of the pack (UI and texts); it never changes how hard a mission is.

## The loop

1. You live in the **camp**, a dimension of its own (always daylight, no hostile mobs, no weather problems). A new player arrives there on first login, gets a small **starter kit** (stone tools, a bow, leather armour, bread, torches; the boots wait in the storage hall) and a short welcome panel that explains the stations; the old overworld stays untouched.
2. In the **equipment room** of the storage hall (the smithing table) you choose your **loadout**: the items you put into its window are what goes on the next expedition. The number of slots grows with the camp tier (9, 14, 18, 27, 36).
3. In the **Einsatzzentrale** (the big house north of the plaza) you prepare and leave: at the **lectern** you research (evaluate the file of a lead for intel, or research enchantments, below), at the **cartography table** next to it you open the map of leads, pick one and leave. (Two blocks, two different screens: nothing in the camp opens the same screen as something else.)
4. A job is one of the **33 structures of vanilla Minecraft** (below). Each job takes place in an **expedition arena**, a dimension that ships with the mod (one of three, by where the structure belongs: overworld, Nether or End, see "The three arenas"): a structure is generated in land nobody has visited, a **world border** fences a small area around it (a few chunks wider than the structure), you land at the edge of that area facing it, and afterwards the arena is wiped (entities removed, border widened, the land itself deleted at the next server start). Only one expedition can be active at a time (single-player).
5. On the expedition **nothing asks you a question**. You carry only the loadout. You need to reach the structure and either open the required number of containers in it (*Beute sichern*) or kill the marked mob (*Jagdziel erlegen*), then go back to the **Rückholstein** where you landed and right-click it. *Beute sichern* asks for as many of the structure's **own** containers as the tier wants (never more than it has; a structure with none is completed by reaching its middle). The mod never puts a chest of its own into a structure. The Rückholstein cannot be broken or blown up. You arrive with a few seconds of strong protection, and no hint, notice or question interrupts you while you are out there.
6. **Success** (objective done, extracted): all you carry (surviving loadout and loot) goes into the barrels of the **Lagerhalle** (the storage hall; whatever does not fit is handed to you), you get reward items, and your own gear from before the expedition is handed back. **Abort** at the stone: same, but no reward. **Death**: everything you took along or found is gone; your own gear and everything in the hall are untouched. Leaving the game mid-expedition does **not** end it: the run is saved and picked up again when you come back (the area is regenerated identically). If the arena data is gone (for instance a copied world), you are sent back to the camp and the expedition is closed without loss of your own gear.

Rules that follow from this: your inventory is swapped for the loadout when you leave (everything else is stored safely and returned when you come back), loot is only safe once extracted, what lies in the hall can never be lost, and death in the camp costs nothing.

## Camp tiers

The camp starts small and grows, and **you see it grow**. At tier 1 there is a round plaza with a **campfire** in the middle, inside a low spruce palisade (gates south, east and west), with the **Einsatzzentrale** (the acacia house in the north, the planning room: lectern for research and cartography table for the jobs, side by side) and the **Lagerhalle** (the big stone building in the south-east, the former prison: storage on the ground floor, the **equipment room** with the smithing table (the loadout) on the second floor, the kennel on the roof from tier 3). The **Händler** moves into a market stand on the **Marktplatz** east of the plaza at tier 2 (the street has room for two more stands). Every building has its name floating above the door; there are no signs.

| Tier | The wall | What else appears |
|---|---|---|
| 1 | one spruce fence on log posts | plaza, Einsatzzentrale, Lagerhalle with equipment room |
| 2 | cobblestone wall under the fence, taller posts | |
| 3 | stone bricks with a stone-brick wall and fence on top, pillars, four corner towers | the **Zwinger** (kennel) with the first wolf |
| 4 | a closed stone wall four blocks high with battlements, chiselled pillars, an arch over each gate, taller towers | the second wolf |
| 5 | deepslate bricks, polished deepslate crenels, blackstone-brick pillars, soul lanterns, the tallest towers | the third wolf |

The houses are taken from the **Adorabuild structures** when that mod is installed, and **re-skinned to one palette**: every wood family (oak, birch, jungle, acacia, dark oak, cherry, mangrove) becomes spruce, like the hall and the palisade; leaves, beds and tinted glass are unified, vines removed. If a template is missing, a small hut of our own is built instead, so the camp also works without that mod. Every building faces the plaza, has a sign and a path, and a **floating caption** above its door ("Einsatzzentrale: Kartentisch: Auftrag wählen, Lesepult: forschen"); the blocks you use carry a small caption too. **A caption gets smaller only when you are very close** (full size from five blocks away, down to 45 % at two blocks), so it never covers the thing it names. The captions are ordinary text display entities (tag `dq_label`), kept in sync with the layout every few seconds.

**The camp is expanded at the campfire** (right-click it). The menu first lists what the next tier brings (the wall, new buildings, equipment slots, hall upgrades, shop stock, job danger, building land) and what it costs; after the upgrade the same list is shown again as "new in this camp". Costs are materials taken from the **barrels of the hall**, and for the first tiers also what the campaign has done (below). In **test mode** (below) the upgrade is free and needs no materials.

| Tier | What the camp asks for (`Gate`) | Gains |
|---|---|---|
| 2 | 32 iron ingots, 64 logs (or 256 planks), 16 cobblestone or stone bricks, contact with survivors, a stand against the raiders, the settlement blueprint | stronger wall, 14 equipment slots, Sophisticated Storage barrels in the hall (copper barrels and stack upgrades ×2 can be bought), the Händler, jobs up to danger 3, building land 72 |
| 3 | 48 iron, 24 gold, 32 stone bricks, 8 obsidian, the Nether room, a first Nether expedition, the survey core, two different major operations | stone wall with corner towers, Zwinger and the first wolf, 18 slots, crafting terminal in the hall (iron barrels, stack ×4), jobs up to danger 4, building land 88 |
| 4 | 2 netherite ingots, 16 diamonds (**test worlds only for now**) | battlemented wall, second wolf, 27 slots, wireless terminal for sale (gold barrels, stack ×8), building land 104 |
| 5 | 4 netherite ingots, 32 diamonds, 64 emeralds (**test worlds only for now**) | dark stone wall, third wolf, the advanced wireless terminal for sale (diamond barrels, stack ×16), 36 slots, building land 120 |

The camp never asks for experience or "knowledge": only materials from the hall and what the campaign has done. **Tiers 4 and 5 cannot be reached in a normal world yet** (the campaign ends at tier 3 with the Dragon; see `AUDIT_8.1.md`).

Tier 5 is a camp tier only: the danger of the jobs stops at the level of tier 4.

**You can change the camp.** Inside the fence everything can be broken and built over (houses, paths, lamps, the floor) except the wall (the outer five blocks of the core, with gates and towers), the stations, the hall's own blocks and the ground below the grass; outside the fence you can build freely up to a radius that grows with the tier. Two things overwrite what you built: **the next camp tier** lays the plaza, the paths and the wall afresh, and **a new camp layout version** (a release that says so in the changelog) clears and rebuilds the core. The hall's goods survive both. Explosions never damage the core. The stations are ordinary vanilla blocks recognised by position, so no other mod and no extra assets are needed. **No creature spawns by itself in the camp** (animals, monsters, patrols; eggs, breeding, buckets and commands still work); creatures that had wandered in earlier are removed once.

**In the camp you are well:** nothing hurts you (damage is cancelled; only the void and commands still do), and hunger, saturation and health are kept full. There is no infirmary and no workshop any more, and **gear is not repaired automatically**. **The layout changed in 4.5.0** (version 4: two houses instead of five, the equipment room, the kennel, walls that grow): the first time an older camp is loaded, the area inside the fence is cleared and rebuilt once; tier and coins are kept, and **whatever lay in the old hall's barrels is put back into the new ones**; anything you built inside the fence is gone.

## Storage hall (Lagerhalle)

The Lagerhalle (the prison template of the Adorabuild structures, doors turned to the plaza; without that mod a plain house of our own) **is the camp's storage**: loot from expeditions, goods from the shop and the materials for camp upgrades go into and out of its barrels. There is no second, hidden stash. It needs **Tom's Storage** (terminal, connector, wireless terminals) and **Sophisticated Storage** (barrels and their upgrades), both installed by the player; without them the hall still stands, with vanilla barrels.

The hall's storage is every barrel (or chest) inside the hall that touches the barrel wall: exactly what Tom's connector joins and its terminal shows. More room: set more barrels against the others. If the hall is full, whatever does not fit is handed to you instead of being lost.

1. **Tier 1:** a wall of nine barrels with an **Inventory Connector** in the middle and a **Storage Terminal** in front.
2. **Tier 2:** the barrels (also those you added) become Sophisticated Storage barrels (contents kept).
3. **Tier 3:** the terminal becomes a **Crafting Terminal** (automatic).
4. **Tier 4:** the **Wireless Terminal** can be bought (it operates a terminal you look at from up to 16 blocks).
5. **Tier 5:** the **Advanced Wireless Terminal**, already bound to the hall's terminal, can be bought, and it reaches the whole camp **without a beacon**: at start the mod sets Tom's Storage's `wirelessTermBeaconLvl` (and the dimension one) to -1 (no beacon needed or used) and `advWirelessRange` to 160 blocks (in the world's server config). It does not work in other dimensions, so it is useless on an expedition. That is intended.

**Nothing of this is handed out.** The **Lagerbuch** (the lectern in the hall) is a shop for the hall's upgrades, paid in **Münzen** and applied at once:

* **Barrel tier** (copper from camp tier 2, then iron, gold, diamond at tiers 3–5): 12 / 24 / 48 / 96 Münzen per barrel. The tier upgrade of Sophisticated Storage itself is run on each barrel, so contents, wood and upgrades stay.
* **Stack upgrade** ×2 / ×4 / ×8 / ×16 (tiers 2–5): 8 / 16 / 32 / 64 Münzen per barrel, put into a free upgrade slot of the barrel (or replacing a smaller stack upgrade).
* **Wireless Terminal** 120 Münzen (tier 4), **Advanced Wireless Terminal** 400 Münzen (tier 5); a lost one can be bought again.

If you cannot afford all barrels, as many as you can pay are upgraded and the menu offers the rest again. In test mode everything is free. Münzen come from selling loot to the Händler. The prices are constants in `Upgrades` and easy to change.

The crafting recipes of the Tom's Storage crafting terminal, wireless terminal and advanced wireless terminal, and of Sophisticated Storage's tier and stack upgrades, are **removed from the game** (`[rogue] lockStorageRecipes`, on by default; done at every start and `/reload`, the other mods' files are not touched), so the progression cannot be skipped by crafting. Everything else of those mods is as usual.

## Händler (shop)

From camp tier 2 the shopkeeper stands behind a small stand (red-and-white awning, counter) on the Marktplatz east of the plaza (a Wandering Trader without AI that cannot be hurt). The street is paved for three stands; the other two plots are marked with posts (`Market.SLOTS`) for later stands. **Only he opens the shop** (right-click): no block in the house does the same. You **sell** items from your backpack or the hall for **Münzen**, and **buy** goods with them (the stock grows with the tier). Prices come from a table (ores, gems, food, loot of the mods, gear by material and wear, enchantments, potions) with a rarity-based fallback. Not bought: filled containers, the hall's devices, everything this mod or Waystones hands out, and items the camp itself needs.

## Test mode

For trying things without working for them. **It belongs to a world, and a world gets it only if it was created in Creative mode** (decided once, when the mod first starts in that world, from the world's game mode, and kept: switching to creative later does not turn a survival world into a test world, and a test world stays one). **A survival world has no test mode and no way to get it.** There is no switch in the game and no command; the developer property `-Ddq.testworld=on|off` forces it for development.

In a test world: the campfire upgrade and the Lagerbuch are **free** and need no materials; a dying player on an expedition loses nothing (it counts as an abort); you can go to **any of the 33 missions**, not only the leads on the map (the "Alle Aufträge" card in the test menu); every expedition begins with a **Rückruf** in the last hotbar slot (an Echo Shard: right-click it and you are back in the camp at once, as an abort: what you carried is safe in the hall, no reward); and the research lectern has a "Testmodus" card with the next camp tier, +500 Münzen, the list of all missions and a camp rebuild. Wolves are free at the kennel. Game mode is not changed by the mod.

## The missions: the 33 structures of vanilla Minecraft

The missions are exactly the vanilla structures, because the danger of the mod structures was all over the place. Each has a German name and a danger tier (1 to 4): villages (five kinds), igloo, swamp hut, ocean ruins (cold, warm), shipwrecks (two), buried treasure, ruined portals (seven) and Nether fossil are tier 1; the desert and jungle pyramids, pillager outpost, mineshafts (two), trail ruins and the Nether ruined portal are tier 2; woodland mansion, ocean monument, Nether fortress and bastion remnant are tier 3; ancient city, stronghold and end city are tier 4. The structures of the Nether and the End are generated in the overworld-like arena (the brief says so). The structures of other mods are **not offered** (the old mod pool is still in the code behind `Missions.MOD_MISSIONS`, off). They come back one mod at a time, each with its own table (see `docs/ROADMAP.md`).

## What lurks in a mission

The difficulty of a mission has to come from its **main danger**, not from whatever else happens to spawn. In the expedition land:

* **Nothing hostile appears by itself.** Natural spawns, patrols, reinforcements and event spawns of hostile creatures are cancelled, except what the structure itself is known for inside its own box (a desert pyramid's husks, a monument's guardians); spawners, shriekers, eggs and commands work as usual.
* **Each structure has its guards**, placed in it when the mission starts (the first near the objective, the others further out), and its **wild groups**, placed outside it in the fenced land (a raiding party that waits at a village, husks that wander near a pyramid). The hunt target of a job (*Jagdziel*) comes from the same table. Zombies and skeletons are fire resistant so the sun does not do the guards' work.
* **The table is a file you can edit**: `config/deutschquest/threats.json` (written with the defaults on first start; entries you leave out keep their default; a broken file is reported in the log and ignored; a file of an older layout is moved to `threats.v1.json` and replaced, because the defaults grew). A restart of the game (not of the world) reads it again. No other mod is needed for any of this, and the creatures, items, effects and attributes of other mods can be named by id.

### The toolkit: everything that can be said about a creature

A guard (and a wild group, and a minion) is an object with these fields; every field except `type` can be left out:

| Field | Meaning |
| --- | --- |
| `type`, `count` | the entity id (`minecraft:zombie`, or any mod's) and how many |
| `health`, `damage` | factors on max health and attack damage (1.0 = as it is) |
| `effects` | `"namespace:id"`, `"namespace:id:level"` or `"namespace:id:level:ticks"`; level counts from 0; without ticks the effect lasts as long as the creature lives |
| `attributes` | `[{"attribute": "minecraft:generic.movement_speed", "mul": 1.3}]`, with `"add": n` or `"set": n` instead of `mul`; an attribute the creature does not have is skipped (and logged) |
| `equipment` | slot (`mainhand`, `offhand`, `head`, `chest`, `legs`, `feet`) to an item as a command writes it, e.g. `"minecraft:iron_sword{Damage:5,Enchantments:[{id:\"minecraft:sharpness\",lvl:3}]}"`; given gear never drops |
| `nbt` | anything `/summon` takes, as one string (`"{Silent:1b}"`), merged into the creature before the rest is applied |
| `name` | a visible name |
| `drops` | `"vanilla"` (default for guards) or `"none"` (default for minions; also removes the experience) |
| `loot` | `[{"item": "minecraft:emerald", "min": 1, "max": 3, "chance": 0.5}]`: extra drops |
| `abilities` | see below |

Wild groups additionally say `groups` (how many clusters), `from` and `to` (the distance in blocks from the structure's middle, clamped to what the fence allows); a group is placed on open ground, never inside the structure and never in the outer twelve blocks of the fence.

**Abilities** (`{"kind": "...", ...}`):

* `summon` `{type, count=1, every=200, delay=every/2, max=3, range=24, bind=true}` plus any field above for the minion (`name`, `health`, `effects`, `equipment`, …; `drops` is `none` unless said): while a player is within `range` blocks, `count` minions of `type` appear next to the summoner every `every` ticks, as long as it has fewer than `max`; with `bind` they vanish when it dies. A minion does not summon itself. This is the mod's own summoner; no other mod is involved or needed.
* `defend` `{radius=24}`: stays within that distance of the place it was put; a chase ends at the edge and it walks back.
* `alert` `{radius=24}`: when it notices a player, the other creatures of the mission within the radius notice them too.
* `ambush` `{radius=8}`: stands motionless until a player comes that close (or it is hurt).
* `enrage` `{below=0.5, effects, attributes}`: once, when its health falls to that part of the maximum.
* `onhit` `{effects, ticks=100, chance=1}`: whatever it hits a player with (arrows too) also puts the effects on them.
* `aura` `{radius=8, effects, ticks=60}`: players within the radius have the effects as long as they stay.

Abilities only react to players who are not in creative or spectator mode, run only while such a player is near, and are kept on the creature itself, so they survive saving and loading. The defaults in `threats.json` use all of them a little (a stronghold skeleton calls silverfish, mineshaft spiders call cave spiders, pyramid husks lie in ambush, a fortress's blazes and wither skeletons guard their place and call each other, ancient-city wither skeletons cloud your sight, end-city endermen rage when hurt, villages and outposts have a raiding party outside); how hard any of it is **is a first guess** until someone has played it.

## The three arenas

Every expedition happens in one of three datapack dimensions that ship with the mod, whichever the structure belongs to: `deutschquest:expedition` (overworld land: the 28 overworld structures), `deutschquest:expedition_nether` (Nether land with its ceiling, lava seas and rock: fortress, bastion remnant, Nether fossil, Nether ruined portal) and `deutschquest:expedition_end` (void with end islands: end city). The generator is the same (`deutschquest:arena`: the dimension's normal terrain, no structure by itself, one structure on demand); the End arena has no dragon fight. The landing place stands on solid ground in all three (in the Nether on a floor between the ceiling and the lava, found by scanning rather than by the surface). Falling into the End's void is death like any other (in a test world an abort). The arenas are wiped like the overworld arena.

If a mod limits where its effects work (a whitelist of dimensions), add these three dimensions to it, or leave it out of them; the mod's own creatures and spawn rules in our dimensions are controlled by the threat table, not by that other mod.

## Companions: wolves

From camp tier 3 the **Zwinger** (kennel, a fenced yard west of the plaza with a bone block) keeps tame wolves: one at tier 3, two at tier 4, three at tier 5. A wolf is bought at the bone block (120 Münzen, each further one 100 more), comes along on **every** expedition, fights for you and follows you, and has 20 life plus 4 for every camp tier above 2. **A wolf that dies on an expedition is gone for good; one that comes back stays.** Other companions (a mod's creatures) can follow the same way later.

## Gifts of other mods

Other mods hand every new player a handbook (Terramity's Patchouli guidebook, Iron's Spells 'n Spellbooks' guide, the Cult of Azazel's book, a Hexerei book of shadows …). In this game the camp explains everything, so for the **first minute after every login** such books are taken out of the inventory again (every Patchouli book, a few exact ids, and any item named like a guide book or handbook). A book you find or make later is yours. Nothing is patched in the other mods.

## The border

Since 8.4.0 the camp has no border of its own (it is nearly unbounded; only expeditions are fenced). The rest of this section describes the expedition border. The camp and the expedition land were fenced by an ordinary Minecraft world border (red warning at the edge, no damage). **What was wrong:** vanilla only stops a player who is within about a block of the border (its collision only exists near it), and **nothing stops an ender pearl, a chorus fruit, a command or a spell**: they carry the player past it, and from there on the player walks free outside (the screen is red, no wall, no damage). Reproduced in the real client with the wall switched off: a pearl thrown from 2.5 blocks inside landed 32 blocks outside, and the player then flew on to 94 blocks beyond the border without anything stopping them. **Now:** every server tick anyone at or past the border is put back 0.3 blocks inside (where vanilla's own collision leaves a walker), with no damage and no speed, and a teleport that would end outside is moved to the border before it happens (`EntityTeleportEvent`: pearls, chorus fruit, commands). Whoever walks up to the border (also with the Speed effect at 0.49 blocks per tick) or flies up to it (creative flight at its top speed, 0.98 blocks per tick) is stopped by vanilla's collision as before, 0.3 blocks inside it.

## What research is for

Research has two separate parts, and only the first one changes how a mission goes:

1. **Intel on a lead** (the research lectern, before you leave): evaluating the file of a lead costs experience levels (2, 3, 4 ...) and reveals one more field of the plan in the briefing you get when the expedition starts, in this order:
   the target structure, who lurks there, the ground, what can be found, how dangerous it is. It never changes a fight; it only tells you more beforehand. You always get the compass and the extraction stone, whatever you know.
2. **Enchantment research** (the enchantments you bring home): every enchantment works from the start. Research only **unmasks its name and description**; until then you see changing glyphs instead. It gives no power. It is there so that
   the books and gear you find on expeditions become readable, and so that the catalogue (the enchantment browser) can show you what a thing does before you pick it. If you do not care about names, you can ignore it.

The library workshop makes research faster (level 1: 25 % less time, level 2: half the time). There is no second currency; research costs experience levels, lapis, an enchanted sample and time.

## Research (none of it during an expedition)

* **Intel**: at the research lectern (in the Einsatzzentrale) pick a lead and evaluate its file. Each step costs experience levels (2, 3, 4 ...) and adds one field to the briefing (target, enemies, ground, loot, danger). It never changes a fight, only what you know beforehand.
* **Enchantments**: every enchantment works from the start, but its name and description are hidden (shown as changing glyphs in the enchanting-table font) until researched; see "Research" at the end of this document for the costs. The catalogue in the same building lists every enchantment of the installed mods.

## What was removed in 8.0.0

The German-learning layer is gone: pop-up questions, minigames, punishment monsters, bonus questions, progress gates, the Akademie ruins and their people, scenarios, vocabulary and grammar data, story entries (Fundstücke), the FTB quest chapters, the Aufgabenstempel, Jade tooltips with German words, the German crosshair label. It is in the git history (branch `archive/learning-layer-7.4.0`, the last commit that has all of it).

* Waystones teleport normally in the camp and are blocked on expeditions. Corail Tombstone is not involved because death on an expedition is handled by this mod.
* The first start after the 8.0.0 update moved the old FTB quest chapters to `config/deutschquest/backup_pre_roguelite/`. That migration was removed in 8.2.1; a world that skipped 8.0.0 to 8.2.0 keeps its old quest chapters.
* Old worlds: the saved learning data is ignored (the bestiary entries stay); the Akademie ruins that already stand are just buildings, and their people are ordinary villagers.

## Settings and commands

Everything is in `config/deutschquest/settings.toml` (editable in game with the Configured mod). There are no player commands. Operator tools: `/deutsch rogue probe <structure>` (generate the structure in the arena, report the time, wipe it), `rogue endrun` (emergency: closes the current expedition), `rogue camp`, `rogue tier <1-5>`, `rogue rebuild` (rebuild the camp), `rogue test` (says whether this world is a test world), `rogue ui <board|research|upgrade|enchants|armory|shop|hall|test|kennel|missions>`, `rogue coins <n>`, `rogue start <structure>` (leave for one structure, e.g. `minecraft:village_plains`), and with `-Ddq.test=true` `rogue selftest` (the whole loop, logged as PASS/FAIL), `rogue trial <structure> [hunt]` (start the mission for real, report its guards and objective, close it again) and `rogue wall <true|false>` (switch the border wall off to see vanilla's border alone).

## Menus

All roguelite screens (board, mission brief, research, upgrade, enchantments, shop, hall, summary, welcome) share one design: a dark panel with a gold rule, item-icon cards with a tag, flat buttons, keys 1–9, arrow keys, Enter, mouse wheel, and **Esc closes every one of them** (the old mission screen could not be left). The equipment window (the hall's side room) is a real chest window with a themed header and capacity; locked slots are shown hatched and cannot be used. Panels pause a single-player game; the brief and the summary are shown a few seconds after arrival/return so they never replace the "loading terrain" screen.


## Title screen

The main menu is DeutschQuest's own (`[rogue] customTitleScreen`, on by default; switch it off to get the vanilla menu or another mod's): the panorama under a dark veil, the two-colour title, a rule and a subtitle, flat buttons (Weiterspielen with the last world, Einzelspieler, Mehrspieler, Optionen, Mods, Beenden), a random German tip and the version; with an image folder set (see IMAGES.md) its pictures replace the panorama. It replaces exactly the vanilla title screen and nothing else.

## How it works and what it costs

* The mod ships two datapack dimensions: `deutschquest:camp` (flat) and `deutschquest:expedition`, whose generator (`deutschquest:arena`) behaves like the overworld except that **no structure generates by itself**. For a job the mod generates one structure of the chosen kind at a random far-away place (found by a biome search in the structure's allowed biomes, which is quick) and registers its start for that single chunk, so the normal pipeline builds it, with terrain, loot and mobs. Outside the border the land is plain terrain without structures, so it looks natural. Nothing is created or removed with reflection any more, and the dimension also works in an existing world.
* Starting a job takes about 1.5 to 4 seconds on the 80-mod test pack (measured: desert pyramid 3.7 s, plains village 2.3 s, igloo 1.4 s, ancient city, monument, mansion and stronghold 1.1–2.6 s). The old per-run dimensions and the 5–25 s structure locating are gone.
* Arena land is deleted at the next server start unless an expedition is still open.
* Curios and other equipment slots outside the vanilla inventory are **not** part of the loadout swap: they stay on the player.
* Structures with huge footprints get a bigger border; if no fitting spot is found within a few attempts the job is refused with a message instead of freezing.

## Verified and not verified

Verified: structure generation in the arena on a dedicated server with the 80-mod pack and an existing world (desert pyramid, village, igloo, ancient city, monument, mansion, stronghold, swamp hut, a Dungeon Crawl dungeon); the whole loop in a real client (35 checks in `RogueSelfTest`: gear swap, loot chest, border, protected Rückholstein, saving and resuming a run, death, extraction, rewards, stash, hunt target, enchantment research); the arrival (stable position, full health, terrain loaded, brief panel after loading); quitting the client mid-run and resuming; the board, detail, research, upgrade, Prüfstand and armory screens and Esc in a real client; `./gradlew test build`.
Not verified: a human playing an expedition for real (walking to the structure, fighting the target), the loadout and stash windows with a mouse, the camp at night/in other tiers, very large structures, the LOCAL and CLOUD backends, the Configured screen, migration of a real old world, and German texts by a native speaker.

4.3.0 additions, verified in a real client: the new camp at tier 1 and 5 (buildings, orientation, hall, beacon), the hall, shop and test-mode panels, the tier-2 kit, the recipe lock (49 recipes removed), test mode on and off, no rain and no lightning in the camp, the title screen at GUI scales 2 to 4, the 36-step self test, `./gradlew test build`.
Not verified in 4.3.0: the storage terminal's window with the barrels in it, upgrading a barrel, the wireless terminals in the hand (all read from the other mods' code), a right click on the shopkeeper, the camp on a dedicated server, other mods that replace the title screen.

4.4.0 additions, verified in a real client: the camp at tier 1, 3 and 5 (one spruce palette, joined palisade fences, captions on every house and station), the campfire menu (what a tier brings, what it costs), the Lagerbuch buying barrel tiers and a stack upgrade for all hall barrels with their contents kept, the rebuild of an old camp keeping the old barrels' contents, the border wall (walk stopped at the edge; a teleport far past it was put back, no damage), no respawn of animals or monsters in the camp after killing them all (65 s), the self test on the final build at tier 3 (55 passed, 0 failed, including the barrel tier and stack upgrades with contents kept; a run on a world whose barrels already sit at the tier's cap skips the tier-upgrade checks, because they only run while there is something left to upgrade), the crafting terminal in the hall at tier 3, `./gradlew test build` (216 tests, 0 failures, 1 skipped).
Not verified in 4.4.0: the wireless terminals bought at tier 4 and 5 and used in the hand, the terminal window with the barrels in it, barrel tiers above iron and stack upgrades above ×2, the hall on a dedicated server, the one-time rebuild on a real player's older world, whether "the screen turns red but you can pass the border" is gone for good (the walk was stopped at the edge in the client; the server wall is a safeguard), German wording by a native speaker.

4.5.0 additions, verified in a real client: the camp at every tier from above and at the gate (the wall grows: spruce fence, cobblestone base, stone-brick wall with towers, battlemented wall with arches, deepslate), the Einsatzzentrale with research lectern and cartography table, the kennel, the hall's equipment room, the panels (all 33 missions, test mode, board, research, campfire at tier 5, kennel, 36-slot equipment), all 33 structures started with their guards, the border experiments in the "The border" section above, the self test, once as a test world and once with survival rules (78 passed, 0 failed each time), `./gradlew test build` (234 tests, 0 failures, 1 skipped).
Not verified in 4.5.0: a human playing an expedition against the guards (their strength is a first guess), the wolves fighting, natural spawns blocked in a live expedition (rule tested only), the border at an expedition's edge, the Hexerei book (no Hexerei in the pack), the dedicated server, an older world's rebuild, German wording by a native speaker.

4.6.0 additions, verified (test pack, test world, from the log; the creatures acted over real ticks in the lab): all 33 structures started in the arena of their kind with their guards and wild groups (and repeated where the places for the guards had failed: 8 Nether portal ruins, 8 end cities), a fortress and an end city taken up again in their own dimension after a simulated restart, a fall into the End's void ending the run, the toolkit (summoner with its limit and bond, alert, ambush, enrage, defend, aura, onhit, drops and loot: 31 checks of the lab's final run passed; its one failure was a first end city start that found no suitable ground, the second attempt started), the self test as a test world and with survival rules (104 passed, 0 failed each), `./gradlew test build` (240 tests, 0 failures, 1 skipped).
Not verified in 4.6.0: a human playing any of it (the difficulty of the new defaults is a first guess), survival-mode players against the abilities (the lab used a creative player and a test switch), the abilities of other mods' creatures, abilities after a real restart with creatures saved in a chunk, the End's islands by sight, other mods' dimension whitelists, the dedicated server, German wording by a native speaker. Not measured: how often a first try at an end city finds no ground (it happened once; the player is told to try again). Two earlier lab runs failed the aura check; the likely cause (a blow waking creatures that data had made still) is fixed, and the final run passed, but I did not see which blow it was.

4.6.1: every menu panel (`PanelScreen`) lays out its text and its cards as one scrolling column between the header and the buttons, so a long text on a small window scrolls instead of breaking the layout (4.6.0 crashed with a division by zero on the first arrival in a new world on an 854 × 480 window). The arithmetic is `client/PanelMath` (tested without Minecraft). Checked at 854 × 480: the welcome as a first arrival (before the fix: crash with the 4.6.0 jar; after: scrolls, button in view), the board, hall, shop and research menus. A first arrival with fresh data at the launcher's default window size belongs to the check before a release.

4.7.0: the Peilstation is gone (and with it the compass that every expedition got at tier 4: a compass now comes with reconnaissance, as at lower tiers); camp layout version 5, so an existing camp is rebuilt once. The campfire's caption and menu say when the camp is fully built. In a test world the campfire, the kennel, the dealer and the hall's book show their real prices and work without the means, charging nothing. Lanterns no longer fall when the camp grows (blocks are cleared from the top down), and a sweep removes what the build leaves on the ground in the core (a lectern's book, the loot of animals buried by the buildings; never an item a player dropped). **Structure gallery** (test menu, or `/dq rogue gallery <modid>` in a test world): the flat dimension `deutschquest:gallery`, one corner per mod, every structure the mod registers (assembled as `/place structure` does, those that need water or rock report "no valid start" in the log) and every structure file it ships (`structures/*.nbt`), in rows with the id floating in front; built a few milliseconds per tick; wiped at every start. The Rückruf item takes you back.

4.8.0: the Einsatzzentrale is `acacia_house_medium_3` (lectern and cartography table are placed by the mod, the template has none) and the storage base is `prison_large_1` (barrel wall, Tom's connector and terminal and the hall's book on the ground floor, the smithing table on the second floor, the kennel's bone block and hay on the roof; iron doors become wooden ones, the ender chest is removed). The Händler moves to a market stand from tier 2. No signs in front of buildings (floating captions only). No beacon at tier 5 (see the hall section). Coins are shown in the top right corner of the screen (`client/CoinsHud`, fed once a second by `Net.Coins`). Camp layout version 6: an existing camp is rebuilt once.


## Research costs (since 7.0.0)

- **Enchantments** (research table, "Verzauberungen erforschen"): an enchantment counts as brought home when an enchanted item or book carrying it came back from an expedition (in the loadout or the haul). To research it you need a **sample** (an item or book with that enchantment, in your pockets or in the hall; it is not used up), **experience levels**, **time**, and for the rarer ones **materials** from the hall. One project runs at a time and keeps running while you are on an expedition.
- **Cost** (`Research.cost`): levels 2 (common), 3 (uncommon), 5 (rare), 8 (very rare), plus one per enchantment level up to 5 and 2 for a treasure enchantment. Time 1, 2, 5, 10 minutes (treasure x1.5). Rare: 8 lapis + 1 diamond (+1 ender pearl if treasure). Very rare: 16 lapis + 3 diamonds + 2 ender pearls (3 if treasure). A curse costs 1 level and 30 seconds.
- **Catalogue** (research table, "Verzauberungskatalog", `EnchantBrowser`): all registered enchantments by mod, paged. Researched ones are readable (name, German description from `enchants.tsv`); others show glyphs, rarity, levels, curse/treasure flags and the research cost. `enchantBrowserAll` or the test mode lifts the hiding.
- The test mode makes everything free and quick (100 ticks).
- `defaultGerman` (client, default on): the first start switches the game language to German once (marker `config/deutschquest/german-default.done`); the mod's own names come from `lang/de_de.json`.
