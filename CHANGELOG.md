# Changelog

## 3.9.1
A content release. Everything below was added as data; no game logic changed except that the bestiary no longer lists projectiles and helper entities.
* **About 360 new exercises:** `focus_extra5.tsv` (175 typed gap-fills over all 30 topics: Perfekt, Präteritum, Plusquamperfekt, Modalverben, Präpositionen, Plural, Artikel, Kasus, Pronomen, Adjektivendungen, Steigerung, Reflexive, trennbare Verben, Futur, Imperativ, Negation, Konnektoren, Nebensätze, Relativsätze, Passiv, Konjunktiv I/II, Partizipien, Funktionsverben, Verben/Nomen mit Präposition, Wortstellung, Wortbildung), `focus_extra6.tsv` (50 for the focus sites: Vermutung, Konnektoren, Konjunktiv, Passiv, Nominalstil), `practice_more.tsv` (131: twelve reading passages with three questions each, 40 rewrite exercises, 27 error-correction and 30 synonym items). The game now loads 1,996 exercises (3.9.0: 1,604).
* **117 new words** (`vocab/c2_neu.tsv`) and 23 from 3.9.0: feelings, nature and landscape, society and trade, fantasy and adventure (the vocabulary is now 5,676 words). Only words that were not already in the vocabulary were kept; roughly half of the candidates were duplicates.
* **96 more hand-written bestiary texts** (149 in total: the rest of the vanilla mobs plus Mowzie's Mobs, Alex's Caves, Cataclysm, Iron's Spells, Born in Chaos, Terramity, Call of Yucatán, Legendary Creatures and Opposing Force). The bestiary (404 creatures on the reference pack, 146 of them with a written text) now leaves out projectiles, rings, beams and other helper entities (a name filter), and entities of category *misc* with fewer than 100 health.
* **34 new story entries** triggered by defeating a creature (Alex's Caves 8, Cataclysm 6, Minecraft 6, Mowzie's Mobs 5, Iron's Spells 4, Born in Chaos 4, Terramity 3, Call of Yucatán 2).
* Not checked with LanguageTool, not reviewed by a native speaker, and the creature texts for modded mobs are written from general knowledge of the mods (kept deliberately vague), not from their wikis.

## 3.9.0
* **Bestiarium in the notebook.** A new chapter on the notebook's cover lists every living creature of every installed mod (484 creatures from 16 mods on the reference pack, read from the registries, no list to maintain). Creatures you have not seen are `???`; seen ones show name, kind and mod and, for 53 vanilla mobs, a hand-written German description, habitat and tip; defeated ones add health, damage, armour, speed, size, the number of kills and the **loot actually seen dropping**. A word list ends every entry. Nothing interrupts you: a new entry is one action-bar line. See `docs/FEATURES.md`. Not seen in a real client (no graphical client in this session): the server data was checked, the screen was only compiled.
* **Satzbau is a centred, frozen screen.** The sentence puzzle now uses the same centred screen as the questions, pauses the game and has no time limit (in the chat fallback it keeps 75 seconds). It was the only minigame that still popped up by itself.
* **Artikel-Tore and Wortjagd moved to places.** They no longer pop up while you are doing something else. The new structures **Torhalle** (walled courtyard with three arches, 6 variants) and **Jagdhof** (fenced pen with a barn, 6 variants) generate in the world (7 and 3 within a radius of 1000 blocks of a test world, without No Structure Overlap); the Torwärter and the Hühnerhirtin stand in the middle and offer the game in their menu. Operators can still start any game with `/deutsch minispiel`. Inhabitant roles got `games` and `centre`.
* **More content:** about 85 new exercises (`focus_extra4.tsv`), 16 story entries for Legendary Creatures, Opposing Force and Flying Unicorns, 8 for the new structures, 23 new C1 words, 2 quests (1,629 in total).
* Fixed in the new inhabitant placement: the middle of the start's box is padded by terrain adaptation, so the centre is taken from the first piece and the nearest free cell.

## 3.8.0
* **Fixed: half of the quest ids were not valid for FTB Quests, so half of the quest tree was cut loose.** FTB Quests reads ids as signed 64-bit hex; any id starting with 8 to F fails to parse and FTB silently gives the quest (and its tasks, rewards and chapter group) a random id instead. Every dependency that pointed at such a quest was dropped (on the reference server only 381 of 930 dependencies survived, and 12 of 24 chapters lost their group), so quests unlocked far too early, and progress on those quests was lost every time the installer rewrote the files. The installer now writes all ids with the top bit cleared (`QuestInstaller.safeIds`; ids that already began with 0 to 7 are unchanged). Checked against a real FTB Quests 2001.4.22 load: all 844 installed quests keep their ids and all 381 dependencies are kept. `QuestIdsTest` checks that every id of the book parses, is unique, and that every dependency exists. **Progress made on quests with the old random ids is not carried over once** (book version 14).
* **Quest book icons stand out.** Every quest now sits on a pixel-art plate whose colour and button shape follow the kind of task (structure: bronze octagon, biome: green circle, dimension: violet diamond, kill: red pentagon, advancement: blue rounded square, item: gold square, checkmark: teal heart); the first quest of a chain is a bigger hexagon on a pale-gold plate, the last quest of a long chain and every boss or dimension goal a large golden gear. Done when the book is written (`QuestStyle`, book version 13, so existing worlds are rewritten once); the plates are `assets/deutschquest/textures/quests/icons/plate_*.png` (made by `tools/quests/genplates.py`). Not seen in a running client: this session had no graphical client, only a preview that imitates FTB Quests' button.
* **Reading questions can no longer be solved by the shape of the options** (`Options.balance`). Before, in normal mode the right option was the only longest one in 89 % of the story and text questions (hard mode: 8 %, because it replaced the short wrong options with answers of unrelated entries). Now both modes build the wrong options from answers of other entries of the same theme (mod) that start the same way, have a similar length and echo words of the passage; the right option is never the only longest or shortest (now 22 %, chance is about 20 %). Hard mode has five options, normal four. Questions about the *meaning* of a text, with a quotation, or about grammar keep the author's own options.
* **Fixed: hard mode could show two right answers.** The old padding also added other items' right answers to "Welcher Satz ist korrekt?" and similar questions (topics `fehler`, `passiv`, `nebensatz`, ...), where another item's right answer is a second right sentence. Padding is now limited to content questions about a text; a test checks that all other topics keep exactly their own options.
* **Vocabulary choices in hard mode** now prefer wrong options that look like the right word (same start or ending, same number of words) over words that merely share the class; the choices are still all of the same word class and article.

## 3.7.1
* **The notebook button no longer sits on other mods' widgets.** It was fixed at the top left corner of the inventory screen, where the sidebars of FTB Library / FTB Quests and the bookmark list of JEI start. It is now placed against the inventory panel (above it, then below, then beside, then inside its corner) in the first place that is on the screen and touches no other widget of the screen. New setting `notebookButton`: `auto` (default), `corner` (the old place) or `hidden` (the K menu still has the notebook).

## 3.7.0
* **Optimization check** (`perf/OptimizationCheck`, `perf/MixinOverlap`): at start, on a background thread, DeutschQuest reads the installed performance mods and writes `config/deutschquest/optimization-report.txt`: which known performance mods are installed, two mods doing the same exclusive job, **places where two mods change the same method in ways that cannot both apply** (found from the jars' mixin configs, classes and refmaps, then filtered by asking each mod's own mixin plug-in whether the change is really applied, as the game does), the collisions the Mixin library itself logged in this run (read from `latest.log`, second pass after three minutes), and the memory-saving settings of ModernFix and FerriteCore that are off, with what each costs. Nothing is changed. On the reference pack with the real jars of 13 performance mods it names exactly the two collisions Mixin logs (ModernFix against Radium on a biome method and on `SortedArraySet.removeIf`; both harmless, the first change is kept), with no false positives.
* **Memory census** (`perf/MemoryWatch`): when the memory still in use after the last collection stays at 80% of the limit, and 25 seconds after leaving a world, the game's own class histogram is written to `logs/deutschquest-memory-*.txt` (biggest classes and modules, counts of worlds and players). A `ClientLevel` or `ServerLevel` that is still counted after leaving a world is logged as a warning: that is a mod keeping a finished world alive. It costs one full collection, a pause of a second or two, at most three times per run and once per ten minutes after leaving a world.
* New settings `optimizationCheck`, `memoryWatch`, `memoryWatchPercent`, `memoryWatchAfterLeaving`; `/deutsch speicher` (operators) prints the summaries.
* `docs/PERFORMANCE.md` corrected: the 1,107 chunks of the screenshot are explained by the 529 spawn chunks (counted on a server with nobody online) plus the view of the player, not a leak; ModernFix's own switches (`remove_spawn_chunks`, `dynamic_resources`, ...) are the first things to change.

## 3.6.1
* **`docs/PERFORMANCE.md`**: what the AllTheLeaks "90% memory usage" message means (a memory warning with chunk counts, not a DeutschQuest leak), measured heap of the pack on a server (DeutschQuest about 13 MB of 867 MB; loaded structure templates about 110 MB), the heaviest mods by model, texture and template data, and ranked changes (render and simulation distance, ModernFix dynamic resources, memory limit and flags, video settings). Not measured: the client.
* The structure guard no longer holds the world it is generating for in a thread-local, and the respawn bookkeeping holds the old player weakly, so neither can keep a world in memory after it is left.
* The cache of predicted landmarks in the structure guard is capped at 4,096 entries.

## 3.6.0
* **Structure guard** (replaces what No Structure Overlap was meant to do, without removing structures). A small mixin into `ChunkGenerator` looks at every structure the game has just made and cancels it only when its real pieces would touch the pieces of one that is already there in the same dimension (all three axes, one block of clearance). Which one stays is decided by rarity: landmarks (one placement point per 30 x 30 chunks or more, villages, ancient cities, mansions, strongholds, Cataclysm, DeutschQuest's sites) are never cancelled; a kind of which fewer than five exist in the dimension so far is never cancelled for touching a more common one; otherwise the first stays. Because "first" depends on the order in which chunks are generated, a landmark that is due near a new structure is worked out ahead of time with the structure's own generator (the same result the game will get later) and the new structure gives way if it would touch it. The kept structures are remembered in `data/deutschquest_structures.dat` of each dimension, so closing and opening the world does not forget them. Switched off automatically while No Structure Overlap is installed. Settings `structureGuard*` (see `docs/CONFIGURATION.md`). Measurements in `docs/INTEGRATIONS.md`.
* **A calm start.** Joining a world no longer throws questions at you. For the first 20 seconds, whatever is already true on arrival (advancements a mod grants at once, the biome and dimension you stand in, the starting kit) is noted and never becomes a story entry in that session. Nobody-asked-for-it questions (story entries, "new find" questions, the periodic word) wait five minutes in a brand new character and 90 seconds when you come back, then come at most once every 90 seconds, with at most three waiting. Questions you start yourself (teacher, lectern, chests, scenarios, mining, fishing) and safety moments (near death, bosses) are not delayed.
* **Five quests no longer complete themselves.** Under the Moon, Mowzie's Mobs, Cataclysm, Terramity and Fangs 'n Claws each had a quest for the root advancement of the mod, which every player has on the first tick; each completed on arrival and unlocked everything below it. They are gone and the quests below them start open (`tools/quests/autogrant.py` finds such advancements in the jars). 1,627 quests. Installer version 12.
* Tests: `CalmTest`, `LedgerTest`.

## 3.5.3
* **Bloxy's Structures** (Forge 1.20.1, version 1.18): a chapter of its own in the group *Bauwerke und Strukturen* with seven work orders (portal igniter, the Adventure Realm dimension, Cowlin, golem, Mushroom King and three boss items), a quest for each of its nine structures and its biome, German names for its mobs and items (29), and story entries for its structures. Its mobs are excluded from punishments (several are scripted bosses). Quest installer version 11.
* Checked with the jar on a test server (see `docs/QUESTBOOK.md`). The mod also adds structures to the vanilla village tag, so with No Structure Overlap installed it suffers like the others.

## 3.5.2
* **Warning for No Structure Overlap.** A measurement showed that the mod removes most structures (see `docs/INTEGRATIONS.md`, "No Structure Overlap"). DeutschQuest now logs a warning at start-up when it is installed. The recommendation is to remove it from the modpack.

## 3.5.1
* **Chapters follow the current mod list.** Mods that are no longer in the list lost their chapters (Farmer's Delight, Let's Do mods, Biomes O' Plenty, Naturalist, Tide, Spectrum, Modern Industrialization, Ad Astra, Mythic Metals, Immersive Aircraft, Mine Cells, Aquamirae, Illager Invasion, Friends & Foes, MR Dungeons, Aether, Deeper and Darker, Galosphere, Better End, Enderman Overhaul, Stellarity, Ecologics, AdventureZ and the group chapters built around them). Their names, story entries and old work orders stay in the jar and load only when the mod is installed. Backdrops of removed chapters were deleted (the jar is about 0.6 MB smaller).
* **New chapters:** Scorched Guns (115 advancement quests in German, 6 structures), Archie's Dinosaurs (35), Fangs 'n Claws (38 advancements, German texts written for it), a group chapter for Saloon and Majrusz's Enchantments, and Eldritch End as its own chapter. Work orders for Malum, Forbidden & Arcanus and Cyberspace (they had almost nothing), and German names for the structures of Archie's Dinosaurs, Scorched Guns and Saloon with story entries for them.
* The quest book now has **45 chapters and about 1,600 quests**. Installer version 10 rewrites the quest files once.
* Checked on a server with the mods added to the test pack (Archie's Dinosaurs, Fangs 'n Claws, Majrusz's Enchantments, Saloon, Eldritch End, Malum, Forbidden & Arcanus, Cyberspace, Industrial Foregoing): FTB Quests loaded 6 groups / 22 chapters, `questcheck` 1,031 ids, 0 unknown. Two Industrial Foregoing items in the 3.5.0 work orders did not exist and were replaced.
* **Not checked:** Scorched Guns on a server (its dependency Framework is CurseForge-only), and no jar could be found for Curse Spells, Cosmic Entropy, Frozen Dominion, God Wand, Masik's Puzzle Dungeon, Oceanic Realms, Summonity, Celestial Core / Enchantments and Wrath of Paimon, so they have nothing yet. Opposing Force's three advancements do not load in the game and have no quests.

## 3.5.0
* **A chapter for every mod.** The quest book now has 60 chapters (about 1,640 quests with the whole pack): the nine own chapters stay, and each supported mod gets its own chapter, or a shared one when it adds only one or two biomes (Windswept, Autumnity and Ecologics; the Genuss mods; and so on). They are sorted into eight sidebar groups. Each mod chapter holds the hand-written work orders, a quest tree for the mod's advancements, a grid of its structures and a grid of its biomes. See `docs/QUESTBOOK.md`.
* **German texts for the quests**: hand-written titles and descriptions for about 260 advancements of Botania, Hex Casting, Celestisynth, Species, Regions Unexplored, Environmental, Biomancy, Iron's Spells, Cataclysm, Terramity, Call of Yucatan and Otherverse; the mods that ship German use their own. German names for about 480 structures and 190 biomes (`tools/content/names_de.py`).
* **New quest layout**: sections stacked in one chapter (trees for work orders and advancements, grids for structures and biomes), one themed backdrop per chapter (40 themes), distinct icons per chapter. Installer version 9 rewrites the quest files once.
* **Story entries for 314 modded structures** (End, Nether, sky and land templates, B2/C1, one question each), and **compat names** for 13 more mods (Hex Casting, Environmental, Industrial Foregoing, Under The Moon, Autumnity, Species, Celestisynth, Biomancy, Malum, Forbidden & Arcanus, Regions Unexplored, Windswept, Cyberspace).
* **Content:** 236 new words (`welten_neu.tsv`), about 110 new exercises (`focus_extra3.tsv`), eight Industrial Foregoing work orders.
* **Docs:** new `QUESTBOOK.md`; MODLIST, INTEGRATIONS, FEATURES, CONTENT, TESTING and README updated.
* Checked with the test pack: boots, FTB Quests loads 5 groups / 18 chapters / 555 quests, `questcheck` 0 unknown. **Not checked:** the other chapters on a server, anything in a graphical client, ATi Structures 1.20.1, Eldritch End (Fabric jar). German texts are machine-assisted and should be reviewed by a native speaker. Structure books for modded chests were not added.


## 3.4.0
* **Sneaking is no longer a way round a question.** Opening a loot chest or trading while sneaking used to skip the question. Now only sneaking *with something in hand* (placing a block against the chest, which vanilla also does instead of opening it) skips it; an empty-handed sneak opens the chest and asks, and trading asks whether you sneak or not.
* **55 new words** (`vocab/forschung.tsv`): caves and geology, magnetism, radiation and protection, deep sea, dinosaurs, sweets, magic and cults, expeditions and safety. Words already in the dictionary were left out. 5,270 words with the full pack (4,451 without mod names).
* **25 new focus exercises** (`focus_extra2.tsv`): Konjunktiv I, Vermutung, Passiv and Passiversatz, Funktionsverbgefüge, Wortstellung. 1,121 exercises with the full pack.
* Docs: content counts, `MODLIST.md`, FEATURES (sneaking) and CONTENT brought up to date; a dead link in the FEATURES contents list (the removed death-lock section) removed.

## 3.3.1
* Cult of Azazel: 4 work orders and 3 story entries (house, maze, tamed ghast, the lord of the house; chapter *Abenteuer und Gefahr*). Quest book installer version 8.
* Checked against a server with the whole pack: every quest id exists (381 checked, 0 unknown). This caught advancement ids of Alex's Caves that need the `alexscaves/` path, and four Terramity advancements that do not load in the mod itself (their quests were dropped).

## 3.3.0
* **Reference modpack.** New `docs/MODLIST.md` lists the full modpack the mod is developed against, with versions and what DeutschQuest does for each mod.
* **New German names (label only)** for Alex's Caves (405), Cult of Azazel (106), Sophisticated Backpacks (52) and Storage (59), Waystones (29), Terramity, Legendary Creatures, Opposing Force, Piglet Structures, ISS: Magic From The East, Scorched Guns, Flying Unicorns, Corail Tombstone and Relics (items). Names whose gender was not certain have no article and are shown as labels only (the test now allows this). Hand-made translations and generated ones should be reviewed by a native speaker.
* **New quests and story entries** for Alex's Caves (19 work orders, 8 entries; chapter *Tiefe und Geheimnis*) and Terramity (6 work orders, 3 entries; chapter *Abenteuer und Gefahr*). Quest book installer version 7 rewrites the chapters once.
* **Punishment mobs:** Alex's Caves bombers and machines (nucleeper, gumbeeper, boundroid winch, mine guardian, radgill), Terramity decoys, all Cult of Azazel and Piglet Structures mobs and all Summoners mobs are excluded.
* Not tested: Scorched Guns, the CurseForge-only mods and Piglet Structures 2.954 (needed jars could not be downloaded); nothing was seen in a graphical client.

## 3.2.0
* **Your progress follows you into new worlds.** Until now everything you had learned was saved with the world, so a new world started from nothing. The mod now keeps a copy per player in `config/deutschquest/profile/<uuid>.json` (written on logout, every five minutes and merged with what is already in the file) and merges it back in when you join any world that uses the same game folder.
  * Carried: the vocabulary and exercise cards (box, due time, right and wrong), the adaptive skill model, the modded names already asked about, total answers and best streak, and the study preferences (range, grammar share, hard questions, punishment level, pop-up interval, daily goal) into a world where you have not answered anything yet.
  * Not carried: scenarios done, stories read, structures visited, the stamp, anything else that belongs to a world. A fresh world still shows them again, which is what you want when testing a new version.
  * When both sides know a card, the one with more answers wins, so playing two worlds in turn loses nothing. Cards that a newer version removed are not imported, but they stay in the file for older versions.
  * A one-line message on joining says how many cards were carried over. *Meine Lerndaten: exportieren oder löschen* (stamp menu) also deletes the profile.
  * Setting `crossWorldProfile` (default `true`) switches it off. Different game folders (separate instances or a different server install) do not share a profile; copy `config/deutschquest/profile/` to share across them.
  * New `CrossWorldTest` (merge rules, preferences only into fresh worlds, removed cards). The file reading and writing itself has only run as far as the server booting; I have not played two worlds in a row.

## 3.1.1
* **About 170 new words** in three files: `orte.tsv` (82 words for the nine sites: administration and forms, reporting and statements, weather, mountains, desert and caravan, market, harvest and granary, warehouse), `welt.tsv` (47: crafts, landscape, animals, feelings, idioms) `c1_mehr.tsv` (28 abstract nouns, verbs and adverbs) and `alltag_mehr.tsv` (14 everyday words). Words that already existed in the dictionary were left out, so nothing is asked twice.
* **61 more grammar exercises** (`focus_extra.tsv`) for connectors, subordinate clauses, tenses, relative clauses, word order, nominal style and prepositions, so the focus rounds of those sites repeat less. 1018 exercises in total.

## 3.1.0
* **The task tracker is gone, and everything that hung off it.** Removed: the real-work task list (`/aufgabe`, *Ich habe wirklich etwas fertiggestellt*), focus sessions and *hard focus*, strict mode and the task bar (`/fokus`, `/deutsch strikt`, `/deutsch leiste`), revive tokens, the death lock and the ghost (spectator) state (`/deutsch leben`, settings `startLives` and `deathLock`), and the focus-minutes condition of progress gates (`needFocusMinutes` in gate files is ignored if still present). **Dying is now vanilla**: nothing happens beyond what Minecraft does. Old saved data with these fields loads fine; the fields are simply dropped.
* **One way into a scenario.** The lectern of a site no longer starts the scenario; it explains the focus and offers *Schwerpunkt üben*. The scenario is offered by the person who lives there (Lagerhaus: stamp on a chest). Two scenario intros that named the wrong place were fixed (Der Bauantrag now concerns the Ratshaus, Der Wetterbericht starts at the Wetterstation).
* **Quest book.** New chapter *Kapitel 9 · Die neun Orte* with 19 quests: visit each site, practise its focus (five questions, four right), finish its scenario, and *Alle neun Schwerpunkte*. The nine site quests moved there from *Ankommen* (quest ids unchanged). New advancements `focus_<id>`, `site_<id>` and `foci_all` (also usable by other mods and data packs). Quest texts that sent players to the lectern for the scenario were corrected.
* **Diverse icons.** Every one of the 381 quests now has its own icon (a spawn egg for a mob quest, a block for a biome, a fitting item for a structure, dimension or advancement, else an unused item from the chapter's pool) instead of nine quests in ten sharing the chapter icon. New `tools/quests/icons.py`; `QuestBookTest` guards it.
* **Backdrops.** Each chapter has a muted pixel-art picture behind its quest tree (`assets/deutschquest/textures/quests/bg_<chapter>.png`, generated by `tools/quests/genbg.py`) written as a chapter image in the quest files. **Not seen in the FTB Quests GUI**: the position and scale of the picture are unchecked.
* `QuestInstaller` version 6: the quest files are rewritten on the first start.
* Docs updated (README, FEATURES, CONFIGURATION, INTEGRATIONS, INHABITANTS, ARCHITECTURE, DESIGN_NOTES, TESTING, CONTENT, SCENARIOS).

## 3.0.2
* **No skip.** The *Überspringen* button is gone from the question screen and from the chat, `/deutsch skip` and the network action behind it were removed, and `/deutsch runde` no longer drops an open question: a question that has been asked must be answered (a typed question still has *Hinweis*).
* **The notebook button moved to the top left corner** of the inventory screen, to the right of the FTB Library / FTB Quests sidebar buttons (it reads their position from the screen; without them it sits in the corner). Not seen in a graphical client: the exact spacing next to the quest button is unchecked.

## 3.0.1
* **A new word is no longer explained on the screen that asks about it.** The question screen used to show the whole vocabulary card (word, meaning, example) above the multiple-choice question, so the answer was printed on the screen. Now it shows only "NEUES WORT!" and the example sentence (the German one when you are asked for the meaning, the English one when you are asked for the German word), so the player works it out from context. The card appears on the answer screen afterwards, as before. Words without an example sentence show just the label.

## 3.0.0
* **Nine sites, one grammar focus each.** The world now has nine kinds of ruin, and each belongs to exactly one scenario and one grammar focus (new data file `foci.json`):

  | Site | Scenario | Focus |
  |---|---|---|
  | Lesehalle | Der Rat der Grenzstadt | Konnektoren und Nebensätze |
  | Ratshaus (new) | Der Bauantrag | Nominalstil und Funktionsverbgefüge |
  | Wortturm | Der Funkspruch | Konjunktiv I (indirekte Rede) |
  | Wetterstation (new) | Der Wetterbericht | Konjunktiv II |
  | Bergstation (new) | Die Expedition ins Gebirge | Zeitformen und Erzählzeiten |
  | Karawanserei (new) | Die verschwundene Karawane | Vermutungen und Modalverben |
  | Sprachbrunnen | Der Marktstreit | Verben und Nomen mit Präposition |
  | Kornspeicher (new) | Der Ernteplan | Passiv und Passiversatz |
  | Lagerhaus (new) | Der Lagerbericht | Relativsätze und Partizipialattribute |

* **Six new structures** (`ratshaus`, `wetterstation`, `bergstation`, `karawanserei`, `kornspeicher`, `lagerhaus`), each with six layouts that differ in size, material, decay and furnishing, its own loot table, biome tag (Bergstation in mountains, hills and taiga, Karawanserei in deserts, badlands and savanna, Wetterstation on coasts and windswept hills, the rest anywhere dry) and a lectern whose book explains one aspect of the focus. All are wrapped in `dry_jigsaw` (nothing generates in water). The three old ruins keep their layouts but their books now explain their focus.
* **What the focus does.** The people of a site and its lectern show the focus (name, a short explanation in German and English, how many of its exercises you have seen), *Schwerpunkt erklären* and *Schwerpunkt üben (5 Fragen)* (a round of exercises of just that focus, new Quiz category `focus:<id>`). A scenario offer has *Erst aufwärmen: 3 Übungen zum Schwerpunkt*. The lectern of every site opens the same dialog (before: only the Lesehalle).
* **Exercises.** About 230 new grammar exercises in eight files (`focus_*.tsv`), so every focus has between 40 and 60 items (typed and multiple choice, B2 and C1). `InhabitantsTest` fails if a focus has fewer than 30.
* **54 new stories**, six for each site (`lore/deutschquest.tsv`), every one a short text plus a question on the focus. Visiting a new ruin of the same kind tells a story you have not read yet.
* **People.** Five new roles (Ratsschreiber, Meteorologin, Karawanenführer, Müllerin, Lagerverwalter) with pets; the Kartografin moved to the Bergstation, the Archivarin now offers only the council scenario. Roles may offer nothing (guides). The look and sound of each site (particles, sounds) moved from code to `foci.json`.
* FTB Quests: six new structure quests in the chapter *Ankommen*; the three old ones describe their new focus.
* The scenario menu (K) names the nine places. `ScenarioService.onLectern` and `Inhabitants` no longer hard-code three structure ids.
* Test: `WorldgenFilesTest` (every site has its structure, set, pool of six layouts, biome tag, loot table and layouts; salts differ). Checked on a Forge server: all six new structures can be located, generate, get their people and pets and open the dialog with the focus options. **Not seen in a graphical client** (neither the new buildings nor the dialogs); layouts were checked by dumping the block data only. The German of the new exercises, books and stories needs a native-speaker review.

## 2.14.0
* **Answer screen.** After every answer a centred screen shows right or wrong (green or red frame), what you answered, the correct answer and the grammar note or the word card, in the paused game. It closes with Enter, Space, 1 or the button, and the next question or reward comes only after that. No more German in the chat during play (the chat still gets rewards and combos). Without the mod on the client the old chat messages stay. While the screen is open nothing else may start a question.
* **Reading questions are no longer guessable.** 347 of the story questions (and 12 of the text-in-real-life exercises) asked for a phrase copied from the text, so the right option was the one that appeared in it. They are now paraphrases and inferences ("Was folgt daraus?", "Warum ...?", "Wie ... man ...?"), and the wrong options use words from the text as well. `ContentFilesTest` fails if a new question's answer appears in its text (grammar-in-context entries of the mod's own ruins are exempt). The German is the author's and needs a native-speaker look.
* **The notebook.** A small leather book with a gold bookmark in the top right corner of the inventory screen opens an open-book view: one chapter per mod with a count, the found stories on the left page, the text, the answer and the grammar note on the right page (scroll with the mouse wheel). The K menu has it too ("Notizbuch"). Players without the mod on the client still get the written books. New packets `NotebookReq` / `NotebookData` (network protocol unchanged for older packets, but client and server must both be 2.14.0).
* Not tested: any graphical client (the screens are written against the Forge 1.20.1 GUI API and compile, but nobody has looked at them).

## 2.13.1
* **Artikel-Tore finally start.** Only the chicken game (Wortjagd) ever appeared: the gates needed three perfectly flat 3x3 areas with air above, which real terrain almost never offers, and then the scheduler fell back. Now four directions and two distances are tried; grass, flowers and leaves above the platforms are cleared for the game and put back afterwards. Water, containers and holes still rule a spot out. Checked on a test server: it starts on land, and is refused in the ocean (the scheduler then picks another game).
* **The tutoring monster appears on every wrong answer.** Callback questions (the bed riddle, loot, fishing, chests, trading) used to skip the punishment; `Quiz.finish` now punishes every wrong verdict (the separate calls were removed so nothing counts twice).
* **The monster chases from anywhere.** Its follow range is raised to 128 blocks, it re-targets its player every second, walks towards them while they are far away, and is moved next to them if it is more than 48 blocks off. (Written and unit-checked; not watched live with a real player.)
* **Ruins are not generated in water.** Lesehalle, Brunnen and Wortturm are wrapped in a new structure type (`deutschquest:dry_jigsaw`): nine ground samples around the start must not be water, otherwise that spot is skipped. Only newly generated chunks are affected; ruins that already exist stay where they are.
* **The reward says what it is.** It used to read "0x Luft" because the stack was already empty when the message was built.
* **Vocabulary: first time multiple choice, afterwards typed.** Everywhere (quizzes, loot, chests, trading, lore). A word that was answered wrongly stays a typed question; the correct answer is shown afterwards. Grammar items with options follow the same rule; choice-only items stay multiple choice.
* Test aids (only with `-Ddq.test=true`): `/dqgame <tor|jagd|satz> <x> <y> <z>` (y 0 = ground) and `/dqwet <x> <z>`. New test `QuizRuleTest`.

## 2.13.0
* **Forge-only content mods, integrated from their real jars.** Story entries (`lore/`), quest chains (`contracts/`, one FTB Quests group per mod in the chapters Abenteuer and Tiefe) and German mob names (`compat/`) for **Iron's Spells 'n Spellbooks, Mowzie's Mobs, Born in Chaos, L_Ender's Cataclysm, Dungeon Crawl, Artifacts and Relics**. Ids were read from the Forge 1.20.1 jars (advancement files, structure files, entity and item ids), not guessed. 72 new story entries and 36 quests. The mods' own German translations are missing or stale, so the German names are the author's choice; they need a native-speaker look.
* **Tutoring monsters from mods are reviewed.** Mowzie's Mobs are never used (none is a `Monster`), Cataclysm bosses are over the strength limit, and a built-in list (`Punish.BUILT_IN_BLOCK`) leaves out helper variants (`*_not_despawn`, `*_minion`, `*_assistant`, `siamese_*`), mini-bosses with world warnings and aquatic mobs that cannot move on land. `punishBlocklist` and `punishAllow` now accept `*` wildcards (`somemod:*`).
* **Right Click Harvest:** a crop harvested by right-click (no block-break event) can now ask the double-loot question like a normal harvest.
* The extra Brunnen story "Der tiefe Schacht" was a duplicate title and was skipped at load; renamed.
* 139 unit tests. New: `ContentFilesTest` (shape of every lore, contracts and compat file, existing mods included) and `PunishPatternTest`.
* Documented the **libraries that these mods need** (Expandability, Player Animation Library, Iron's Lib, OctoLib, LionfishAPI, GeckoLib, Cloth Config 11.x). Artifacts and Relics were checked statically only; their libraries are not on Modrinth.

## 2.12.0
* **People in the ruins.** Every Lesehalle, Wortturm and Sprachbrunnen now has named inhabitants (an archivist with a cat, a tower warden, a cartographer, a well keeper with a chicken, a merchant). Right-click one: scenarios, a story of the place, or a round of review questions. A sparkle over the head marks unfinished work. New file `inhabitants.json`, setting `inhabitants`. See `docs/INHABITANTS.md`.
* **Four new scenarios**, offered by the inhabitants and also in K > Szenarien (which now says who offers each): *Der Wetterbericht* (listening, C1: recall a fishing fleet before a storm, indirect speech, past subjunctive), *Der Marktstreit* (B2: price a stock against a competitor, polite negotiation, notice with passive), *Die verschwundene Karawane* (C1: separate facts from assumptions, revise after a flood warning), *Der Bauantrag* (C1: formal request to the building office, passive and nominal style). Each has its own ending text. Nine scenarios in all.
* **Ruins feel alive.** Candles, hanging lanterns, a reading nook, potted plants, a bell, a cartography table, street lamps, a market stall, a campfire with a cauldron; particles and soft sounds while you are inside. The layouts are unchanged; furnishing was added.
* **More stories.** 24 more hand-written stories for the three ruins (eight each), because the inhabitants can tell them on request. Every ruin now has 12.
* **Milestones and quests:** advancements `neighbour`, `scenarios_3`, `scenarios_all` and three quests in chapter 8.
* The "scenario waits" message no longer talks about the council for every scenario. 134 unit tests.

## 2.11.0
* **Structures stay interesting.** Each Akademie ruin now has six layouts (size, material, decay, floor plan, furnishing, signs, a different book each; `tools/structures/variants.py`). Each *new* structure you enter tells one story you have not read yet (38 new hand-written entries for the three own ruins, the five village types and 19 vanilla structures); previously a kind told its story once and never again.
* **Tutoring monsters:** strays saved in chunks from earlier sessions are removed (they never expired after a restart), a failed spawn now tries up to four other candidates before falling back to the potion effect, and every fallback is logged with the reason. A simulated wrong answer spawns monsters on a real server (`/dqpunish` test command). If you still see none: check difficulty (Peaceful uses the potion effect), K > Einstellungen > Strafmonster, that no focus session or minigame is running, and `logs/latest.log` for `Punishment monster … could not be spawned`.
* The chat message for a tutoring monster now says what appeared and where ("8 Blöcke südlich, bei X 6, Y 73, Z 15"); the potion-effect fallback says why. The startup log lists the monsters of each tier.
* **More tutoring monsters:** slime, magma cube, hoglin, wither skeleton, giant, endermite and silverfish are now in the pool (new setting `punishAllow`; pool at vanilla: 5 mild, 13 medium, 5 strong). Slimes spawn at size 2; mobs need headroom for their height. The startup log says why every other monster is excluded.
* **Docs brought up to date** (README, FEATURES, CONTENT, ARCHITECTURE, DEVELOPMENT, TESTING, INTEGRATIONS, DESIGN_NOTES, tools/README): scenarios, adaptive learning, voice, eight quest chapters, structure variants.

## 2.10.0
* **Scenario data packs and more domains (M6).** Any validated `*.json` in `config/deutschquest/scenarios/` becomes a scenario (broken or duplicate packs are skipped with the reasons logged). New menu *Szenarien*. Two new C1 scenarios: *Der Ernteplan* (agriculture) and *Die Expedition ins Gebirge* (exploration). Generic resolve text and LLM facts (decisions and events) for any scenario. 135 unit tests.

## 2.9.0
* **Speaking and listening (M5).** Listening exercise *Der Funkspruch* (spoken by the player's own computer; text shown only as a counted help), push-to-talk speech input in the writing screen (opt-in twice, bounded clips, transcript reviewed before submitting), gateway transcription path with the same budget and pacing, local German TTS (Windows System.Speech / macOS `say`), export and deletion of a player's learning data. See `docs/VOICE.md` for privacy and for what is **not yet verified** (the microphone, audible TTS and the new button on a real Windows client).
* Language check tool now covers scenario files. 128 unit tests.

## 2.8.0
* **Content adapters (M4).** *Lagerbericht*: right-click any container (chest, barrel, modded storage with an item handler) with the Aufgabenstempel; the game counts the contents, picks the two least-stocked items below 64, and starts a scenario built from those verified numbers (number questions computed from them, two order decisions, a formal requisition letter, deterministic resolution). Repeatable once per real day for rewards. Scenario engine gained `{variable}`/`{name:key}` placeholders, `answerExpr` and `repeat`.
* **Milestone advancements** (`deutschquest:first_text`, `council_started`, `council_done`, `storage_done`, `secure_1`, `secure_5`) and a new FTB Quests chapter **Kapitel 8 · Worte und Taten** that uses them; other mods and datapacks can hook them too. Quest installer version 4.
* Test aids `/dqstorage` (with `-Ddq.test`). Verified on a real Forge server: advancement ids resolve, storage scenario runs end to end with local judging.

## 2.7.0
* **First C1 quest (M3): *Der Rat der Grenzstadt*.** A seven-stage scenario (briefing with local number checks, three decisions, a written proposal, a counter-argument chosen by the decisions, a road-closing event, a neutral summary, a deterministic resolution) started at the lectern in the Lesehalle or from the menu. Written answers are judged by the LLM when available and by a deterministic offline rubric otherwise; rewards are bounded; failures are never punished. New `WritingScreen` (multi-line, word counter, saves a draft), scenario data pack with a validator that plays every combination of decisions, `ScenarioService`, `LlmService`, KI-status in the menu.
* The gateway retries a cut-off model reply once with a larger completion budget (found in live tests). 98 unit tests.

## 2.6.0
* **Sparing API use:** `PlayPacer` spreads the day's allowance over **active play time** so that it is used up after about five hours of play (32,000 tokens per hour of play, burst of 4, high/low priority, refunds). New settings `llmEnabled` (default false), `llmModel`, `llmHoursToExhaust`, `llmDailyTokens`, `llmDailyRequests`.
* **German content checks without a native speaker:** `tools/check/languagetool_check.py` and `model_review.py`; results and limits in `docs/LANGUAGE_CHECKS.md`. About twenty wording fixes (a coined word, a wrong weekday date, awkward phrasing, one question rewritten).
* **Adaptive learning engine (M2):** a skill model on top of the item-level spaced repetition (mastery, evidence, review after 1/3/7/14/30 days, difficulty band 70–85 %, task selection by weakness / urgency / transfer gap / novelty),
  a *Fähigkeiten und Trends* view in the menu, a versioned save with migration and a one-time backup of `deutschquest.dat`. Setting `adaptiveSelection`.
* **LLM gateway (M1):** provider interface, Groq client with strict JSON-schema output, quota ledger, prompt fencing, response validator, bounded gateway with deadline, one retry and non-punitive fallbacks. Not used by gameplay yet.
* JUnit 5 test suite (69 tests) and a live Groq test that runs only when `GROQ_API_KEY` is set.
* `docs/ROADMAP.md`, `docs/LLM_GATEWAY.md`, `docs/LEARNING_ENGINE.md`.

## 2.5.0
* Crosshair label is off by default when Jade is installed (Jade shows the German name); `G` still toggles it.
* The near-death emergency question has a configurable cooldown, default 15 minutes (`emergencyCooldownSeconds`).
* Structure story entries fire only inside or within four blocks of the structure's pieces (not in the padded bounding box).
* Tutoring monsters: no cap on the number at once; a wider spawn-spot search; Waystones and haggling questions now punish wrong answers too.
* The built-in plugin is registered through `ServiceLoader` (it was not loaded on Forge before).
* Repository documentation, `NOTICE.md`, generators and test scripts added; the build downloads the compile-only integration jars by itself.

## 2.4.0
* Hard questions (default): the passage disappears before the question, five options with matched distractors, vocabulary distractors of the same word class and article, typed answers sooner, no three-way article question.
  Per-player switch in the menu.

## 2.3.0
* Story entries for 24 vanilla structures and a global loot modifier that adds a "Fundstück" book to their chests (`structureBooks`, `structureBookChance`).

## 2.2.0
* 99 vanilla quests in seven chapters; quests for other mods are written only for installed mods; every quest has an icon.
* The in-game menu (key **K** or the stamp: tasks, focus, progress, settings) replaces chat buttons; chat commands became operator tools.

## 2.1.0
* Waystones integration (a right answer or no trip) and Jade integration (German name in the tooltip).

## 2.0.0 – Forge port
* Rebuilt for Forge 1.20.1 (47.4): events, networking (`SimpleChannel`), commands, client screen.
* FTB Quests replaces JustQuests; `QuestInstaller` writes the chapters into `config/ftbquests/quests`.
* Three custom ruins (Lesehalle, Wortturm, Sprachbrunnen) with books and loot.

## 1.x – Fabric (not in this repository)
* 1.0–1.6: vocabulary and grammar with spaced repetition, minigames, gates, task tracker and focus timer, loot-chest / trade / fishing questions, boss, portal and near-death moments, the pausing screen,
  tutoring monsters, real-life practice (situations, texts, law), 3,000+ dictionary-checked words, German names for about 18 mods.
* Later 1.x: story entries for 35 mods, villager "work orders".
* 1.8: JustQuests quests, the Aufgabenstempel, three custom ruins.
