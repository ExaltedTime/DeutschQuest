# Testing

Since 8.0.0 the mod has no learning layer, no language model and no voice recording; this file describes the tests of what is left.

## Unit tests (`./gradlew test`)

JUnit 5, plain Java only (no Minecraft bootstrap). About 100 tests in `src/test/java/dev/deutschquest/`:

| Area | Tests |
|---|---|
| `campaign/` | the lead graph, families, rewards, recovery ledger (`CampaignModelTest`, `CampaignT23Test`) |
| `rogue/` | data and rules (`RogueDataTest`, `RogueRulesTest`), campaign data files (`CampaignDataTest`), the gallery packer, the shipped data files (`RogueFilesTest`: enchantments, missions, threats, barter) |
| `client/` | panel and button layout maths, the book style |
| `worldgen/` | `LedgerTest`: piece-level overlap, vertical axis, margin, add/remove/replace, tier threshold |
| `perf/` | `MixinOverlapTest` (jars generated with ASM), `OptimizationCheckTest`, `MemoryWatchTest` |
| root | `BestiaryFilesTest`, `NotebookCodecTest`, `EventHandlerNamesTest` (no two `@SubscribeEvent` handlers may share class name, method and event type) |

To count the tests, parse `build/test-results/test/*.xml`.

## In-game self-test (`-Ddq.test=true`)

`rogue/RogueSelfTest` runs inside a real world and checks about 165 things (camp build, facilities, missions, research, shop, recovery, storage lock, ...).
It is started by the test command `/deutsch rogue selftest` or by the dev probe (below), and logs `[rogue-test] N passed, M failed`.

Other test commands (only with `-Ddq.test=true`): `/deutsch rogue probe|lab|gallery|ui|enchantdump|camp|go|endrun|tier|test|rebuild|coins|give` and `/dqbestiary`.
`-Ddq.test=true` also switches on a census of loaded objects in the memory report (`MemoryWatch`).

## The dev probe (client)

`client/DevProbe` drives a real client for screenshots and the self-test. It is only active with a system property:

| Property | Meaning |
|---|---|
| `-Ddq.probe.rogue=<dir>` | Run the rogue script and write screenshots into `<dir>` |
| `-Ddq.probe.script=...` | Steps separated by `;`: `cmd:<command>`, `shot:<name>`, `ans:N`, `click:<station>`, `tap`, `reload`, ... |
| `-Ddq.probe.title=<dir>` | Take a screenshot of the title screen |

The client needs a display. A headless run under `xvfb-run` with software rendering (`LIBGL_ALWAYS_SOFTWARE=1`) works. Libraries that need a network
or a GPU extension may have to be moved out of `mods/` for such a run.

## What was verified

* The mod loads alone and with a large modpack; the structure guard, the memory report and the optimisation check run at start.
* The camp, the expeditions, the research and the bestiary through the in-game self-test and screenshots (software rendering, 1280×720).
* The picture folder (now the separate mod Folder Images; its own `ImageFitTest` runs with `./gradlew -p folderimages test`) and screenshots of the title and loading screens.
* The extraction beam (screenshot from a headless client) and the loading screen before and after an expedition.

## Not verified

* **Real multiplayer** with several clients.
* **A balance playthrough** of the whole campaign; the numbers have been tested for plausibility, not played for hours.
* **Waystones through its GUI**: only the event hook was checked.
* **Other mods' interaction with the camp** on a real pack (for example a mod that explodes when a villager is touched).
* **Performance** on a large pack over long sessions.
* **German texts** have not been reviewed by a native speaker.

Older checks from 2.x to 7.x (quiz, scenarios, voice, FTB Quests) are in the version history; see the branch `archive/learning-layer-7.4.0`.
