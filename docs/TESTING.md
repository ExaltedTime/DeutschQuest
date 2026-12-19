# Testing

> **Since 7.3.0 the mod has no language model and no voice recording** (the Groq gateway, push-to-talk transcription, the key screen and the Prüfstand were removed). Passages below that describe them are history; the keyword rubric judges written answers, and the listening exercise is read aloud locally.

DeutschQuest has a JUnit 5 suite for its plain-Java parts (`./gradlew test`: 46 tests for the LLM gateway, 23 for the learning engine) and is otherwise tested by running a **real Forge 1.20.1 server** and driving it with scripted clients and server-side test hooks. This file lists the setup, the hooks, what was
verified and what was not. Be sceptical about anything in the "not verified" list.

## Setup

See [DEVELOPMENT.md](DEVELOPMENT.md#running-a-real-test-server). In short: Forge installer, the reobfuscated jar in `mods/`, `online-mode=false`, port `25570`, `-Ddq.test=true`, console through a FIFO.

### Bot scripts (`tools/test/`)

[mineflayer](https://github.com/PrismarineJS/mineflayer) bots join as a vanilla 1.20.1 client (`npm install` in `tools/test`, then `node <script>.js`). `Tester` is an operator, `Tester2`/`Tester3` are not.
A vanilla bot gets the **chat fallback** of every question and menu, which makes the whole logic observable as text.

| Script | What it checks |
|---|---|
| `fg.js` | Welcome message, the stamp item with its NBT, `/deutsch quiz` offers options, a wrong answer spawns a tutoring monster |
| `menu.js` | Non-operators get "unknown command" for `/deutsch quiz`, `/deutsch runde`; no buttons in the welcome message; the stamp menu: main → progress → back → settings → set range |
| `struct.js` | `/place` and `/locate` for the three custom ruins |
| `box2.js` | Locates a natural Lesehalle and prints, for points around it, whether the player is "inside" by the start box and by the pieces (needs the test command `/dqbox`) |
| `vs.js` | `/loot give` for 17 vanilla chest tables (a Fundstück book should drop from each mapped one); places an igloo and checks a structure entry fires |
| `hard.js` | Hard mode: the passage is shown alone with one button, then the question without it, with five options |
| `voc.js` | Vocabulary choices have five options of the same article; typed questions ask for the article |
| `pun.js` | Repeated wrong answers each spawn a monster |

The scripts are small and not robust (fixed sleeps, regex on chat text); they are an aid, not a framework.

### Server-side test hooks (only with `-Ddq.test=true`)

* `/dqtestway` – with Waystones loaded: creates a **fake player** (`FakePlayerFactory`), and runs two teleports to the first known waystone, answering the question right and wrong through
  `Quiz.testAnswer`, logging the results with the prefix `[test]`.
* `/dqbox <structure>` – prints the structure start's bounding box and whether the player is inside it and inside one of its pieces (`Lore.insideStructure`).
* `QuestCheck` – at server start, checks that every item, entity, biome, structure, dimension and advancement id in the active quest groups exists.
* `-Ddeutschquest.selftest=true` – at server start, spawns every tutoring-monster candidate once and logs `SELFTEST … N ok, M failed`.

## Verified (real Forge 47.4.29 server, reobfuscated jar)

* The mod loads alone: 4,224 words, 623 grammar and practice items, plugin loaded through `ServiceLoader`, no errors in the log. A vanilla-protocol client can join.
* **Questions:** welcome message, stamp item, `/deutsch quiz` and a round, typed and numbered answers, wrong answers spawn monsters (in a 12-question run, each of the 9 wrong answers produced a monster message; the other 3 were right), all 16 monster candidates spawn.
* **Menu:** every transition of the stamp menu through the chat fallback; non-operators cannot use operator commands.
* **Hard mode:** reading phase, five options, same-article vocabulary distractors, typed article questions. A simulation of the option padding on all 804 story entries: the right answer is the longest option 21 % of the time, down from 86 %.
* **Structures:** `/place` and `/locate` for the three ruins; the entry trigger uses pieces (a natural Lesehalle was probed at 9 points).
* **Vanilla structure content:** 24 entries load; the book loot modifier produced the matching book from all 16 mapped chest tables in a 12-roll test; a structure entry fired next to a placed structure.
* **FTB Quests:** the installer writes the chapters from nothing; a script confirmed the quest graph (one root, every quest reachable, no dependency on a mod quest); `QuestCheck` found 0 unknown ids among 214 (including the new advancement ids).
* **Waystones** (Waystones 14.1.21 + Balm 7.3.44) with a simulated player: the question is asked, a right answer teleports, a wrong one does not, and there is no second question.
* **Fishing:** the SRG field name resolves in production (`Fishing questions: bite detection ready`).
* A fresh clone of this repository builds (`./gradlew build`).

## Unit tests and the live API test

`./gradlew test` runs 134 tests in `src/test/java/dev/deutschquest/{llm,learning,scenario,voice}/` (gateway, pacing, transcription, skill model, scenario engine and all shipped scenarios, WAV/chunk/TTS-command handling). They need no Minecraft. `LiveGroqTest` calls the real API with all three planned models and runs only when `GROQ_API_KEY` is set in the environment
of the build (`GROQ_API_KEY=... ./gradlew test --tests '*LiveGroqTest'`); it writes `build/live-groq.txt`. In a real-server run the adaptive model was exercised through the chat fallback: an older save migrated with a backup, and after
14 answers the skills view showed separate recognition/production rates, evidence and recent mistakes.

## Verified later (2.7–2.12)

* Scenarios on a real server with the real Groq API (council, funkspruch); storage report with a fake player and a chest (`/dqstorage`); scenario data packs (valid, invalid, duplicate, junk file); all 18 structure templates load and `/place structure` works for all three ruins; tutoring monsters spawn for a simulated wrong answer (`/dqpunish`).
* 2.12.0: the people of the ruins are placed in naturally generated ruins (`/locate structure`, then `/dqinhabit`): villagers and pets with tags, names from the pool, dialog with the scenario list, scenario intro in the speaker's words, the story and question options. `/place structure` does **not** register a structure start, so the people do not appear in structures placed with it; test in generated ones. Not tested: any graphical client.
* Test commands (only with `-Ddq.test=true`): `/dqscenario <good|weak|inject|funk>`, `/dqstorage`, `/dqpunish`, `/dqbox`, `/dqinhabit <structure> <x y z> <option>`, `/dqtestway`.

## Not verified

* **Any graphical client.** The pausing `QuestionScreen`, the K key, key rebinding, German tooltips, the crosshair label, Jade's tooltip and the FTB Quests GUI have never been looked at in a real client in the Forge
  version. (The pausing behaviour was verified in the earlier Fabric version in a real client.)
* **Real multiplayer** with several clients; the behaviour of the stamp and menu on a real client.
* **A real bite while fishing**, a real chest opening, a real trade, a boss fight, a portal and a bed through the Forge build. These flows use the same code as the Fabric version, where they were exercised, but
  they were not re-run after the port (only the chat logic of the quiz was).
* **Waystones through its GUI**, warp stones and scrolls.
* **Corail Tombstone, Right Click Harvest** and the rest of the planned core mod list together with DeutschQuest.
* **Content mods on Forge.** Story entries and quest chains were written against the Fabric builds' ids; none of the content mods was run together with this build.
* **LLM feedback quality.** The pipeline works with all three models, but nobody has measured false corrections or missed errors on human-reviewed German; the plan's 100-sample gate is open (ROADMAP).
* **German language quality.** No native speaker has reviewed the texts, questions or distractors.
* **Performance** with a large pack, and long-running worlds.
* **Voice on Windows** (microphone, text-to-speech, the writing-screen button): see [VOICE.md](VOICE.md).
* **The new ruin layouts in a real world by eye** (they load and generate; nobody has walked through them), and the new story texts by a native speaker.

## Reproducing the figures

* Right-answer-is-longest audit: read each `lore/*.tsv` line (fields: `options` = field 7, `answer` = field 6) and compare the longest option with the answer; the rule is in `Options.balance`; `OptionLeakTest` measures it on the whole content (right option the only longest: 22 % in both modes, was 89 % in normal mode).
* Quest graph: parse `parts.json`, extract `id: "…"` and `dependencies: […]` of each quest, check that the dependencies exist, that the vanilla groups have one root and that every quest becomes reachable by
  repeatedly unlocking quests whose dependencies are done.
* 2.13.0: the Forge jars of Iron's Spells 'n Spellbooks, Mowzie's Mobs, Born in Chaos, L_Ender's Cataclysm and Dungeon Crawl (with Curios, GeckoLib, LionfishAPI, Iron's Lib and Player Animation Library) were loaded together with the mod on a test server: story entries, German names and the quest check load without unknown ids (`[questcheck] 271 ids checked, 0 unknown`), and the tutoring-monster pool was listed (`Punish.discover`). The start-up self-test (`-Ddeutschquest.selftest=true`) reports **every** mob as failed, vanilla ones too (nobody is online and the spawn chunk is not entity-ticking then), so it proves nothing; use `forceload add 8 8` and `/dqpunish` (with `-Ddq.test=true`) instead: 12 rounds spawned about 35 tutoring monsters, vanilla and modded (Born in Chaos, Cataclysm and Iron's Spells mobs), with no errors in the log. Artifacts and Relics were **not** started (Expandability and OctoLib are not on Modrinth); their ids were checked against the jars by script only. The Right Click Harvest hook was written from its jar and **not run** with the mod. Not tested: any graphical client, and the story entries and quests in play.
* 2.13.1: on a test server (seed 424242) `/dqwet` found no water around a located Lesehalle and 7 of 9 wet columns around a spot in an ocean, where `DryStructure` had refused to place one. `/dqgame` started jagd and satz everywhere and tor on land (not in the ocean). Not tested: the chase with a real player, the bed riddle punishment in play, any graphical client.
* 2.14.0: the answer screen, the notebook button and screen are client code: they compile and the server side builds the packets, but they were **not seen** on a real client. The reading-question rule is covered by `ContentFilesTest`.
* 3.0.0: all nine sites. `/locate structure deutschquest:<site>` finds each of the six new ones; they generate (not in water, `/dqwet`), get their inhabitant and pet (`/dqinhabit <site> <x y z> <option>`), the dialog lists the focus and its options. Unit tests: `WorldgenFilesTest`, `InhabitantsTest` (one focus per site and scenario, topics exist, at least 30 exercises per focus). Layouts were checked as block data (lectern, containers, entrance), not by eye.

## 3.6.0

* 3.7.0 performance diagnostics: unit tests `MixinOverlapTest` (jars generated with ASM: overwrite against inject, the same redirect with names unified through the refmap, redirects of different calls, a plug-in that switches a mixin off, merged methods with the same and with different descriptors), `OptimizationCheckTest` (settings that are off, toml and properties, two renderers, quoting Mixin's collisions from a log) and `MemoryWatchTest` (histogram parsing, retained worlds, the JVM's own histogram). Live check: the test server with Embeddium, ImmediatelyFast, EntityCulling, Dynamic FPS, Smooth Boot, Fast Paintings, FerriteCore, ModernFix, Radium, Saturn, Neruina, Memory Leak Fix and Dimension Leak Fix: the report names the two collisions that Mixin logs (`Method overwrite conflict ... Skipping method`), 33 plug-ins are consulted, and the census with nobody online shows 529 LevelChunk and 5 ServerLevel. Not tested: a graphical client (the client-only mods were only read), AllTheLeaks (not downloadable), and the after-leaving census (it needs a client).
* Unit tests: `CalmTest` (quiet time, pacing, baseline window), `LedgerTest` (piece-level overlap, vertical axis, margin, add/remove/replace, storage round trip, tier thresholds).
* Structure guard on a real server (test pack plus ATi, AdoraBuild, Moog's, Awesome Dungeon: The End, Call of Yucatan, Bloxy's; Forge 47.4.29, reobfuscated jar, so the refmap is exercised): `/chunky` radius 1000 around 0,0 with seed 424242, then `python3 tools/test/structures_report.py <world> --kinds` on the saved world. Guard off: 2,004 structures, 152 kinds, 119 overlapping pairs. Guard on: 1,912, 152 kinds, 28 pairs. The world was then opened again (the log says "1912 kept structures remembered") and extended to radius 1160: 2,484 structures, 177 kinds, 50 pairs. The same area generated in 7:41 (off) and 6:45 (on). The log line "Structure guard: kept ... cancelled ..." is written when the overworld unloads (with `-Ddq.test` followed by the cancelled kinds).
* Server boots with installer version 12: FTB Quests loads 6 groups and 24 chapters of the test pack, `questcheck` 1,445 ids and 0 unknown.
* **Not checked:** the calm start in a running game (no client was available; the logic is covered by unit tests and the code paths were read, not played), the structure guard in the Nether, the End and modded dimensions (the overworld only), No Structure Overlap installed together with the guard (the guard stays off then; not run), and a world that already had structures before the guard was installed.

## 3.5.0

* 153 unit tests pass (`./gradlew test`): new checks in `QuestBookTest` (no leftover layout markers, unique positions, groups and icons valid, icon diversity per chapter) and `ContentFilesTest` (vocabulary, compat, story entries, exercises).
* Server with the test pack and `-Ddq.test=true`: boots, writes 18 chapters / 555 quests, FTB Quests loads 5 chapter groups, `questcheck` 971 ids / 0 unknown (seven Terramity advancements that do not load were dropped).
* Not tested: the other ~40 chapters on a server (their mods are not in the test pack or are CurseForge-only), ATi Structures on 1.20.1 (the jar read was a datapack-style build), the Eldritch End jar (Fabric build), anything in a graphical client (chapter look, backdrops, tall layouts, the sidebar groups).

## 3.5.1

* Tests pass again after the chapter changes. A server with nine of the new mods added to the test pack loaded 22 chapters / 579 quests and `questcheck` found 1,031 ids, 0 unknown. Scorched Guns, Better Nether, the Moog's structure mods, ATi / AdoraBuild structures and the other chapters could not be loaded in this test pack.
