# Integrations

## Summary

| Mod | Status | What it does |
|---|---|---|
| FTB Quests (+ Library, Teams, Architectury) | integrated, tested on a real server | 99 vanilla quests + chains for installed mods are written into its config folder |
| Waystones (+ Balm) | integrated, tested with a simulated player | A teleport needs a right answer; discovering a waystone asks a question |
| Jade | integrated, **not** tested in a client | German name in the block and mob tooltip; the crosshair label turns itself off |
| JEI, Jade Addons, Durability Tooltip and any mod using normal tooltips | works through the tooltip event | German name in item tooltips |
| Corail Tombstone | no code; **untested together** | Graves hold your items while you are a ghost |
| Explorer's Compass | not integrated | The search is a GUI button with no server event to hook |
| Right Click Harvest | integrated, jar read (not run) | Harvesting by right-click fires no block-break event, so `Events` watches the click itself: a crop that was ripe before and is not after it counts as harvested and can ask the bonus-loot question (see below) |
| Curios API, Artifacts, Relics, Iron's Spells 'n Spellbooks, Mowzie's Mobs, Born in Chaos, Cataclysm, Dungeon Crawl | content only | Story entries, quest chains and German names; see "Content mods" below |
| Sophisticated Storage / Backpacks, Tom's Simple Storage, Easy Shulker Boxes | nothing to hook | The storage report reads any block entity that exposes an item handler, which the storage mods do |
| Easy Magic, Polymorph, Pick Up Notifier, Better Advancements, Xaero's Minimap / World Map, performance and library mods | nothing to hook | Standard events, tooltips and advancements only |

Supported **content** mods (story entries, quest chains, German names) are listed at the end. The mod only loads what is installed.

## FTB Quests

FTB Quests reads quests from `config/ftbquests/quests/` (SNBT). `QuestInstaller` (called in `FMLCommonSetupEvent`, before FTB loads its file):

1. Does nothing unless the mod `ftbquests` is loaded.
2. Reads `/ftbquests/parts.json` from the jar and keeps the groups whose `mod` is `minecraft`, `deutschquest` or an installed mod.
3. Writes `data.snbt` (only if missing) and one `chapters/<key>.snbt` per chapter that has quests (deleting the file of a chapter that has none now).
4. Writes `deutschquest.version`, a stamp `"<installer version>:<sorted list of included mods>"`. If the stamp is unchanged the next start does nothing.

Consequences: installing or removing a supported mod changes the stamp, so the chapters are rewritten on the next start; quest ids are stable (`sha1("<mod>|<key>")`), so progress stays. Chapters you add to
the folder yourself are untouched. The layout is a tree: column = depth in the dependency graph within the chapter, row = position in that column.

Every quest has an explicit `icon` (the first item task, else the chapter icon) so FTB never has to guess one. The mod's quests never reference a mod that is not installed.

Chapter 8 (*Worte und Taten*) uses the mod's own advancements (`deutschquest:first_text`, `council_started`, `council_done`, `storage_done`, `secure_1`, `secure_5`), which other mods and datapacks can use too.

Verified on a real server: FTB Quests loads the chapters without errors (8 chapters, 105 vanilla quests). With `-Ddq.test=true`, `QuestCheck` confirmed that all 214 ids in the active groups exist.
Not verified: how the chapters look in the FTB Quests GUI.

To change the quests, edit the generator data (`tools/quests/`), run it, and rebuild; see [DEVELOPMENT.md](DEVELOPMENT.md).

## Waystones

`WaystonesCompat.init()` runs only if both `waystones` and `balm` are loaded. It registers two Balm event handlers:

* `WaystoneTeleportEvent.Pre`: for a `ServerPlayer` who is not creative or spectating, not a ghost, not in a focus session, with no question open and no minigame running, the handler asks a question
  (picked like a vocabulary question). The event is **cancelled** (Waystones then reports `CancelledByEvent`). On `CORRECT` the saved context gets `setXpCost(0)` and `setCooldown(0)` and
  `WaystonesAPI.forceTeleport(context)` performs the trip. On `ALMOST` or `WRONG` nothing happens except a message; a wrong answer also calls `Punish.onWrong`.
* `WaystoneActivatedEvent`: a short question; a right answer gives 15 XP.

Switch it off with `waystoneQuestions: false`. Everyone else (creative players, ghosts, …) keeps Waystones' normal XP rules.

Tested: with a simulated player, the question is asked, a right answer teleports to the waystone, and a wrong answer does not teleport and does not ask twice. Not tested: warp stones, scrolls and the sharestone
flows individually (they go through the same event); the real GUI.

## Jade

`JadeCompat` is a `@WailaPlugin`; Jade finds it by scanning mod annotations. It registers a block and an entity component provider that add the same coloured label as the crosshair label.
In the client setup the crosshair label is switched off if Jade is loaded (`G` still toggles it).

## Right Click Harvest

Right Click Harvest (and similar mods) harvest a ripe crop in the right-click handler and replant it, so no `BlockEvent.BreakEvent` is fired and the "double loot" question for crops (`Minigames.onBlockBroken`) would never run. `Events.onRightClickBefore` (highest priority)
remembers the position and state of a ripe crop the player clicks; `onRightClickAfter` (lowest priority, also for cancelled events) checks that the crop is no longer ripe and then calls the same method as a normal break. A click that changes nothing (bone meal, an empty hand
on an unripe crop) triggers nothing. Not run together with the mod; verified by reading its jar (it uses Architectury's right-click event and posts its own `AfterHarvest` event, which carries only the player and block type).

## Global loot modifier

`StructureBooks` is registered as `deutschquest:structure_books` (`DeferredRegister` on `GLOBAL_LOOT_MODIFIER_SERIALIZERS`) and enabled by `data/forge/loot_modifiers/global_loot_modifiers.json`. It runs for every
generated loot table, checks whether the table's path starts with a prefix in `structure_books.json`, and with probability `structureBookChance` adds a written book. A client without the mod can join (tested
with a vanilla-protocol bot), because the codec registry is not synchronised.

