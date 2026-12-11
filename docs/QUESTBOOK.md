# The quest book (FTB Quests)

Since 3.5.0 every supported mod of the current list has **its own chapter**, or shares a **group chapter** with other small mods (a mod that adds one or two biomes). The nine vanilla / DeutschQuest chapters stay as they were. With the whole reference pack the quest book holds **1703 quests in 46 chapters**; a chapter only appears when its mod is installed.

## Sidebar groups

Chapters are sorted into groups (`chapter_groups.snbt`): Akademie (the nine own chapters), Natur und Landschaft, Magie und Mystik, Technik und Werkstatt, Abenteuer und Gefahr, Nether, Himmel und Ende, Bauwerke und Strukturen. (A group *Alltag und Genuss* is defined for later but has no chapter, because none of the mods of the current list belongs there.) A group is only written when at least one of its chapters exists. Loaded on a real server with 3.5.1 and nine of the new mods added to the test pack: *Loaded 6 chapter groups, 22 chapters, 579 quests*, `questcheck` 1,031 ids and 0 unknown.

## What a mod chapter contains

Each chapter is a vertical stack of sections, in this order:

1. **Work orders** (`contracts/<mod>.tsv`): the hand-written chain of the mod, laid out as a dependency tree. Rewards: XP and items.
2. **Progress** (advancements of the mod): a tree that follows the mod's own advancement tree. German texts come from the mod's German language file where it has one, otherwise from `tools/quests/progress/<mod>.txt` (hand-written). Rewards scale with the advancement frame (task 20 XP, goal 40 XP + 2 emeralds, challenge 80 XP + 5 emeralds).
3. **Structures** (grid of 8 columns, no dependencies): one quest for every structure the mod adds (names from `tools/content/names_de.py`), grouped by kind (temple, castle, tower, village, camp, ship, dungeon, ruin, ...). The text says in German what kind of place it is; the task is the structure itself.
4. **Biomes** (grid): one quest for every biome the mod adds (names from the mod's language file or `names_de.py`).

Advancements that every player has on the first tick (the root advancement of a mod, `minecraft:tick` trigger or no criteria) get no quest, otherwise the chapter would start with a finished quest and everything below it unlocked; `tools/quests/autogrant.py` finds them in the jars and writes `autogrant.json`, which `build_progress.py` reads (five in the current list: Under the Moon, Mowzie's Mobs, Cataclysm, Terramity, Fangs 'n Claws). Structure, biome and advancement ids were read from the mod jars (`tools/quests/registry.json`). Quests for mods that are not part of the test server (for example the CurseForge-only ones) could not be checked against a running game.

## Chapters

Only mods of the current mod list have a chapter. <!-- CHAPTERS -->
### Natur und Landschaft

| Chapter | Mods | Quests |
|---|---|---|
| Regions Unexplored · Neue Regionen | regions_unexplored | 91 |
| Species · Vergessene Tiere | species | 44 |
| Environmental · Sumpf und Blüte | environmental | 21 |
| Neue Landschaften · Herbst und Wind | windswept, autumnity | 19 |
| Fangs 'n Claws · Jagd und Zähmung | fangs_n_claws | 38 |

### Magie und Mystik

| Chapter | Mods | Quests |
|---|---|---|
| Hex Casting · Muster und Macht | hexcasting | 12 |
| Botania · Mana und Blüten | botania | 59 |
| Iron's Spells 'n Spellbooks · Zauberbücher | irons_spellbooks, iss_magicfromtheeast | 47 |
| Malum · Seelenwerk | malum | 7 |
| Forbidden & Arcanus · Verbotene Künste | forbidden_arcanus | 8 |
| Biomancy · Fleisch und Blut | biomancy | 27 |
| Under the Moon · Nacht im Wald | under_the_moon | 30 |
| Celestisynth · Himmlische Waffen | celestisynth | 12 |

### Technik und Werkstatt

| Chapter | Mods | Quests |
|---|---|---|
| Create · Räder, Riemen und Mechanik | create | 112 |
| Industrial Foregoing · Fabrik | industrialforegoing | 8 |
| Cyberspace · Die virtuelle Welt | cyberspace | 8 |
| Scorched Guns · Die Waffenschmiede | scguns | 121 |

### Abenteuer und Gefahr

| Chapter | Mods | Quests |
|---|---|---|
| Mowzie's Mobs · Geister der Wildnis | mowziesmobs | 20 |
| Born in Chaos · Chaos und Dunkelheit | born_in_chaos_v1 | 18 |
| Cataclysm · Die großen Gegner | cataclysm | 41 |
| Terramity · Zufall und Technik | terramity | 39 |
| Alex's Caves · Die tiefen Höhlen | alexscaves | 140 |
| Schätze · Artefakte und Relikte | artifacts, relics, tombstone | 11 |
| Kulte und Verliese | netherman, dungeoncrawl, call_of_yucutan, awesomedungeonend | 43 |
| Kreaturen und Nester | threateningly_mobs, caves_and_creatures | 34 |
| Pact Magic · Verträge und Geister | otherverse | 27 |
| Archie's Dinosaurier · Urzeit-Echsen | ec_ad | 35 |
| Kleine Ergänzungen · Saloon und Verzauberungen | saloon, majruszsenchantments | 5 |

### Nether, Himmel und Ende

| Chapter | Mods | Quests |
|---|---|---|
| Better Nether · Die Hölle erkunden | betternether | 60 |
| Moog's Nether Structures · Bauwerke im Nether | mns | 48 |
| Moog's Soaring Structures · Schwebende Inseln | mss | 35 |
| Moog's End Structures · Bauwerke im Ende | mes | 24 |
| Eldritch End · Das fremde Ende | eldritch_end | 3 |

### Bauwerke und Strukturen

| Chapter | Mods | Quests |
|---|---|---|
| ATi Structures · Burgen und Ruinen | ati_structures | 55 |
| AdoraBuild · Häuser und Hütten | adorabuild_structures | 100 |
| Piglet Structures · Schweinereien | piglet_structures | 80 |
| Bloxy's Structures · Das Abenteuerreich | bloxysstructures | 17 |
<!-- /CHAPTERS -->

## Layout and backdrops

`QuestInstaller.chapter(...)` reads a marker at the start of each quest string (`@@tree:<section>@@` or `@@grid8:<section>@@`), stacks the sections vertically with a gap, lays tree sections out by dependency depth and grids in eight columns, and centres one backdrop picture behind the result. Backdrops (`assets/deutschquest/textures/quests/bg_<chapter>.png`, 1024 x 640) are generated deterministically by `tools/quests/genbg.py` and `genbg_themes.py` (forest, caves, castle, nether, end, machines, spellbook, ...), one per chapter with its own colours. Icons are chosen per chapter and kept distinct (`icons.py`). When the book is written, `QuestStyle` dresses each quest: it keeps the quest's own item icon and only adds FTB Quests' `shape` and `size` (structure: octagon, biome: circle, dimension: diamond, kill: pentagon, advancement: rounded square, item: square, checkmark: heart; the first quest of a chain is a larger hexagon, the last quest of a long chain and every boss or dimension goal a large gear). Layered icons (a plate image plus the item) are **not** used any more: FTB Library 2001.2.13 draws such combined icons far too large and upside down inside the quest book (seen in a real client), so since 3.10.5 every icon is one plain item. Each depth column of a tree section is wrapped into several side-by-side sub-columns (at most six rows tall) so long trees stay compact, and sections are separated by a small gap. The icon of a quest names its subject (a structure quest shows an item that fits the structure's name; a chapter shows an item typical of the mod). `tools/quests/icons_v2.py` produced those choices once; the old plate generator is kept in `tools/quests/` but is no longer used. `QuestBookTest` checks unique positions, valid groups and icons, at least nine in ten distinct icons per chapter and no leftover markers.

Not seen: how any of this looks in the FTB Quests GUI. Very tall chapters (Create, Alex's Caves, AdoraBuild) stretch one backdrop.

## Regenerating

```
python3 tools/quests/ftbgen2.py        # writes src/main/resources/ftbquests/parts.json
python3 tools/quests/genbg.py          # backdrops (only needed after changing chapters.py)
```

`tools/quests/chapters.py` is the chapter table (key, title, icon, group, theme, mods). `build_progress.py` builds the advancement, structure and biome sections. Quest ids are stable, so progress survives a regeneration. After changing ids run the server with `-Ddq.test=true` and the command `questcheck` (0 unknown expected; advancements that do not load in the game are listed in `DEAD` in `build_progress.py`).
