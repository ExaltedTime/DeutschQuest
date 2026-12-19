# Configuration

## settings.toml (edit in game with the Configured mod)

The settings are a normal Forge config file, `config/deutschquest/settings.toml`, grouped in sections (`[llm]`, `[questions]`, `[world]`, `[punish]`, `[structureGuard]`, `[diagnostics]`).
With the **Configured** mod installed (user-installed, optional) they can be changed in game: Mods > DeutschQuest > Config. Changes made to the file or in that screen apply at once; the language-model backend is rebuilt on the next use.
An old `settings.json` is imported once on the first start and renamed to `settings.json.imported`.
Section `[rogue]`: `cleanBreak` (back up and reset learning progress once, default on) and `retireQuestBook` (move the old FTB chapters aside once, default on). Also `classicFeatures` (the original DeutschQuest features, default off), `germanResearch` (the camp's research asks German questions again; default off, research then costs a sample, experience levels, time and materials), `enchantBrowserAll` (the research building's enchantment catalogue shows names and descriptions of all enchantments, not only researched ones; default off), `defaultGerman` (client: switch the game language to German once at the first start; default on), `customTitleScreen` (DeutschQuest's own main menu, default on), `testMode` (creative mode, free upgrades, nothing lost; default off) and `lockStorageRecipes` (take the crafting recipes of Tom's Storage crafting/wireless terminals and Sophisticated Storage tier/stack upgrades out of the game so the camp hands them out; default on, needs a restart or `/reload`).
The table below uses the old flat key names; in the file the key sits in its section (`llmEnabled` is now `[llm] backend`, `llmModel` is `[llm] model`, `punishLevel` is `[punish] level`, and so on, see the comments in the file).

`[llm] backend` chooses who judges free-text answers: `OFF` (rules only, default), `CLOUD` (Groq; the key is read from `GROQ_API_KEY` or `config/deutschquest/groq.key`, never from this file), `LOCAL` (an OpenAI-compatible server on this machine, `localUrl`, for example Ollama) or `TEST` (a built-in offline stand-in; it needs nothing and does not grade German, it only checks word overlap).

| Key | Default | Meaning |
|---|---|---|
| `minigameMinMinutes` / `minigameMaxMinutes` | `7` / `14` | The Satzbau minigame pops up after a random time in this range (Artikel-Tore and Wortjagd are played at the Torhalle and the Jagdhof). |
| `lootQuestionChance` | `0.25` | Chance that mining an ore, harvesting a crop or killing a mob asks a bonus question. |
| `lootQuestionCooldownSeconds` | `90` | Minimum time between two bonus questions. |
| `sleepChallenge` | `true` | A good-night riddle before you may sleep. |
| `chestQuestions` | `true` | Loot chests ask a question. |
| `tradeQuestions` | `true` | Villager and wandering-trader windows ask a question. |
| `fishingQuestions` | `true` | A biting fish asks a question. (Switched off automatically if the bite flag cannot be read; see ARCHITECTURE.) |
| `waystoneQuestions` | `true` | Waystones teleports need a right answer. |
| `emergencyCooldownSeconds` | `900` | Minimum time between two near-death emergency questions. |
| `llmEnabled` | `false` | Old name of `[llm] backend`: `true` meant `CLOUD`. |
| `llmModel` | `openai/gpt-oss-20b` | Model for feedback. |
| `llmHoursToExhaust` | `5.0` | The daily token allowance is spread over this many hours of active play. |
| `crossWorldProfile` | `true` | Keeps each player's cards, skill model and study preferences in `config/deutschquest/profile/` and merges them into every world on login, so a new world does not start from zero. See FEATURES.md. |
| `inhabitants` | `true` | People and pets live at the nine sites and offer scenarios, stories and questions. See INHABITANTS.md. |
| `voiceUpload` | `false` | Allows speech-to-text in the writing screen (also needs `llmEnabled`); each player must opt in too. See VOICE.md. |
| `llmDailyTokens` / `llmDailyRequests` | `160000` / `800` | Hard daily caps of the quota ledger. |
| `adaptiveSelection` | `true` | Choose the next question with the adaptive model (weakness, review urgency, transfer gap, novelty) instead of at random. |
| `structureBooks` | `true` | Vanilla structure chests may contain a Fundstück book. |
| `structureBookChance` | `0.35` | Chance per generated chest. |
| `bossHealth` | `100` | A hostile mob with at least this much max health counts as a boss (riddles at 2/3 and 1/3 health). |
| `punishLevel` | `2` | Default for new players: 0 off, 1 mild only, 2 up to medium, 3 up to strong. |
| `punishMaxHealth` | `40` | Mobs with more max health are never used as tutoring monsters. |
| `punishSeconds` | `90` | No longer used (since 3.10.5): a tutoring monster stays until it is killed. |
| `punishModMobs` | `true` | Use hostile mobs from other mods too. |
| `punishBlocklist` | vex, guardian, blaze, evoker | Mob ids never used (unless they are in `punishAllow`); `*` matches any text, so `somemod:*` leaves out a whole mod. A built-in list also leaves out helper variants of some mods and a few mobs of Alex's Caves, Terramity, Cult of Azazel and Piglet Structures that explode or have scripted encounters. Older settings files may still list silverfish and endermite; `punishAllow` wins. |
| `structureGuard` | `true` | The structure guard (see INTEGRATIONS.md): a new structure is cancelled when its pieces would touch another structure; the rarer kind wins. Switched off automatically while No Structure Overlap is installed. |
| `structureGuardMargin` | `1` | Blocks of clearance kept around the pieces. |
| `structureGuardProtect` | `5` | A kind of which fewer than this many have been kept in a dimension is never cancelled for touching a more common one. |
| `structureGuardReach` | `160` | A landmark that is due within this many blocks of a new structure is worked out ahead of time, so the new structure can give way. |
| `notebookButton` | `auto` | Where the notebook button goes on the inventory screen: `auto` puts it against the inventory panel, above, below or beside it, in the first place that does not touch another widget; `corner` is the old top-left place beside the FTB sidebar; `hidden` leaves it out (the K menu still has the notebook). |
| `optimizationCheck` | `true` | Write `config/deutschquest/optimization-report.txt` at start (conflicts between performance mods, memory-saving settings that are off); changes nothing. See PERFORMANCE.md. |
| `memoryWatch` | `true` | Take a memory census (what is in memory, by class and mod) into `logs/deutschquest-memory-*.txt` when memory stays high; one full garbage collection each time. |
| `memoryWatchPercent` | `80` | Percent of the memory limit still in use after the last garbage collection at which the census is taken (50 to 98). |
| `memoryWatchAfterLeaving` | `true` | Also take a census 25 seconds after leaving a world (client), to see whether the world was released. |
| `structureGuardLandmarkArea` | `900` | A kind with one placement point per this many chunks squared (spacing squared divided by frequency) or more is a landmark (900 = one per 30 x 30 chunks). |
| `structureGuardLandmarks` | villages, ancient city, mansion, monument, stronghold, outpost, fortress, bastion, end city, trail ruins, `deutschquest:*`, `cataclysm:*` | Kinds that always count as landmarks; `*` is a wildcard. |
| `structureGuardCommon` | empty | Kinds that always count as common. |
| `punishAllow` | slime, magma_cube, hoglin, wither_skeleton, giant, endermite, silverfish | Mob ids that are always used, even if the name filter, the blocklist, the class check or the strength limit would exclude them. Slimes and magma cubes are spawned at size 2; a mob needs enough free headroom for its height (a giant needs 12 blocks of air), otherwise another one is tried. |

