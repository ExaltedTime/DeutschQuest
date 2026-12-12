# DeutschQuest

A Minecraft **Forge 1.20.1** mod that teaches advanced German (B2 to C1) *inside* normal play. There is no study mode to open: questions come out of
the things you already do (opening a dungeon chest, haggling with a villager, fishing, fighting a boss, travelling by waystone, walking into a
village or a stronghold), and being wrong has in-world consequences (a tutoring monster appears, a chest gives half its loot, a waystone refuses the trip).

* Questions **pause the game** in single-player (a client screen, like the Esc menu) and are graded on the server.
* **~4,450 words, ~660 grammar and practice items, ~930 story entries ("Fundstücke")**, real-life texts, and the wording of real German law (BGB, Grundgesetz).
* **About 1,600 quests in 45 chapters** for FTB Quests: 124 vanilla quests in nine chapters (every quest has its own icon, every chapter a pixel-art backdrop; the last chapter *Die neun Orte* walks you through the nine sites, their focus and their scenario), plus **a chapter of its own for every supported mod** (or a shared chapter for small ones) with work orders, the mod's advancements, every structure and every biome; they appear automatically for every mod you install, sorted into eight sidebar groups ([docs/QUESTBOOK.md](docs/QUESTBOOK.md)).
* **Long C1 tasks (scenarios):** read or listen, decide, write; a council session, a storage report built from a real chest, a radio message, a weather report, a harvest plan, an expedition, a market dispute, a missing caravan, a building application. Named people live in the Akademie ruins and offer them ([docs/INHABITANTS.md](docs/INHABITANTS.md)). Written answers are judged by an optional LLM (Groq) and always have an offline fallback. See [docs/SCENARIOS.md](docs/SCENARIOS.md).
* **Progress follows you from world to world** (same game folder): cards and the skill model are kept in the config folder and merged into each new world.
* **Adaptive learning:** a skill model with spaced review chooses what you practise next; the K menu shows skills and trends.
* **Speaking and listening (optional):** push-to-talk transcription and local text-to-speech, off by default. See [docs/VOICE.md](docs/VOICE.md).
* **Resource use** (3.7.0): a start-up report of conflicts between performance mods and memory-saving settings that are off, and a memory census that says what is in memory when it runs high ([docs/PERFORMANCE.md](docs/PERFORMANCE.md)).
* **A calm start, and structures that do not grow into each other** (3.6.0): nothing is asked for the first minutes in a new world, and a built-in guard cancels a structure only when its pieces would really touch another's, keeping every kind and never the rare ones ([docs/INTEGRATIONS.md](docs/INTEGRATIONS.md)).
* **Every ruin is different:** the three Akademie ruins come in several layouts with different books, and each new structure of a kind tells a story you have not read yet.
* **Nine sites, nine grammar focuses:** each ruin teaches one focus (Konnektoren, Nominalstil, Konjunktiv I and II, Zeitformen, Vermutungen, Präpositionen, Passiv, Relativsätze) and offers one scenario through the person who lives there; the lectern only explains the focus.
* Questions are **hard by default** (passages vanish before the question, five options with matched look-alike distractors, typed answers sooner).

> Status: playable and tested on a real Forge 1.20.1 (47.4.29) dedicated server with a scripted client. The client side (pausing screen, key, Jade
> tooltip) has not been exercised in a graphical client yet. See [docs/TESTING.md](docs/TESTING.md) for exactly what was and was not verified.

## Requirements

| | |
|---|---|
| Minecraft | Java Edition 1.20.1 |
| Loader | Forge 47.4 or newer (`[47,)`) |
| Java | 17 (to run), 17 or newer (to build) |
| Optional | FTB Quests + FTB Library + FTB Teams + Architectury (quest book), Waystones + Balm, Jade |

The mod is **server side** except for the pausing question screen, the K key and the optional German labels. Without it on the client, questions and the
menu fall back to chat with numbered buttons, so it also works on a server whose players have no client mod.

## Install

1. Install Forge 1.20.1 and put `deutschquest-<version>.jar` in `mods/`.
2. Optional: add FTB Quests (with FTB Library, FTB Teams, Architectury API) for the quest book; Waystones and Jade for their integrations.
3. Start the game. On first start the mod writes `config/deutschquest/` (settings, a README for your own content) and, if FTB Quests is present,
   the quest chapters into `config/ftbquests/quests/`.
