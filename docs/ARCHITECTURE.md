# Architecture

A code tour of `src/main/java/dev/deutschquest/` (about 21,000 lines). Mod id `deutschquest`, package `dev.deutschquest`, entry class `DeutschQuest`.
Since 8.0.0 the mod is a roguelite camp, expeditions, enchantment research and a bestiary. The German-learning layer is gone; the last version
that has it is the branch `archive/learning-layer-7.4.0` (commit `0634d71`).

## Design principles

1. **The server owns the game.** Camp, missions, research and rewards run on the server thread. The client only shows screens and sends choices back.
2. **The client part is optional.** A vanilla-protocol client can join: every panel has a chat fallback (`/deutsch wahl N`). The network channel accepts any remote version.
3. **Data, not code.** Missions, threats, the barter table and the enchantment catalogue are data files; Java loads and indexes them.
4. **Optional everything.** Waystones/Balm are compile-only dependencies, touched only when present.
5. **Pure logic stays pure.** `campaign/*`, `PanelMath`, `NotebookCodec`, `Ledger` contain no game state, so they are unit-tested.

## Startup order

| Step | Where | What |
|---|---|---|
| Mod construction | `DeutschQuest()` | Registers the items (`coin`, `blueprint`), the arena chunk generator, the loot-modifier codecs (`piglin_barter`, `loot_nerf`), and the handler objects `Events`, `RogueEvents`, `Abilities`, `StorageLock`, `StructureGuard.Events` |
| `FMLCommonSetupEvent` | `DeutschQuest.setup` | `Settings.load`, `Migration.retireQuestBook`, `WaystonesCompat.init` (only with Waystones and Balm), structure guard and diagnostics setup, `Net.register` |
| `FMLClientSetupEvent` | `DeutschQuestClient.ModBus` | Key binding, packet handlers for panels, chest, notebook and coin HUD, the bridge to Folder Images (`Pictures.init`) |
| `RegisterCommandsEvent` | `DeutschQuest.onCommands` | `Commands.register`; test commands if `-Ddq.test` is set |
| `ServerStartedEvent` | `DeutschQuest.onStarted` | `Bestiary.init` and, in test mode, the memory census |

