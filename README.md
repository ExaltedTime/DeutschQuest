# DeutschQuest

A Minecraft **Forge 1.20.1** mod: a small roguelite for a modpack. You live in a **camp** that grows with you, go on **expeditions** into the structures of the game, and bring home what you find. German is the language of the pack (menus and texts), and it never changes how hard anything is.

* **The camp** is a dimension of its own (daylight, no hostile mobs). It grows in five tiers: the wall, the buildings, the storage hall, the shop, the kennel with its wolves. You upgrade it at the campfire with what you bring home.
* **Expeditions** go into the 33 structures of vanilla Minecraft. Each one is generated in an arena dimension of its own (Overworld, Nether or End), with guards, a target (secure the loot, or hunt the marked creature) and an extraction stone. What you carry is lost if you die; what lies in the hall is never lost.
* **A campaign** of leads and dossiers decides which structures are on offer, and tiers 1–3 lead from a village to the Ender Dragon.
* **Enchantment research:** enchantments work from the start, but their names and descriptions are hidden until you research them: bring home a sample, spend experience levels and time, and for rare ones materials. A **catalogue** lists every enchantment of the installed mods.
* **A bestiary** (key **K**) fills as you see and defeat creatures of any mod, and a **journal** (key **J**) keeps the campaign: what you are doing, what the camp needs next, every expedition so far.
* **Your own pictures** for the loading, title and menu screens, from a folder, whatever the file names: the separate small mod Folder Images (`folderimages-1.0.0.jar`, optional; [docs/IMAGES.md](docs/IMAGES.md)).

The mod makes no network calls and has no AI or voice features. Players never need a command.

> Status: the loop is tested in a real client with a scripted self test (`docs/TESTING.md`). Nobody has played a long run yet, so the difficulty of the guards is a first guess.

## Requirements

| | |
|---|---|
| Minecraft | Java Edition 1.20.1 |
| Loader | Forge 47.4 or newer (`[47,)`) |
| Java | 17 (to run), 17 or newer (to build) |
| Optional | Adorabuild structures (the camp's houses), Tom's Storage and Sophisticated Storage (the hall), Waystones + Balm |

## Install

1. Install Forge 1.20.1 and put `deutschquest-<version>.jar` in `mods/`.
2. Start the game. On first start the mod writes `config/deutschquest/` (settings, the guards' table). A new player arrives in the camp with a starter kit.

## Documentation

| Document | What it covers |
|---|---|
| [docs/ROGUELITE.md](docs/ROGUELITE.md) | The camp, hall, shop, test mode, expeditions, research and what was verified |
| [docs/CAMPAIGN.md](docs/CAMPAIGN.md) | The lead system: families, flags, tiers 1–3 |
| [docs/ENCHANTMENTS.md](docs/ENCHANTMENTS.md) | The effects of the enchantments of the pack (reference catalogue) |
| [docs/BOOKS.md](docs/BOOKS.md) | Enchanted-book art |
| [docs/FEATURES.md](docs/FEATURES.md) | **Every feature and an ideal playthrough** (kept up to date with every release) |
| [docs/IMAGES.md](docs/IMAGES.md) | Your own pictures (the separate mod Folder Images) for the loading, title, menu and world-loading screens |
| [docs/CONFIGURATION.md](docs/CONFIGURATION.md) | `settings.toml`, key bindings, commands |
| [docs/INTEGRATIONS.md](docs/INTEGRATIONS.md) | Waystones, the structure guard, No Structure Overlap |
| [docs/PERFORMANCE.md](docs/PERFORMANCE.md) | What the "90% memory usage" message means and what to change |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Code tour |
| [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) | Building, running a test server, conventions |
| [docs/TESTING.md](docs/TESTING.md) | The tests and the self test |
| [docs/DESIGN_NOTES.md](docs/DESIGN_NOTES.md) | Decisions, dead ends, bugs found and fixed (older entries describe the German-learning mod) |
| [CHANGELOG.md](CHANGELOG.md) | Version history |

## Repository layout

```
src/main/java/dev/deutschquest/            mod code (see docs/ARCHITECTURE.md)
src/main/java/dev/deutschquest/rogue/      the camp, expeditions, research, shop, hall
src/main/java/dev/deutschquest/campaign/   the lead system (pure Java)
src/main/java/dev/deutschquest/client/     client-only code (screens, key, pictures)
src/main/java/dev/deutschquest/compat/     the Waystones integration
src/main/resources/data/deutschquest/      missions, the enchantment table, the bestiary, dimensions
tools/                                     two data scripts (tools/README.md)
docs/                                      documentation
```

## Build

```bash
./gradlew build
```

The jar is `build/libs/deutschquest-<version>.jar`. The first build downloads the compile-only jars of the optional integrations into `compile-libs/`; nothing from them is bundled. Details in [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).

## History

Until 7.4.0 this was a mod that taught advanced German (B2–C1) inside normal play. That layer was removed in 8.0.0; the last version that has it is the branch `archive/learning-layer-7.4.0`.

## Licence

Code: MIT (see [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md)).