4. In game: you receive a paper item, the **Aufgabenstempel**. Right-click it, or press **K**, for the menu (tasks, focus timer, progress, settings).

The mod also needs a free Groq API key only if you switch the AI features on (`llmEnabled`); without it everything works offline.

Players never need a command. The chat commands that exist (`/deutsch …`) are operator tools.

## Documentation

| Document | What it covers |
|---|---|
| [docs/FEATURES.md](docs/FEATURES.md) | Every gameplay feature: what triggers a question, what a right/wrong answer does, the learning system |
| [docs/ROGUELITE.md](docs/ROGUELITE.md) | the camp, storage hall, shop, test mode, expeditions, research and what was verified |
| [docs/CONFIGURATION.md](docs/CONFIGURATION.md) | `settings.toml` (editable in game with Configured), the in-game menu, key bindings, operator commands, per-player options |
| [docs/CONTENT.md](docs/CONTENT.md) | Data formats (vocabulary, grammar, practice, story entries, quests, gates, structures) and how to add your own content |
| [docs/INTEGRATIONS.md](docs/INTEGRATIONS.md) | FTB Quests, Waystones, Jade, loot modifier, Corail Tombstone and the mods that were checked but not integrated |
| [docs/PERFORMANCE.md](docs/PERFORMANCE.md) | What the "90% memory usage" message means, measured memory of the pack and what to change to lower it |
| [docs/QUESTBOOK.md](docs/QUESTBOOK.md) | The quest book: chapters per mod, groups, layout, backdrops, regeneration |
| [docs/MODLIST.md](docs/MODLIST.md) | The reference modpack: every mod, its version and how DeutschQuest treats it |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Code tour: every class, the question lifecycle, networking, persistence, startup order |
| [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) | Building, the ForgeGradle 7 notes, running a real test server, regenerating data, adding an integration |
| [docs/TESTING.md](docs/TESTING.md) | The test setup, the test hooks, what was verified, known gaps |
| [docs/DESIGN_NOTES.md](docs/DESIGN_NOTES.md) | Why things are the way they are: decisions, dead ends, bugs found and fixed |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Milestones M0–M6 from the development plan: status, decisions, open questions |
| [docs/LLM_GATEWAY.md](docs/LLM_GATEWAY.md) | The Groq gateway (scenario feedback, transcription): design, pacing to about five hours of play, security, measurements |
| [docs/LEARNING_ENGINE.md](docs/LEARNING_ENGINE.md) | The adaptive skill model: mastery, scheduling, selection, dashboard, migration |
| [docs/INHABITANTS.md](docs/INHABITANTS.md) | The people of the ruins: roles, what they offer, how the ruins come alive, settings, test aid |
| [docs/SCENARIOS.md](docs/SCENARIOS.md) | All scenarios, stages, judging, rewards, writing your own (data packs), live-test findings |
| [docs/VOICE.md](docs/VOICE.md) | Listening exercise, push-to-talk, text-to-speech, privacy, what is not yet verified |
| [docs/LANGUAGE_CHECKS.md](docs/LANGUAGE_CHECKS.md) | How the German is checked without a native speaker (LanguageTool, model review), results and limits |
| [CHANGELOG.md](CHANGELOG.md) | Version history |

## Repository layout

```
src/main/java/dev/deutschquest/        mod code (see docs/ARCHITECTURE.md)
src/main/java/dev/deutschquest/client/ client-only code (question screen, key, labels)
src/main/java/dev/deutschquest/compat/ optional integrations (Waystones, Jade)
src/main/resources/data/deutschquest/  all content: vocabulary, grammar, story entries, quest source data, structures, worldgen, loot tables
src/main/resources/ftbquests/          generated quest parts, installed into FTB Quests at startup
tools/                                 generators for quests, structures and the test scripts (see tools/README.md)
docs/                                  documentation
```

## Build

```bash
./gradlew build
```

The jar is `build/libs/deutschquest-<version>.jar`. The first build downloads the compile-only jars of the optional integrations (Waystones, Balm, Jade) into
`compile-libs/` and verifies their SHA-512 hashes; nothing from them is bundled. Details in [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).

## Credits and licenses

Code: MIT (see [LICENSE](LICENSE)). The bundled **data keeps the licenses of its sources** (Ding dictionary GPL-2.0-or-later, Wiktionary data CC BY-SA,
Tatoeba CC BY 2.0 FR, German laws public domain); see [NOTICE.md](NOTICE.md). If you redistribute the jar, keep those notices.
