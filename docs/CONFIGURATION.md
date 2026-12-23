# Configuration

## settings.toml (edit in game with the Configured mod)

The settings are a normal Forge config file, `config/deutschquest/settings.toml`, grouped in sections (`[rogue]`, `[bestiary]`, `[compat]`, `[structureGuard]`, `[diagnostics]`). With the **Configured** mod installed (user-installed, optional) they can be changed in game: Mods > DeutschQuest > Config. Changes made to the file or in that screen apply at once. Keys that an older version wrote and this one no longer knows (the learning layer's) are ignored.

| Key | Default | Meaning |
|---|---|---|
| `[rogue] retireQuestBook` | `true` | Move the old FTB quest chapters of the learning layer to `config/deutschquest/backup_pre_roguelite/` once. |
| `[rogue] enchantBrowserAll` | `false` | The enchantment catalogue shows every enchantment with its name and description from the start (off: only researched ones are readable). |
| `[rogue] defaultGerman` | `true` | Client: the first start switches the game language to German, once. |
| `[rogue] customTitleScreen` | `true` | Client: DeutschQuest's own main menu instead of the vanilla one. |
| `[rogue] titleStyle` | `dusk` | Client: look of that menu: `dusk` (camp under the stars), `grimoire` (an open book) or `classic` (the earlier design with the picture folder behind it). |
| `[rogue] bookGlint` | `55` | Client: strength of the tinted glint on enchanted books, in percent of the full glint (5 to 150). |
| `[rogue] customLoading` | `true` | Client: draw the game's own loading screens (start-up with its bar, world, terrain, dimension change) in DeutschQuest's look; `false` keeps the vanilla ones. |
| `[rogue] skipExperimentalWarning` | `true` | Client: the game's "Experimental settings" question when a world is created or opened is answered with yes and not shown. |
| `[rogue] compactCreativeTabs` | `true` | Client: a mod with several creative tabs gets one tab; its other tabs are subtabs in a strip at the left of the creative screen, with an "Alle" subtab. |
| `[rogue] lockStorageRecipes` | `true` | Remove the crafting recipes of the storage mods' key items (Tom's Storage terminals, Sophisticated Storage upgrades); the camp hands them out as it grows. |
| `[bestiary] notebookButton` | `auto` | Where the bestiary button goes on the inventory screen: `auto` (against the inventory panel, clear of other widgets), `corner` or `hidden`. The K key always opens the bestiary. |
| `[compat] mowzieGauntletFix` | `true` | Mowzie's Mobs: a boulder thrown with the Earthrend Gauntlet keeps flying until it hits something instead of exploding after three seconds in the air. Does nothing without Mowzie's Mobs. |
| `[structureGuard] enabled` | `true` | A new structure is cancelled when its pieces would touch another structure; the rarer kind wins. Off automatically while No Structure Overlap is installed (see [INTEGRATIONS.md](INTEGRATIONS.md)). |
| `[structureGuard] margin` / `protect` / `reach` / `landmarkArea` | `1` / `5` / `160` / `900` | Clearance in blocks; kinds with fewer than this many kept are never cancelled; look-ahead distance; chunk area per placement point from which a kind counts as a landmark. |
| `[structureGuard] landmarks` / `common` | villages, ancient city, mansion, monument, stronghold, outpost, fortress, bastion, end city, trail ruins, `cataclysm:*` / empty | Kinds that always count as landmarks or as common (`*` is a wildcard). |
| `[diagnostics] optimizationCheck` | `true` | Write `config/deutschquest/optimization-report.txt` at start (conflicts between performance mods, memory-saving settings that are off); changes nothing. See [PERFORMANCE.md](PERFORMANCE.md). |
| `[diagnostics] memoryWatch` / `memoryWatchPercent` / `memoryWatchAfterLeaving` | `true` / `80` / `true` | Memory census into `logs/deutschquest-memory-*.txt` when memory stays high, and after leaving a world. |

Other files in `config/deutschquest/`: `arena-biomes.json` (narrows the biomes an expedition's structure may be set down in: `{"rules": {"minecraft:village_plains": {"allow": [...], "deny": ["#minecraft:is_forest"]}, "minecraft:*": {...}}}`; biome ids or `#tags`; read again on change; if the rules leave no biome they are ignored for that expedition), `threats.json` (the guards' table, written from the defaults on first start and editable), `enchant-dump.tsv` (written by `/deutsch rogue enchantdump`), `optimization-report.txt`.

## Loot nerf

The loot of chosen vanilla or modded loot tables can be lowered by data (`data/<namespace>/loot_nerf/*.json`, in a data pack or in the mod): see [LOOT.md](LOOT.md). The mod ships a placeholder rule set for the desert pyramid and ruined portal chests.

## Game rule

`deutschquestEnabled` (default `true`; set on the create-world screen with the checkbox, or with `/gamerule`). Off: no camp, expeditions or loadout in that world; the catalogue, bestiary, book art and Jade articles still work.

## Key bindings

| Key | Action |
|---|---|
| **K** | Open the bestiary (rebindable in Controls > DeutschQuest) |
| **J** | Open the journal, in the camp and on an expedition (rebindable) |
| **O** | Show or hide the objectives overlay on an expedition (rebindable) |

## Commands

There are no player commands. Operator tools (permission level 2) are listed in [ROGUELITE.md](ROGUELITE.md) ("Settings and commands"); `/deutsch hilfe` lists the main ones. Everyone can use `/unscrew` (or `/deutsch unscrew`), the emergency exit that closes a menu that hangs, and `/deutsch wahl N`, which picks an option of a menu on a client without the mod. `/dq` is an alias for `/deutsch`.

## Per-player data

The bestiary (creatures seen, defeated, loot seen) is saved in the world's `data/deutschquest.dat`; the camp, the campaign and the research are saved in the camp's own data (`RogueData`). Nothing is stored outside the world and the config folder.

## JVM properties (development)

| Property | Effect |
|---|---|
| `-Ddq.test=true` | Enables the self test and lab commands (`/deutsch rogue selftest`, `lab`, `trial`, `wall`) |

The mod makes no network calls and has no AI or voice features.

The picture folder is not set here any more: the separate mod Folder Images has its own client file `config/folderimages-client.toml` (`imageFolder`, `imageFit`; see [IMAGES.md](IMAGES.md)).