`Platform` hides the loader-specific lookups (config dir, mod list, a mod's root path).

## Packages

| Package | Role |
|---|---|
| (root) | `DeutschQuest`, `Settings` / `DqConfig` (the settings and their Forge config), `Net` (channel and packets), `Panel` (the dialog model), `Commands`, `Events`, `Bestiary`, `PlayerData` / `DataStore`, `Msg`, `PiglinBarter`, `NotebookCodec` |
| `rogue` | The game itself, see below |
| `campaign` | Pure model of the campaign: the lead graph, families (with the optional `places` of an exploration, `Place`), rewards, barter, recoveries, `CampaignState` |
| `loot` | `LootNerf` (a global loot modifier plus the reload listener for its rule files) and `LootRules` (pure: parsing, table matching, stack arithmetic); see [LOOT.md](LOOT.md) |
| `worldgen` | The structure guard: `StructureGuard` (piece-level overlap check per dimension), `Ledger` (kept boxes), `Tiers` (rarity tiers from the placements) |
| `perf` | Diagnostics: `OptimizationCheck`, `MixinOverlap` (reads mod jars and reports overlapping mixins), `MemoryWatch` |
| `compat` | `WaystonesCompat` (blocks teleports on expeditions), `CuriosCompat` (Curios slots in the loadout swap; touches the Curios API only when it is loaded) |
| `mixin` | `ChunkGeneratorMixin` (the guard hook), two accessors |
| `client` | Screens (`PanelScreen`, `NotebookScreen`, `CampChestScreen`, `DqTitleScreen`), `LoadingScreen`, `LoadingLook` / `LoadingOverride` (one look for all loading screens, also replacing the game's own by cancelling their render), `ObjectivesHud`, `IntroScreen` (the film: stills in `textures/gui/intro/`), `Pictures` (reaches the mod Folder Images by reflection; without it nothing is drawn), `DevProbe` (rig driver, only with a system property) |

## The `rogue` package

| Class | Role |
|---|---|
| `Arrival` | The loading screen for a login and for the start of an expedition (below) |
| `Camp`, `Hall`, `Prefab`, `Skin`, `Ground`, `Regions`, `Facilities` | The camp dimension: layout (version in WORKFLOW.md), houses re-skinned from templates, the workstations and where they stand |
| `Campaign`, `CampaignUi`, `Gate`, `Recoveries`, `Companions` | Tiers, unlocks, the run loop (go out, extract, come back), recovery of lost gear, companions |
| `Missions`, `Objectives`, `Threats`, `Boss`, `Dims`, `ArenaGenerator`, `StructureChests` | Expeditions: a mission per vanilla structure, objectives, enemies, the arena dimension and its generator |
| `Research`, `Enchants`, `EnchantBrowser`, `EnchantMask`-side client code | Enchantment research (sample, levels, time, materials), glyph masking, the catalogue |
| `Scouting`, `ArenaBiomes`, `ExtractionFx` | What the briefing shows by experience of a family; the arena biome rules (`arena-biomes.json`); the extraction beam |
| `Shop`, `Market`, `Stalls`, `Gifts`, `Loadout`, `Stash`, `Upgrades`, `Abilities` | Economy and gear: coins, the shop and stalls, the loadout, the storage hall, abilities |
| `RogueEvents`, `StorageLock`, `Migration` | Forge event handlers for the camp and expeditions; the storage recipe lock; removal of old quest chapters |
| `RogueData`, `Labels`, `Ui`, `RogueUi`, `Wall`, `Gallery`, `GalleryPacker`, `Vanilla` | Per-player state, names, panel helpers, the wall of missions, the gallery of workstations |
| `RogueLab`, `RogueSelfTest`, `TestMode` | Test tooling (see TESTING.md) |

## Networking (`Net`)

One `SimpleChannel` `deutschquest:main`, protocol `"1"`, accepting any remote version (`clientAcceptedVersions(v -> true)`), so the client part is optional.

| Message | Direction | Content |
|---|---|---|
| `Panel` (dialog) | server → client | A `Panel`: title, text, cards and buttons, and optionally a route map (`Panel.MapView`: nodes with a card index to pick, positions in map units around the camp at (0,0), and edges; the client pans and zooms it) drawn above the text |
| `Answer` | client → server | The 0-based index of the pressed button, or -1 |
| `Action` | client → server | `2` opens the bestiary (the K key); `3` opens the journal (the J key); anything else cancels the open dialog |
| `NotebookData` / `NotebookReq` | server → client / client → server | The bestiary pages (each entry carries the creature's id, so the client can draw its model) and a request for one |
| `Coins` | server → client | The coin balance for the HUD |
| `Intro` | server → client | Plays the opening film (`IntroScreen`); the client answers with `Answer("1")` when it ends or is skipped, which runs the server's `after` callback (the welcome menu) |
| `Hud` | server → client | The objectives overlay: a title and lines (text, state open/done/failed/way home, progress, count, optional); sent from `Objectives.hud` when the list changes and every ten seconds |
| `Loading` | server → client | A line of text and a percentage for the loading screen; a negative percentage closes it |
| `Known`, `ChestStyle` | server → client | Which enchantments are researched; the look of the camp chest screen |

`Net.panel(player, panel, handler)` shows a panel and returns the index (or -1) to `handler`. Without the client mod the same panel is sent as chat lines with buttons
(`/deutsch wahl N`). `Net.supportsScreen` asks `CHANNEL.isRemotePresent(connection)`, guarded against a missing connection (fake players in tests).

## The loading screen

`rogue/Arrival` keeps one job per player. `atLogin` (about 3 s), `atDeparture` (about 2.5 s, when an expedition starts) and `atReturn` (about 1.5 s, back in the camp) send `Net.Loading` packets; the client opens `client/LoadingScreen`
(not pausing, so the server keeps working; the picture of the `loading` slot of Folder Images, if installed, behind a dark veil, a bar, one line of text). While a job runs the player cannot be hurt
(`RogueEvents.safe`). Each tick `Arrival.tick` moves the bar; at the second step it takes other mods' handbooks out of the inventory (`Gifts.strip`); when the minimum time is over and
the chunk under the player is loaded (or after 15 s at the latest) it sends the closing packet and runs the follow-up (the welcome menu, the briefing). The client closes the screen by itself
after 20 s without news. Without the client part (a vanilla client) nothing is sent and the follow-up runs at once.

Before an expedition is built, `Missions.start` sends the first loading packet ("Das Gelände entsteht") and only then does the heavy part (the arena, the boss and the region set-up), which blocks the server thread for seconds;
every error path closes the screen again. `atDeparture` takes over after the teleport.

## The extraction cue

`rogue/ExtractionFx` owns what the player sees and hears at the Rückholstein: a beacon on an iron base two blocks beside the stone with a stained-glass pane above it (cyan while the job is open, green when it is done,
red for 3 s after an interruption), a particle column for places where a roof closes the beam, a closing ring and a rising note while the channel runs, and a red title with the reason when it breaks.
The countdown goes through `actionbarAlways`: `Msg.actionbar` is silent in expedition dimensions, which is why the countdown and "abgebrochen" were never visible before 8.2.0. The beam blocks are protected like the stone (`Missions.isExtractionBlock`).

## The separate mod Folder Images

`folderimages/` is a second Gradle project (mod id `folderimages`, package `dev.folderimages`): `Config`, `ImageSlots`, `ImageFit`, `ImageEvents`, `Images` (the public calls) and `MinecraftMixin`. DeutschQuest does not depend on it.

## Persistence

* `DataStore` is a `SavedData` named `deutschquest` in the overworld's data storage: a map UUID → `PlayerData`. Since 8.0.0 `PlayerData` holds only the bestiary
  (`beastSeen`, `beastKills`, `beastDrops`). Fields from older saves are ignored.
* The game state lives in `RogueData` and `campaign/CampaignState`, saved the same way. A new field must supply a default for old saves.

## Event hooks

Event handlers are static or instance methods with `@SubscribeEvent` in the classes registered in the `DeutschQuest` constructor. Two handlers with the same
(class simple name, method name, event type) clash silently on the event bus; `EventHandlerNamesTest` guards against that.

| Class | Events |
|---|---|
| `Events` | Logout (forget open dialogs), the server tick (bestiary every 40 ticks outside expeditions), attack, death and drops (bestiary) |
| `RogueEvents` | Camp protection, the core and extraction block, explosions, interactions with villagers (shop, stall, kennel, captives), deaths and extraction on expeditions |
| `Abilities`, `StorageLock` | Ability triggers; the lock on storage recipes |
| `StructureGuard.Events` | Level load and unload for the structure ledger |
| `LootNerf.Reload` | Adds the reload listener that reads `data/*/loot_nerf/*.json` |

The interact events are cancelled with `setCanceled(true)` + `setCancellationResult(...)`. Both hands fire the events; handlers act on the main hand and on the server only.

## Client code isolation

Client classes live in `dev.deutschquest.client` and are registered with `@Mod.EventBusSubscriber(value = Dist.CLIENT)` (nested `ModBus` and `ForgeBus` classes), so a
dedicated server never loads them. `Net` carries static `Consumer` hooks that the client sets in its setup event; the common code never references client classes.

## Optional integrations

* **Waystones** (`WaystonesCompat`): Balm's event bus (`Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, …)`); the handler cancels the teleport of a player on an expedition.
* Compiled against jars in `compile-libs/` (compile-only, downloaded by Gradle, never shipped).
