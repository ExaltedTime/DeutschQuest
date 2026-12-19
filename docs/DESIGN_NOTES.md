# Design notes

Decisions, dead ends and bugs, in roughly the order they happened. Useful if you wonder why something is the way it is.

> **Since 8.0.0 this file is history.** The notes below describe DeutschQuest as a German-learning mod (questions, punishments, scenarios, quest book).
> That whole layer was removed in 8.0.0; the last version that has it is the branch `archive/learning-layer-7.4.0`. What the mod is now is in
> [ROGUELITE.md](ROGUELITE.md) and the [README](../README.md).

## Goal

Teach advanced German (B2 to C1) to one player who plays Minecraft anyway, **without a separate study mode**, mostly in single-player, with questions that interrupt the game, consequences that
matter. (Death was once tied to real-life work, the author's ten English presentations; that idea was dropped in 3.1.0.)

Standing requirements from the author that shaped the design: nothing on demand (everything hangs off normal gameplay); questions pause the game; wrong answers spawn monsters (including
monsters from other mods); jar-only delivery (the player installs other mods themselves); integrate with every mod that is installed.

## History

1. **Fabric 1.20.1, versions 1.0–1.8.** Vocabulary and grammar with spaced repetition, minigames, gates, a task tracker and focus timer, then step by step: loot-chest, trade and fishing questions, boss and portal
   moments, the pausing screen, story entries for 35 mods, tutoring monsters picked from all installed mods, then "work orders" given by villagers, replaced in 1.8 by quests for the JustQuests mod and three custom ruins.
   The Fabric project is not part of this repository.
2. **Forge 1.20.1, version 2.0 onward.** The author decided to rebuild the pack on Forge. The Java code was ported (about 25 files) with a rename script from Yarn to Mojang names plus manual fixes for the event
   systems; the data was carried over unchanged. JustQuests (Fabric only) was replaced by FTB Quests.

## Decisions

**Villagers as quest givers were dropped** (the author: "I don't think villagers are the best idea? Maybe questing mods?"). The first version had a villager per mod handing out "work orders"; a questing mod is the
natural place for such a list and gives a map, a book, rewards and progress for free. The contract texts still carry the old phrasing, which `quest_common.clean` rewrites.

**One screen for everything.** Questions, dialogs and the menu use the same `QuestionScreen` and the same packet pair. A dialog is a question without a right answer (`Net.dialog`).

**No chat UI.** The first versions showed clickable chat buttons everywhere ("5 Fragen", "Statistik"). They were removed because the mod should be fully playable in game; chat commands became operator tools
and the chat form of questions survived only as a fallback for clients without the mod.

**The stamp is vanilla paper with an NBT flag**, not a registered item. A registered item would make vanilla clients (and the vanilla-protocol test bots) unable to join.

**Hard questions by default.** The author found the multiple-choice questions too easy to guess from context. An audit of the 804 story-entry questions showed the right answer was the longest option 86 % of the time and also the
option sharing most words with the passage 87 % of the time. The fix has three parts: hide the passage before the question; replace short wrong options with answers of related questions (five options);
and ask typed answers sooner. It does not make the German harder, it removes guessing. Remaining weakness: borrowed options can still be off-topic enough to dismiss.

**Waystones: a right answer or no trip.** First version: right = free, almost = half XP, wrong = normal cost. The author asked for "no teleport until a correct question". The handler cancels the event and resumes it
after the answer because the question is asynchronous (the player answers on a screen).

**Tutoring monsters: no cap.** The cap (first two, then three) was removed on request. A wrong answer to any punishing question summons one. The earlier report "only the first spawns" could not be reproduced;
the changes were a wider spot search, a message instead of silence, and punishments for Waystones and haggling questions.

**Optional integrations are compile-only** and loaded behind `Platform.isModLoaded`, so the jar has no hard dependency on anything but Forge.

## Bugs worth remembering

* **Structure trigger fired far from the ruin.** `StructureManager.getStructureAt` tests the structure start's bounding box, which for jigsaw structures with terrain blending is padded (35 × 31 × 35 around an 11 × 7 × 11 ruin).
  Fix: test pieces with `getStructureWithPieceAt` plus a 4-block margin (`Lore.insideStructure`).
* **The built-in plugin did not load on Forge** (4,222 words instead of 4,224): Fabric entry points have no Forge equivalent. Fixed with `META-INF/services/dev.deutschquest.api.DeutschQuestPlugin`.
* **`Net.supportsScreen` crashed for connection-less players** (fake players): guarded against null connection and channel.
* **Quests for uninstalled mods showed up as "?" in the quest book** (missing icons) and could never be completed. Fixed by writing only the groups of installed mods and giving every quest an explicit icon.
* **Lore polling used `age % 40`**, which is unreliable; it uses the once-per-second ticker's flag instead.
* **Double interact packets** opened the trade window without the question: the handler returns FAIL while a question is pending.
* **A second server on the same world fails** with `session.lock`; the test notes say to kill the old process.
* **Structures felt stale after the first visit** (one fixed layout, one fixed story per kind): now several layouts per ruin and one unread story per *new* structure instance.
* **Tutoring monsters saved in a chunk survived restarts** (the in-memory tracking was gone, so they never expired): strays are removed when they join a level and at start-up. A spawn that fails now tries other candidates before falling back to the potion effect, and failures are logged.
* **The dev environment cannot run most Forge mods** (Mojang vs SRG names), hence the real-server test setup.

## Things deliberately not done

* **There are no AI features (removed in 7.3.0); earlier versions had an optional language-model gateway.** Written answers are judged by a keyword rubric; nothing is sent anywhere, nothing is recorded.
* **No level exams.** `DeutschQuestEvents.EXAM_PASSED` and the "exam" flag in `ANSWERED` are leftovers of an earlier design; nothing triggers an exam in this version.
* **No Fabric code in this repository.**
* **No Lootr support** (it would replace loot chests with its own block entities and bypass the chest hook).
* **JCRAFT** (a Fabric mod) crashed the integrated server in its own data loader when combined with the others and was excluded in the Fabric version.

## Ideas not yet built

* A native-speaker review of the German content, and a proper audit of every distractor.
* Level exams that unlock gates.
* Quests such as "find this structure and read its book".
* A graphical test of the client side, and a headless client smoke test in CI.
* Re-verifying the content mods' ids against their Forge builds.
