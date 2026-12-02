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
| Easy Magic, Sophisticated Storage/Backpacks, Xaero's, performance and library mods | nothing to hook | – |
| Right Click Harvest | unknown | Not downloadable when checked; harvesting by right-click may not fire the block-break event the crop bonus uses |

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

Mods that only exist for Fabric (Spectrum, Modern Industrialization, Mythic Metals, and others) are simply not loaded on Forge, so their content never appears.

## Adding an integration

1. Add the dependency as `compileOnly` (extend `compileLibs` in `build.gradle` with url and SHA-512, or use a Maven coordinate).
2. Put the code in `dev.deutschquest.compat`, never referenced from common code except through a guarded call such as
   `if (Platform.isModLoaded("x")) XCompat.init();` (the class is then only loaded when the mod is present).
3. Prefer the other mod's own event or API. Cancel and resume (ask a question, then continue) is the pattern used for Waystones.
4. Test on a real server with the real mod (the dev environment cannot run most third-party Forge mods; see DEVELOPMENT.md).