## Corail Tombstone and the death lock

The death lock turns a player without a revive token into a spectator ghost and tells them where their items are. A grave mod keeps the items in a grave instead of dropping them. The two do not
share code, but this combination has not been tested: look here first if a death behaves oddly (items not appearing in the grave, the grave opening for a ghost).

## Content mods with German content

Story entries (`lore/`), quest chains (`contracts/`) and German names (`compat/`) exist for these mods; a mod's content loads only if the mod is installed. Most of them were written against the **Fabric**
builds of the mods and checked against the ids in those jars. Many of them also exist for Forge, but the ids were **not re-verified against the Forge builds**; unknown ids are logged at startup
(`Lore.validate`, `Packs.validate`); quests for absent mods are never written, so nothing in the quest book is impossible.

| Chapter | Mods |
|---|---|
| Alltag und Genuss | Farmer's Delight, Let's Do Vinery / Bakery / Candlelight / Beachparty / HerbalBrews, Traveler's Backpack, Supplementaries |
| Natur und Landschaft | Biomes O' Plenty, Regions Unexplored, Naturalist, Ecologics, Tide |
| Abenteuer und Gefahr | Mine Cells, Aquamirae, Illager Invasion, Friends & Foes, AdventureZ, DeCubed Dungeons, Better Nether |
| Tiefe und Geheimnis | Deeper and Darker, Galosphere, Spectrum, Hex Casting, Botania |
| Feuer, Himmel und Ende | The Aether, BetterEnd, Enderman Overhaul, Stellarity |
| Werkstatt und Wissen | Create, Mythic Metals, Ad Astra, Modern Industrialization, Immersive Aircraft |

### Added in 2.13: Forge-only content mods, ids read from the Forge jars

| Chapter | Mods (version the ids come from) |
|---|---|
| Abenteuer und Gefahr | Dungeon Crawl 2.3.15, Born in Chaos 1.7.5 (mod id `born_in_chaos_v1`), Mowzie's Mobs 1.8.2, L_Ender's Cataclysm 3.31, Artifacts 9.5.20, Relics 0.8.0.13 |
| Tiefe und Geheimnis | Iron's Spells 'n Spellbooks 1.20.1-3.16.4 |

For these the jars were downloaded and every id used (advancement files, structure files, entity and item ids) was checked against the jar; `ContentFilesTest` checks the shape of every file. Running them: Iron's Spells, Mowzie's Mobs, Born in Chaos, Cataclysm and Dungeon Crawl were
loaded on a test server together with this mod (start-up log: no unknown ids, the German names and story entries load). **Artifacts and Relics could not be started there**, because their required libraries (Expandability, OctoLib) are not on Modrinth; their ids were checked statically only.
The German names in `compat/` for these mods are the author's own choices (descriptive names translated, proper names kept), not taken from the mods' translation files, which are missing or stale for most of them. Curios API is a library with no content of its own.

Required libraries that a pack must contain (read from each jar's `mods.toml`): Artifacts needs Curios, **Expandability**, Cloth Config 11.0.99 or newer and Architectury; Iron's Spells needs GeckoLib 4.8.2+, Curios, **Player Animation Library** and **Iron's Lib**; Mowzie's Mobs needs GeckoLib 4.4.2+;
Relics needs Curios and OctoLib; Cataclysm needs LionfishAPI. Cloth Config in particular must be the 11.x line for 1.20.1.

### Tutoring monsters from these mods

The punishment pool is built from the entity registry (see `Punish.discover`). With the five loadable mods installed the log reads "16 mild, 40 medium, 22 strong" before the exclusions below were added. What the review found:

* Mowzie's Mobs: every mob is rejected by the class check (none is a vanilla `Monster`), so none is used. Good: they are set pieces.
* Cataclysm: bosses and elites are over the strength limit; the aquatic mobs (lionfish, urchinkin, symbiocto, deepling angler) are excluded by name because they would flop around on land.
* Born in Chaos contributes the most candidates. Its helper variants (`*_not_despawn`, `*_minion`, `*_assistant`, `siamese_*`) and the mini-bosses with world-wide warnings (`dark_vortex`, `scarlet_persecutor`) are now excluded.
* The built-in list lives in `Punish.BUILT_IN_BLOCK`. `punishBlocklist` and `punishAllow` in `settings.json` now accept `*` wildcards (`somemod:*`, `somemod:*_minion`), so a whole mod can be left out.

Mods that only exist for Fabric (Spectrum, Modern Industrialization, Mythic Metals, and others) are simply not loaded on Forge, so their content never appears.

## Adding an integration

1. Add the dependency as `compileOnly` (extend `compileLibs` in `build.gradle` with url and SHA-512, or use a Maven coordinate).
2. Put the code in `dev.deutschquest.compat`, never referenced from common code except through a guarded call such as
   `if (Platform.isModLoaded("x")) XCompat.init();` (the class is then only loaded when the mod is present).
3. Prefer the other mod's own event or API. Cancel and resume (ask a question, then continue) is the pattern used for Waystones.
4. Test on a real server with the real mod (the dev environment cannot run most third-party Forge mods; see DEVELOPMENT.md).
