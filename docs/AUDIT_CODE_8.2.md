# Code audit of 8.2.0: what has grown too large, what was left behind, what is inconsistent

**How this was made.** By measuring (line counts per file and package), by a script that lists methods and classes nobody calls (each hit was then checked by hand with a search for the name),
and by reading the places where two systems do the same job. Nothing was changed. **Not done:** no profiling, no playthrough, and the script cannot see calls through reflection or data files, so
every "unused" below is "nobody in the code calls it", which I checked for each name.

> **Update, 8.2.1:** step 1 of section 6 and the old board/intel part of step 2 are done (see the changelog). Sections 2, 5 and the rest of 3 and 4 still stand: `Loadout`, `Hall.mayBreak` and the other dead methods, `intelMenu`, the keywords data and `Migration` are gone; the notebook naming, the language question, `perf/`, `worldgen/` and the dev tooling are not touched.

## 1. How big it is

| Part | Files | Lines |
| --- | ---: | ---: |
| `rogue/` (camp, missions, research, UI, tests) | 46 | 14,220 |
| `client/` | 19 | 2,362 |
| main package (`Bestiary`, `Commands`, `Net`, config ...) | 14 | 1,813 |
| `campaign/` (lead and recovery model) | 8 | 1,259 |
| `perf/` (diagnostics) | 3 | 1,086 |
| `worldgen/` (structure guard) | 3 | 793 |
| `mixin/`, `compat/` | 4 | 102 |
| **All** | **97** | **21,635** |

The biggest files: `Missions` 1,548, `Camp` 969, `Objectives` 893, `Threats` 823, `Hall` 768, `RogueSelfTest` 658, `Facilities` 506, `MixinOverlap` 502, `Abilities` 495, `Shop` 493.
Tests: 17 test classes, 97 tests. They cover the pure logic (`campaign/`, codecs, layout maths, data files). **Nothing in `Missions`, `Objectives`, `Threats`, `Hall` or `Camp` has a unit test**; those are covered only by the in-game self-test,
which needs a full Minecraft client and cannot run in an ordinary build.

## 2. What does not belong to "a roguelite camp" (the reason it feels too large)

The vision is: camp, expeditions, research, catalogue, bestiary. These parts are none of that:

