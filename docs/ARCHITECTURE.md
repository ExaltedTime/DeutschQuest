# Architecture

A code tour of `src/main/java/dev/deutschquest/` (about 21,000 lines). Mod id `deutschquest`, package `dev.deutschquest`, entry class `DeutschQuest`.
Since 8.0.0 the mod is a roguelite camp, expeditions, enchantment research and a bestiary. The German-learning layer is gone; the last version
that has it is the branch `archive/learning-layer-7.4.0` (commit `0634d71`).

## Design principles

1. **The server owns the game.** Camp, missions, research and rewards run on the server thread. The client only shows screens and sends choices back.
2. **The client part is optional.** A vanilla-protocol client can join: every panel has a chat fallback (`/deutsch wahl N`). The network channel accepts any remote version.
3. **Data, not code.** Missions, threats, the barter table and the enchantment catalogue are data files; Java loads and indexes them.
4. **Optional everything.** Waystones/Balm are compile-only dependencies, touched only when present.
5. **Pure logic stays pure.** `campaign/*`, `ImageFit`, `PanelMath`, `NotebookCodec`, `Ledger` contain no game state, so they are unit-tested.

## Startup order

| Step | Where | What |
|---|---|---|
| Mod construction | `DeutschQuest()` | Registers the items (`coin`, `blueprint`), the arena chunk generator, the loot-modifier codec, and the handler objects `Events`, `RogueEvents`, `Abilities`, `StorageLock`, `StructureGuard.Events` |
| `FMLCommonSetupEvent` | `DeutschQuest.setup` | `Settings.load`, `Migration.retireQuestBook`, `WaystonesCompat.init` (only with Waystones and Balm), structure guard and diagnostics setup, `Net.register` |
| `FMLClientSetupEvent` | `DeutschQuestClient.ModBus` | Key binding, packet handlers for panels, chest, notebook and coin HUD, image folder |
| `RegisterCommandsEvent` | `DeutschQuest.onCommands` | `Commands.register`; test commands if `-Ddq.test` is set |
| `ServerStartedEvent` | `DeutschQuest.onStarted` | `Bestiary.init` and, in test mode, the memory census |

