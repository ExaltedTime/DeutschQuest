# The quest book (FTB Quests)

Since 3.5.0 every supported mod has **its own chapter**, or shares a **group chapter** with other small mods (a mod that adds one or two biomes). The nine vanilla / DeutschQuest chapters stay as they were. With the whole reference pack the quest book holds **1643 quests in 60 chapters**; a chapter only appears when its mod is installed.

## Sidebar groups

Chapters are sorted into eight groups (`chapter_groups.snbt`): Akademie (the nine own chapters), Alltag und Genuss, Natur und Landschaft, Magie und Mystik, Technik und Werkstatt, Abenteuer und Gefahr, Nether, Himmel und Ende, Bauwerke und Strukturen. A group is only written when at least one of its chapters exists. Loaded on a real server together with 3.5.0: *Loaded 5 chapter groups, 18 chapters, 555 quests* (the test pack contains 14 of the supported mods).

## What a mod chapter contains

Each chapter is a vertical stack of sections, in this order:

1. **Work orders** (`contracts/<mod>.tsv`): the hand-written chain of the mod, laid out as a dependency tree. Rewards: XP and items.
2. **Progress** (advancements of the mod): a tree that follows the mod's own advancement tree. German texts come from the mod's German language file where it has one, otherwise from `tools/quests/progress/<mod>.txt` (hand-written). Rewards scale with the advancement frame (task 20 XP, goal 40 XP + 2 emeralds, challenge 80 XP + 5 emeralds).
3. **Structures** (grid of 8 columns, no dependencies): one quest for every structure the mod adds (names from `tools/content/names_de.py`), grouped by kind (temple, castle, tower, village, camp, ship, dungeon, ruin, ...). The text says in German what kind of place it is; the task is the structure itself.
4. **Biomes** (grid): one quest for every biome the mod adds (names from the mod's language file or `names_de.py`).

Structure, biome and advancement ids were read from the mod jars (`tools/quests/registry.json`). Quests for mods that are not part of the test server (for example the CurseForge-only ones) could not be checked against a running game.

## Chapters

### Alltag und Genuss

| Chapter | Mods | Quests |
|---|---|---|
| Farmer's Delight · Feld und Herd | farmersdelight | 8 |
| Genuss · Wein, Brot und Tee | vinery, bakery, candlelight, beachparty, herbalbrews | 25 |
| Alltagshelfer · Rucksack und Schild | travelersbackpack, supplementaries | 11 |

### Natur und Landschaft

| Chapter | Mods | Quests |
|---|---|---|
| Biomes O' Plenty · Landschaften | biomesoplenty | 7 |
| Regions Unexplored · Neue Regionen | regions_unexplored | 91 |
| Species · Vergessene Tiere | species | 44 |
| Environmental · Sumpf und Blüte | environmental | 21 |
| Naturalist · Tiere beobachten | naturalist | 8 |
| Tide · Angeln und Meer | tide | 10 |
| Neue Landschaften · Herbst und Wind | windswept, autumnity, ecologics | 22 |

### Magie und Mystik

| Chapter | Mods | Quests |
|---|---|---|
| Hex Casting · Muster und Macht | hexcasting | 12 |
| Botania · Mana und Blüten | botania | 59 |
| Iron's Spells 'n Spellbooks · Zauberbücher | irons_spellbooks, iss_magicfromtheeast | 47 |
| Malum · Seelenwerk | malum | 1 |
| Forbidden & Arcanus · Verbotene Künste | forbidden_arcanus | 2 |
| Biomancy · Fleisch und Blut | biomancy | 27 |
| Under the Moon · Nacht im Wald | under_the_moon | 30 |
| Spectrum · Farbe und Licht | spectrum | 6 |
| Celestisynth · Himmlische Waffen | celestisynth | 12 |

### Technik und Werkstatt

| Chapter | Mods | Quests |
|---|---|---|
| Create · Räder, Riemen und Mechanik | create | 112 |
| Industrial Foregoing · Fabrik | industrialforegoing | 8 |
| Modern Industrialization · Industrie | modern_industrialization | 6 |
| Ad Astra · Raumfahrt | ad_astra | 8 |
| Werkstoffe und Flug | mythicmetals, immersive_aircraft | 9 |
| Cyberspace · Die virtuelle Welt | cyberspace | 3 |

### Abenteuer und Gefahr

| Chapter | Mods | Quests |
|---|---|---|
| Mine Cells · Das Verlies | minecells | 8 |
| Aquamirae · Das eisige Meer | aquamirae | 7 |
| Illager Invasion · Die Belagerung | illagerinvasion | 7 |
| Friends & Foes · Freunde und Feinde | friendsandfoes | 6 |
| Dungeons · Verliese der Tiefe | mr_dungeons | 6 |
| Mowzie's Mobs · Geister der Wildnis | mowziesmobs | 20 |
| Born in Chaos · Chaos und Dunkelheit | born_in_chaos_v1 | 18 |
| Cataclysm · Die großen Gegner | cataclysm | 41 |
| Terramity · Zufall und Technik | terramity | 39 |
| Alex's Caves · Die tiefen Höhlen | alexscaves | 140 |
| Schätze · Artefakte und Relikte | artifacts, relics, tombstone | 11 |
| Kulte und Verliese | netherman, dungeoncrawl, adventurez, call_of_yucutan, awesomedungeonend | 47 |
| Kreaturen und Nester | threateningly_mobs, caves_and_creatures | 34 |
| Pact Magic · Verträge und Geister | otherverse | 27 |

### Nether, Himmel und Ende

| Chapter | Mods | Quests |
|---|---|---|
| Better Nether · Die Hölle erkunden | betternether | 60 |
| Moog's Nether Structures · Bauwerke im Nether | mns | 48 |
| Aether · Das Reich im Himmel | aether | 7 |
| Moog's Soaring Structures · Schwebende Inseln | mss | 35 |
| Deeper and Darker · Die tiefste Tiefe | deeperdarker | 8 |
| Galosphere · Kristalle der Tiefe | galosphere | 5 |
| Better End · Das Ende, neu gedacht | betterend | 72 |
| Moog's End Structures · Bauwerke im Ende | mes | 24 |
| Enderwesen und Sterne | endermanoverhaul, mr_stellarity, eldritch_end | 16 |

### Bauwerke und Strukturen

| Chapter | Mods | Quests |
|---|---|---|
| ATi Structures · Burgen und Ruinen | ati_structures | 55 |
| AdoraBuild · Häuser und Hütten | adorabuild_structures | 100 |
| Piglet Structures · Schweinereien | piglet_structures | 80 |

## Layout and backdrops

`QuestInstaller.chapter(...)` reads a marker at the start of each quest string (`@@tree:<section>@@` or `@@grid8:<section>@@`), stacks the sections vertically with a gap, lays tree sections out by dependency depth and grids in eight columns, and centres one backdrop picture behind the result. Backdrops (`assets/deutschquest/textures/quests/bg_<chapter>.png`, 1024 x 640) are generated deterministically by `tools/quests/genbg.py` and `genbg_themes.py` (forest, caves, castle, nether, end, machines, spellbook, ...), one per chapter with its own colours. Icons are chosen per chapter and kept distinct (`icons.py`). `QuestBookTest` checks unique positions, valid groups and icons, at least nine in ten distinct icons per chapter and no leftover markers.

Not seen: how any of this looks in the FTB Quests GUI. Very tall chapters (Create, Alex's Caves, AdoraBuild) stretch one backdrop.

## Regenerating

```
python3 tools/quests/ftbgen2.py        # writes src/main/resources/ftbquests/parts.json
python3 tools/quests/genbg.py          # backdrops (only needed after changing chapters.py)
```

`tools/quests/chapters.py` is the chapter table (key, title, icon, group, theme, mods). `build_progress.py` builds the advancement, structure and biome sections. Quest ids are stable, so progress survives a regeneration. After changing ids run the server with `-Ddq.test=true` and the command `questcheck` (0 unknown expected; advancements that do not load in the game are listed in `DEAD` in `build_progress.py`).
