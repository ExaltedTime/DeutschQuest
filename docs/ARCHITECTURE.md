# Architecture

A code tour of `src/main/java/dev/deutschquest/` (about 7,000 lines). Mod id `deutschquest`, package `dev.deutschquest`, entry class `DeutschQuest`.

## Design principles

1. **The server owns the game.** Questions, grading, rewards and punishments run on the server thread. The client only shows a screen and sends the answer back.
2. **No registry entries.** The mod adds no blocks, items or entities (the "stamp" is vanilla paper with an NBT flag; punishment monsters are vanilla and modded mobs).
   The only registry entry is a global-loot-modifier codec, which Forge does not sync, so a client without the mod can still join.
3. **Data, not code.** German content, quests, gates and structures are data files; Java loads and indexes them.
4. **Optional everything.** FTB Quests, Waystones/Balm and Jade are compile-only dependencies, touched only when the mod is present.
5. **Pure logic stays pure.** `Answers`, `Grammar`, `Vocab`, `Word`, `Levels`, `Catalog` contain no Minecraft classes.

## Startup order

| Step | Where | What |
|---|---|---|
| Mod construction | `DeutschQuest()` | Registers the loot-modifier codec (`DeferredRegister`), the `setup` listener, and the event handler objects `Events`, `Moments`, `Fishing` on the Forge bus |
| `FMLCommonSetupEvent` | `DeutschQuest.setup` | `Settings.load` → `QuestInstaller.install` → `WaystonesCompat.init` (if Waystones and Balm are loaded) → `Vocab.ensureLoaded` → `Packs.loadExternal` → `Lore.load` → `ScenarioService.load` (shipped scenarios, then data packs from the config folder) → `Net.register` |
| `FMLClientSetupEvent` | `DeutschQuestClient.ModBus` | Loads vocabulary on the client, wires the packet handlers to `QuestionScreen`, decides whether the crosshair label is on (off if Jade is installed) |
| `RegisterCommandsEvent` | `DeutschQuest.onCommands` | `Commands.register`; test commands if `-Ddq.test` is set |
| `ServerStartedEvent` | `DeutschQuest.onStarted` | `Fishing.selfCheck`, (`QuestCheck.run` in test mode), `Packs.validate`, `Lore.validate`, `Punish.discover` |