`Platform` hides the loader-specific lookups (config dir, mod list, a mod's root path).

## Packages

| Package | Role |
|---|---|
| (root) | `DeutschQuest`, `Settings` / `DqConfig` (the settings and their Forge config), `Net` (channel and packets), `Panel` (the dialog model), `Commands`, `Events`, `Bestiary`, `PlayerData` / `DataStore`, `Msg`, `PiglinBarter`, `NotebookCodec` |
| `rogue` | The game itself, see below |
| `campaign` | Pure model of the campaign: the lead graph, families, rewards, barter, recoveries, `CampaignState` |
| `worldgen` | The structure guard: `StructureGuard` (piece-level overlap check per dimension), `Ledger` (kept boxes), `Tiers` (rarity tiers from the placements) |
| `perf` | Diagnostics: `OptimizationCheck`, `MixinOverlap` (reads mod jars and reports overlapping mixins), `MemoryWatch` |
| `compat` | `WaystonesCompat` (blocks teleports on expeditions) |
| `mixin` | `ChunkGeneratorMixin` (the guard hook), `MinecraftMixin` (image folder), two accessors |
| `client` | Screens (`PanelScreen`, `NotebookScreen`, `CampChestScreen`, `DqTitleScreen`), the image folder (`ImageSlots`, `ImageFit`, `ImageEvents`), `DevProbe` (rig driver, only with a system property) |

## The `rogue` package

| Class | Role |
|---|---|
| `Arrival` | The loading screen for a login and for the start of an expedition (below) |
| `Camp`, `Hall`, `Prefab`, `Skin`, `Ground`, `Regions`, `Facilities` | The camp dimension: layout (version in WORKFLOW.md), houses re-skinned from templates, the workstations and where they stand |
| `Campaign`, `CampaignUi`, `Gate`, `Recoveries`, `Companions` | Tiers, unlocks, the run loop (go out, extract, come back), recovery of lost gear, companions |
| `Missions`, `Objectives`, `Threats`, `Boss`, `Dims`, `ArenaGenerator`, `StructureChests` | Expeditions: a mission per vanilla structure, objectives, enemies, the arena dimension and its generator |
| `Research`, `Enchants`, `EnchantBrowser`, `EnchantMask`-side client code | Enchantment research (sample, levels, time, materials), glyph masking, the catalogue |
| `Shop`, `Market`, `Stalls`, `Gifts`, `Loadout`, `Stash`, `Upgrades`, `Abilities` | Economy and gear: coins, the shop and stalls, the loadout, the storage hall, abilities |
| `RogueEvents`, `StorageLock`, `Migration` | Forge event handlers for the camp and expeditions; the storage recipe lock; removal of old quest chapters |
| `RogueData`, `Labels`, `Ui`, `RogueUi`, `Wall`, `Gallery`, `GalleryPacker`, `Vanilla` | Per-player state, names, panel helpers, the wall of missions, the gallery of workstations |
| `RogueLab`, `RogueSelfTest`, `TestMode` | Test tooling (see TESTING.md) |

## Networking (`Net`)

One `SimpleChannel` `deutschquest:main`, protocol `"1"`, accepting any remote version (`clientAcceptedVersions(v -> true)`), so the client part is optional.

| Message | Direction | Content |
|---|---|---|
| `Panel` (dialog) | server → client | A `Panel`: title, text, cards and buttons |
| `Answer` | client → server | The 0-based index of the pressed button, or -1 |
| `Action` | client → server | `2` opens the bestiary (the K key); anything else cancels the open dialog |
| `NotebookData` / `NotebookReq` | server → client / client → server | The bestiary pages and a request for one |
| `Coins` | server → client | The coin balance for the HUD |
| `Loading` | server → client | A line of text and a percentage for the loading screen; a negative percentage closes it |
| `Known`, `ChestStyle` | server → client | Which enchantments are researched; the look of the camp chest screen |

`Net.panel(player, panel, handler)` shows a panel and returns the index (or -1) to `handler`. Without the client mod the same panel is sent as chat lines with buttons
(`/deutsch wahl N`). `Net.supportsScreen` asks `CHANNEL.isRemotePresent(connection)`, guarded against a missing connection (fake players in tests).

## The loading screen

`rogue/Arrival` keeps one job per player. `atLogin` (about 3 s) and `atDeparture` (about 2.5 s, when an expedition starts) send `Net.Loading` packets; the client opens `client/LoadingScreen`
(not pausing, so the server keeps working; the picture of the `loading` slot of the image folder behind a dark veil, a bar, one line of text). While a job runs the player cannot be hurt
(`RogueEvents.safe`). Each tick `Arrival.tick` moves the bar; at the second step it takes other mods' handbooks out of the inventory (`Gifts.strip`); when the minimum time is over and
the chunk under the player is loaded (or after 15 s at the latest) it sends the closing packet and runs the follow-up (the welcome menu, the briefing). The client closes the screen by itself
after 20 s without news. Without the client part (a vanilla client) nothing is sent and the follow-up runs at once.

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

The interact events are cancelled with `setCanceled(true)` + `setCancellationResult(...)`. Both hands fire the events; handlers act on the main hand and on the server only.

## Client code isolation

Client classes live in `dev.deutschquest.client` and are registered with `@Mod.EventBusSubscriber(value = Dist.CLIENT)` (nested `ModBus` and `ForgeBus` classes), so a
dedicated server never loads them. `Net` carries static `Consumer` hooks that the client sets in its setup event; the common code never references client classes.

## Optional integrations

* **Waystones** (`WaystonesCompat`): Balm's event bus (`Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, …)`); the handler cancels the teleport of a player on an expedition.
* Compiled against jars in `compile-libs/` (compile-only, downloaded by Gradle, never shipped).