## In-game menu

Press **K** (rebindable in Controls > DeutschQuest) or right-click the **Aufgabenstempel** (a paper item with the NBT flag `dq_stamp`, given once per player).
It does not need cheats.

| Entry | Effect |
|---|---|
| Fortschritt anzeigen | Today's goal, level progress bars, streak, deck size, wins |
| Fähigkeiten und Trends | Skills per category: recognition, production and transfer success, evidence, recent mistakes, level 1–5, trend (see LEARNING_ENGINE.md) |
| Einstellungen | Study range (B2–C1, B2, C1), tutoring-monster strength (aus / mild / normal / hart), question difficulty (normal / schwer) |

## Key bindings

| Key | Action |
|---|---|
| **K** | Open the DeutschQuest menu |
| **G** | Toggle the German label under the crosshair (default off when Jade is installed) |
| **H** | Toggle German item tooltips |
| **J** | FTB Quests' own key opens the quest book (not ours) |

## Operator commands

Every command except the chat fallbacks needs permission level 2. Players are never expected to use them.

| Command | Purpose |
|---|---|
| `/deutsch hilfe` | Command overview |
| `/deutsch quiz [kategorie]`, `/deutsch runde [kategorie\|grammatik\|thema]` | Ask one question / five in a row |
| `/deutsch minispiel [tor\|jagd\|satz]` | Start a minigame now |
| `/deutsch niveau [von] [bis]` | Study range (A1–C1) |
| `/deutsch strafe aus\|mild\|normal\|hart` | Tutoring-monster level for yourself |
| `/deutsch stats`, `/deutsch liste`, `/deutsch kategorien`, `/deutsch wort`, `/deutsch lernen`, `/deutsch buch` | Statistics, word lists, learning aids |
| `/deutsch auto`, `/deutsch ziel`, `/deutsch grammatikanteil` | Pop-up interval, daily goal, share of grammar |
| `/deutsch tore` | Show the progress gates |
| `/deutsch lehrer` | Spawn the teacher villager "Herr Müller" (a five-question round when right-clicked) |
| `/deutsch reset` | Clear your deck and streak |
| `/unscrew` (or `/deutsch unscrew`) | Emergency exit for every player: ends an open question, dialog or minigame that hangs |
| `/dq` | Alias for `/deutsch` |

Chat fallbacks usable by everyone (they only answer a question that is already open): `/deutsch wahl N`, `/deutsch pick N`, `/deutsch antwort <text>`,
`/deutsch hinweis`, `/deutsch satz N`.

Test-only commands (`/dqtestway`, `/dqbox`) exist only when the JVM property `-Ddq.test=true` is set. See [TESTING.md](TESTING.md).

## Per-player data

Saved in the world's `data/deutschquest.dat` (and, for the cards, skill model and preferences, also in `config/deutschquest/profile/<uuid>.json`, see `crossWorldProfile`) (one `PlayerData` per UUID): deck cards (box, due time, right/wrong), streaks, daily counters, study range,
punishment level, `hardQuestions`, found story entries, wins, `stampGiven`. Nothing is stored outside the world and the config folder.

## Your own content folder

`config/deutschquest/` also contains `vocab/`, `grammar/` and `gates/` folders and a README written on first start. Files you put there are read at startup;
the formats are in [CONTENT.md](CONTENT.md).

## JVM properties (development)

| Property | Effect |
|---|---|
| `-Ddq.test=true` | Registers the test commands and runs the quest id check at server start |
| `-Ddeutschquest.selftest=true` | Spawns every tutoring-monster candidate once at start and logs how many worked |