| Part | Lines | What it is | Suggestion |
| --- | ---: | --- | --- |
| `perf/` (`OptimizationCheck`, `MemoryWatch`, `MixinOverlap`) + 3 tests + `docs/PERFORMANCE.md` | 1,086 | Reports on the player's other mods (memory, mixin overlaps, performance settings). Written for the author's modpack. | Move to its own mod, as was done for the pictures. |
| `worldgen/` (`StructureGuard`, `Ledger`, `Tiers`) + 6 settings + `LedgerTest` | 793 | Stops structures overlapping in normal worlds (replaces "No Structure Overlap"). Expeditions do not use it. | Its own mod, or drop it. **Decision for you:** do you still want it? |
| `PiglinBarter`, `data/.../barter.json`, loot modifier | 67 | Extra barter offers tied to campaign flags. | Keep only if you use it; it is a side feature. |
| Enchanted-book art (`client/EnchantedBooks`, `docs/BOOKS.md`, `tools/gen_book_layers.py`, 12 textures, a model override) | 127 + assets | Cosmetic recolouring of every enchanted book. Supports research but is not needed by it. | Its own mod, or keep. |
| `Gifts`, `StorageLock`, `compat/WaystonesCompat` | 191 | Compatibility glue for other mods (handbooks taken from the inventory, storage recipes removed, waypoints blocked on expeditions). | Keep, but they are the reason the mod "knows" the pack. |
| **Developer tooling inside the shipped jar:** `RogueSelfTest` 658, `RogueLab` 329, `Gallery` 310, `GalleryPacker` 52, `TestMode` 128, `client/DevProbe`, `client/ShotHook`, and the `/deutsch rogue ...` test commands | 1,811 | Self-test, lab, structure gallery dimension, probe driver. Players never use them, yet they ship and load in every game. | Move into a separate `dev` source set that is not packed into the release jar (the gallery dimension's data files would stay with it). |

Taking out `perf/`, `worldgen/` and the dev tooling would remove about 3,700 lines (17 %) from the release jar without touching gameplay.

## 3. Two systems for the same job (the clearest inconsistency)

1. **Two ways to start an expedition.** The real one is the planning table: `CampaignUi.openMap` (leads) -> `Missions.startLead`. The older one is the board of three offers:
   `RogueUi.openBoard` -> `RogueUi.detail` -> `Missions.start(Offer)`, with its own end-of-run branch (`Missions.complete`, the old branch in `Missions.end`).
   **Nothing in normal play opens the old board any more**: `Camp.BOARD` opens the map; `openBoard` is reached only by `/deutsch rogue ui board`, and `openAllMissions` only from the test-mode card.
   `Missions.offers`, `Missions.start`, `complete` and the matching pieces of `Missions` (1,548 lines in all) are now used by the test tools and the self-test.
2. **Two kinds of intel.** The old one is stored per structure id (`RogueData.Rec.intel`, set in `RogueUi.intelMenu`, read by `Missions.start`). The new one is a bit mask per lead (`Lead.mask`, bought in `CampaignUi.study`).
   `RogueUi.intelMenu` has **no caller outside itself**: it is dead. Its text ("Wähle eines der Ziele, die an der Einsatztafel hängen") describes a board that is not there.
3. **Two storages.** The hall's barrels (`Stash`, `Hall`) are the camp's storage. `Loadout` still has the older stash methods (`addToStash`, `countInStash`, `takeFromStash`: never called) and its class comment still says
   "the stash (safe at all times)".
4. **Two vocabularies.** "Rückholstein" / "extraction point" / "Rückholung"; "Lagerhalle" / "hall" / "stash" / "Lager"; "Einsatzzentrale" / "planning room"; "Einsatztafel" (gone) / "map". The code, the German texts and the docs
   each use their own set.
5. **"Notebook" is a bestiary.** `NotebookScreen`, `NotebookCodec`, `NotebookButton`, the setting `notebookButton`, the key's id `menu`, the lang line "Open the bestiary" and the data field `notebook` are all left from the old
   German notebook. The feature has been the bestiary since 8.0.0.

## 4. Left behind (dead code and data)

Checked one by one: nothing calls these.

| Where | What |
| --- | --- |
| `Platform.java` | `allModIds`, `modPath` |
| `Msg.java` | `mmss` |
| `DqConfig.java` | `dbl` (helper for a double setting no setting uses) |
| `campaign/Recovery.java` | `extraGuards` |
| `rogue/Hall.java` | `mayBreak` |
| `rogue/Loadout.java` | `addToStash`, `countInStash`, `takeFromStash` |
| `rogue/CampaignUi.java` | `stateWord` |
| `rogue/Threats.java` | `Guard.withDrops` |
| `rogue/Objectives.java` | `keysOf` |
| `rogue/Upgrades.java` | `capacity` |
| `rogue/Missions.java` | `inRunDimension`, `itemOf` |
| `worldgen/StructureGuard.java` | `counters` |
| `rogue/RogueUi.java` | `intelMenu` (and `openBoard`, `detail`, `openAllMissions` if the old board goes, see 3.1) |

Leftovers of the German-learning layer that still sit in the code and data:

* `Enchants.Info.keywords` and the **keywords column of `enchants.tsv`** (its header still says "Stichwörter für die Stichwort-Prüfung", a check that was removed in 8.0.0). The data is read and carried and never used.
* `Migration.retireQuestBook` and the setting `retireQuestBook` (moves the old FTB quest chapters of the learning layer, once); the sweep for the tag `dq_punish` in `Camp.java`. Only worlds from before 7.0.0 can need them.
* Wording: `CampaignUi` is documented as "the German study" and has `study` / `openStudy`; a comment in `Research.java` says "when no German question is asked".
* `Settings.defaultGerman` / `client/GermanDefault`: switches the game language to German once at first start. Intended, but it is a hidden behaviour and nothing in the docs' first page says so.
* `tools/content/beast_facts.py` needs the author's mod jars; the generated `bestiary_facts.tsv` is what ships.

## 5. Inconsistencies

1. **Language.** 242 player-visible texts are German literals in Java (`Component.literal`); only 12 use translation keys, and `lang/en_us.json` has 4 lines, one of them half German ("Coin (Münze)"). So the language files do nothing, and an
   English player gets German. If German-only is the decision, say so and remove `en_us.json`; if not, the texts need to move into the lang files (a large but mechanical job).
2. **Tiers 4 and 5** are built (second and third wolf, big hall, wireless terminals, dark wall) but cannot be reached outside test mode (found in 8.1.0, not changed).
3. **Docs vs code.** `WORKFLOW.md` still says the release zip holds only one jar and describes a lean "stop after compile" mode that was agreed in an earlier session; `DESIGN_NOTES.md` (long) describes a mod that no longer exists and is marked
   "history"; `AUDIT_8.1.md` and this file overlap. Fourteen docs for a mod of this size is a lot; five would do (README, ROGUELITE, ARCHITECTURE, CONFIGURATION, CHANGELOG), the rest could be an `archive/` folder.
4. **Settings.** `Settings` mixes player options (title screen, notebook button), pack-admin options (structure guard, optimisation check, memory watch, storage locks) and one-off migration flags. The config file has 17 entries; I count about five that concern the game itself (title screen, bestiary button, language, enchantment catalogue, storage locks); the rest are for pack admins.
5. **Class size.** `Missions` holds the run's lifecycle, the arena set-up, guard spawning, the old mission path, the extraction block, the save/restore of runs and the HUD texts. Splitting along those lines (set-up / lifecycle / persistence)
   would make each part testable.

## 6. What I would do, in this order

1. **Delete what nobody calls** (section 4 list, the old board/intel menu if you agree to 7, the keywords data). Low risk, a few hundred lines, the compiler proves it.
2. **Remove the old board path** (3.1 and 3.2) and keep one way to start a mission. Test tools then use `startLead` or a small helper. Medium risk: the self-test uses the old path, so it needs adapting first. This is the biggest single cleanup of `Missions`.
3. **Move the dev tooling out of the release jar** (section 2, last row). Low risk, no gameplay change, 8 % smaller.
4. **Split off `perf/` and `worldgen/`** as separate mods (or delete them, your call). Low risk, 9 % smaller; same pattern as Folder Images.
5. **Rename the leftovers** (notebook -> bestiary, "study" -> "dossier", one vocabulary for the places). Mechanical, touches many files; best done in one commit after 1 to 3 so the diff stays readable.
6. **Decide on language** (5.1) and on tiers 4 and 5 (5.2).
7. **Add unit tests for what can be tested:** after step 2, move the pure rules out of `Missions`/`Objectives` (reward maths, objective state, extraction timing) into classes without Minecraft types.

Questions that only you can answer: keep the structure guard? keep the diagnostics? keep the book art? German only, or translatable? tiers 4 and 5 reachable or deleted?