`Packs.loadExternal` loads, in this order: content shipped by other mods (`data/<modid>/deutschquest/…`), the config folder, the compat name packs (`compat/index.txt`, only installed
mods), and plugins found by `ServiceLoader` (`BuiltinPlugin` is one). `Platform` hides the loader-specific lookups (config dir, mod list, a mod's root path).

## Question lifecycle

```
trigger (event, command, minigame)
   └─> Quiz.ask / Quiz.next / Quiz.startRound
         ├─ pick an Item (Word or GrammarItem): Leitner box + study range, or the given item
         ├─ build(PlayerData, Item, box, fresh)  →  Question {kind, options, correct, hard, reading, callback, intro}
         ├─ PENDING[uuid] = question
         └─ send()  ──────────────►  Net.Question packet → QuestionScreen   (or chat lines + buttons if the client lacks the mod)
                                                         │
player answers ──► Net.Answer / chat / /deutsch pick ────┘
   └─> Quiz.answer(player, text)
         ├─ reading phase? show the question without the passage and return
         ├─ grade (choice index, or Answers.check* for typed answers) → CORRECT | ALMOST | WRONG
         └─> finish(): feedback text, deck update, rewards, Punish.onWrong / onCorrect, DeutschQuestEvents.ANSWERED
               ├─ callback != null: hand the verdict to the caller (chest, trade, fishing, waystone, …)
               └─ else afterQuestion(): next question of a round, combo, daily goal
```

`PENDING` holds at most one question per player. A *callback question* (`q.callback != null`) cannot be hinted.
`Question.reading` is the hard-mode first phase (passage alone, one button).

`Quiz.build` decides the question kind from the Leitner box (one box higher in hard mode, except for brand-new words): box 1 is a choice (German↔English), box 2 adds the article question and cloze, box 3 is mostly typed (plus article and cloze), box 4 and above are typed or cloze. In hard mode the article question is dropped.
`Quiz.distractors` (vocabulary: same word class/article/length/level; in hard mode also words that look like the right one) and `Options.balance` (reading questions of the topics `chronik` and `text`: wrong options are the right answers of other entries, taken from the same theme/mod first, starting the same way, of similar length and echoing the passage; the right option is never the only longest or shortest; applies in both modes, five options in hard mode, four otherwise) implement the option rules. Questions of other topics keep their own options.

## Networking (`Net`)

One `SimpleChannel` `deutschquest:main`, protocol `"1"`, accepting any remote version (`clientAcceptedVersions(v -> true)`), so the client part is optional.

| Message | Direction | Content |
|---|---|---|
| `Question` | server → client | Text lines (as components), option strings, `canHint` |
| `Hint` | server → client | One component shown at the bottom of the screen |
| `Answer` | client → server | The typed text or option number |
| `Write` / `Submit` | server → client / client → server | The multi-line writing screen (title, lines, word bounds, draft, voice allowed) and its result (submit or later) |
| `Speak` | server → client | A German text to read aloud with the computer's own voice |
| `Voice` / `Transcript` | client → server / server → client | A recorded clip in 30 kB chunks (only while a writing screen is open and voice is allowed) and its transcript |
| `Action` | client → server | `0` hint, `2` open the menu, anything else cancels a dialog |

`Net.dialog(player, lines, options, handler)` shows a choice dialog (the menu, settings) with the same screen and returns the 0-based index (or -1) to `handler`. Without the client it falls back to
chat buttons (`/deutsch wahl N`). `Net.supportsScreen` asks `CHANNEL.isRemotePresent(connection)`, guarded against a missing connection (fake players in tests).

## Persistence

`DataStore` is a `SavedData` named `deutschquest` in the overworld's data storage: a map UUID → `PlayerData`. `PlayerData.toNbt/fromNbt` write every field; a new field must
supply a default for old saves (see `hardQuestions`). `of(uuid)` marks the data dirty and rolls the day counters.

## Event hooks (`Events`, `Moments`, `Fishing`)

| Forge event | Handler | Purpose |
|---|---|---|
| `PlayerLoggedInEvent`, `PlayerLoggedOutEvent`, `PlayerEvent.Clone` + `PlayerRespawnEvent` | `Events` | Reset state, detach boss bars from the old player entity after respawn |
| `TickEvent.ServerTickEvent` (END) | `Events.onTick` | Once per second: `Punish.tick`, then for each player `everySecond` (gates, minigames, biome label, `Lore.tick`, `Moments.tick`, daily-goal bonus, inventory scan for word discovery, periodic pop-up quiz) |
| `ServerChatEvent` | `Events.onChat` | A typed answer while a question is open (message cancelled; `!` prefix = normal chat) |
| `PlayerSleepInBedEvent` | `Events` | Good-night riddle (`Minigames.allowSleep`) |
| `BlockEvent.BreakEvent` | `Events` | Gates, word discovery, crop/ore bonus questions |
| `AttackEntityEvent`, `LivingDeathEvent` | `Events` | Word discovery, `Lore.onKill`, boss victory speech, tutoring-monster kills |
| `PlayerInteractEvent.EntityInteract` | `Events` | Teacher villager, `Trading.onUse`, entity gates, hard-focus lock |
| `PlayerInteractEvent.RightClickBlock` | `Events` | `Chests.onUse`, `Moments.onLectern`, block/item gates |
| `PlayerInteractEvent.RightClickItem` | `Events` | The stamp (`Stempel.use`), hard-focus lock |
| `PlayerWakeUpEvent` | `Moments` | Weather report |
| `TickEvent.ServerTickEvent` | `Fishing` | Reads the bobber's `biting` flag |

The interact events are cancelled with `setCanceled(true)` + `setCancellationResult(FAIL | SUCCESS)` (`Events.deny`). Both hands fire the events; handlers
only act on the main hand, and server side only (`!level.isClientSide`).

**Fishing** reads `FishingHook.biting`, a private field. It is reached through `ObfuscationReflectionHelper.findField(FishingHook.class, "f_37099_")` (the SRG name, valid at runtime in
production). `Fishing.selfCheck()` runs at server start and switches the feature off with a warning if the field cannot be found (a different Forge/mapping version).

## Class reference

| Class | Role |
|---|---|
| `DeutschQuest` | Mod entry point, startup order, `data(player)` accessor |
| `Settings` | the current values as public static fields; `DqConfig` defines them as a Forge config (`settings.toml`) and copies the file into them; the old `settings.json` is imported once |
| `Platform` | Config dir, mod list, a mod's root path |
| `Vocab`, `Word`, `Grammar`, `GrammarItem`, `Item`, `Catalog`, `Levels` | Content model and indexes (pure logic) |
| `Packs` | Loads content from other mods, the config folder, compat packs and plugins; validates ids |
| `Answers` | Answer checking: normalisation, one-typo tolerance, article rules, cloze (pure logic) |
| `Quiz` | Question picking, building, sending, grading, rounds, rewards; the hard-mode rules |
| `Net` | Channel, packets, dialogs, chat fallback |
| `PlayerData`, `DataStore` | Per-player state and its saved-data holder |
| `Events` | Most Forge event handlers; the per-second ticker; welcome message; teacher villager |
| `Moments` | Boss riddles, near-death call, portal question, weather report, lecterns |
| `Chests`, `Trading`, `Fishing` | The three "built into the action" hooks |
| `Minigames` | Artikel-Tore, Wortjagd, Satzbau (centred, pausing), bonus questions, sleep riddle, victory speech |
| `Bestiary` | The notebook's creature chapter: registry scan, sightings, kills, observed loot, pages for the notebook packet |
| `Punish` | Tutoring monsters: discovery of the mob pool, spawning (retries other candidates), tracking, escalation, removal of strays saved in chunks |
| `CrossWorld` | The per-player profile in the config folder that carries cards and the skill model between worlds (merge on login, save on logout and every five minutes) |
| `Stempel` | The paper stamp and the in-game menu |
| `Calm` | The quiet start: baseline of what is already true on arrival, quiet time, pacing of questions nobody asked for (used by `Lore`, `Minigames.discoveryQuestion`, the periodic word) |
| `perf.OptimizationCheck`, `MixinOverlap`, `MemoryWatch` | Diagnostics for resource use. `MixinOverlap` reads mod jars (mixin configs, ASM annotations of the mixin classes, refmaps) and finds methods that two mods change in ways that cannot both apply; the gate asks each config's own plug-in (`Config.allConfigs` of the Mixin library, read by reflection) whether a mixin is really applied. `OptimizationCheck` runs it on a daemon thread at start, adds the collisions found in `latest.log` and the memory-saving settings that are off. `MemoryWatch` takes the JVM's class histogram (`DiagnosticCommand.gcClassHistogram`) when memory stays high and after leaving a world |
| `worldgen.StructureGuard`, `Ledger`, `Tiers` | The structure guard: piece-level overlap check per dimension, rarity tiers from the placements, ahead-of-time prediction of landmarks. Called from `mixin.ChunkGeneratorMixin` (hooks `ChunkGenerator.createStructures` and the `Structure.generate` call in `tryGenerateStructure`); `mixin.StructureManagerAccessor` and `StructurePlacementAccessor` read two private fields |
| `Gates` | Data-driven locks |
| `Lore`, `Journal` | Story entries (triggers, polling, rewards; one unread story per new structure instance) and the notebook (`Journal` sends the found entries; client: `NotebookScreen`, `NotebookButton`; without the client mod, one written book per mod) |
| `ScenarioService`, `ScenarioTestDriver`, `StorageReport`, `Milestones` | Scenario state machine on the server (stages, judging, rewards, data packs, listening stage), the test driver, the chest scan for the storage report, the milestone advancements |
| `LlmService`, `LearningGlue`, `LearningExport` | Builds the LLM gateway from settings and environment; records every answer into the skill model; export and deletion of learning data |
| `VoiceService` | Accepts a recorded clip, validates it, transcribes it through the gateway, returns the transcript |
| `llm/*` | Plain Java: provider interface, Groq client, quota ledger, play-time pacer, prompt factory, response validator, gateway (see LLM_GATEWAY.md) |
| `learning/*` | Plain Java: skills, mastery update, difficulty band, task selection, dashboard (see LEARNING_ENGINE.md) |
| `scenario/*` | Plain Java: expression evaluator, scenario model, validator, session state machine, offline rubric, reward policy |
| `voice/*` | Plain Java: WAV validation, chunk reassembly, the text-to-speech command builder |
| `QuestInstaller`, `QuestCheck` | Writes FTB Quests chapters for installed mods; test-only id checker |
| `StructureBooks` | Global loot modifier that adds Fundstück books |
| `Commands` | `/deutsch` (operator tools and chat fallbacks) |
| `Msg` | Chat text helpers (German with an English hover, buttons, titles) |
| `Api`, `BuiltinPlugin`, `api/*` | The plugin API and event listeners for other mods |
| `compat/WaystonesCompat` | Balm event handlers for Waystones |
| `compat/JadeCompat` | Jade plugin (`@WailaPlugin`) |
| `client/DeutschQuestClient` | Key bindings, tooltip hook, crosshair label, packet wiring |
| `client/QuestionScreen` | The pausing screen |
| `client/WritingScreen`, `client/Mic`, `client/Tts` | The pausing writing screen with word counter and microphone button; the push-to-talk recorder; reading text aloud (Windows System.Speech, macOS `say`) |

## Client code isolation

Client classes live in `dev.deutschquest.client` and are registered with `@Mod.EventBusSubscriber(value = Dist.CLIENT)` (nested `ModBus` and `ForgeBus` classes), so a dedicated server never loads them.
`Net` carries `clientQuestion`/`clientHint` hooks (plain static `Consumer`s) that the client sets in its setup event; the common code never references client classes.

## Optional integrations

* **Waystones** (`WaystonesCompat`): Balm's event bus (`Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, …)`). The handler cancels the `Pre` event, asks a question, and on a right answer calls
  `WaystonesAPI.forceTeleport(context)` after zeroing the XP cost and cooldown. Cancelling makes Waystones print its own "cancelled" line.
* **Jade** (`JadeCompat`): a `@WailaPlugin` class that Jade finds by annotation scan; it is never loaded without Jade.
* **FTB Quests**: no code dependency; `QuestInstaller` writes SNBT files.
* All three are compiled against jars in `compile-libs/` (compile-only, downloaded by Gradle, never shipped).
