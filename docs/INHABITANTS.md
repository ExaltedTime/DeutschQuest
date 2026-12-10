# The people of the ruins (2.12.0, nine sites since 3.0.0)

Status: **built and tested on a real Forge server** (placement in naturally generated ruins, dialogs, scenario offers, the story and question options). **Not yet seen by a person in a graphical client:** the look of the new furnishings, the particles and sounds, the sparkle over a villager's head.

## What lives where

Every site of the Akademie gets its inhabitants the first time a player finds it (the same moment the structure story fires). Names come from a pool, picked per structure, so the next ruin has different people. They stand still, cannot be hurt and stay for good (they are saved in the world).

| Site | Focus | Inhabitant | Offers | Pet |
|---|---|---|---|---|
| Lesehalle | Konnektoren und Nebensätze | Archivarin | *Der Rat der Grenzstadt* | cat |
| Ratshaus | Nominalstil, Funktionsverbgefüge | Ratsschreiber | *Der Bauantrag* | cat |
| Wortturm | Konjunktiv I | Turmwächter | *Der Funkspruch* | |
| Wetterstation | Konjunktiv II | Meteorologin | *Der Wetterbericht* | parrot |
| Bergstation | Zeitformen | Kartografin | *Die Expedition ins Gebirge* | sheep |
| Karawanserei | Vermutungen | Karawanenführer | *Die verschwundene Karawane* | donkey |
| Sprachbrunnen | Verben und Nomen mit Präposition | Brunnenmeisterin (guide), Händler | *Der Marktstreit* | chicken |
| Kornspeicher | Passiv | Müllerin | *Der Ernteplan* | pig |
| Lagerhaus | Relativsätze, Partizipialattribute | Lagerverwalter (explains the stamp) | *Der Lagerbericht* starts at a chest, not from a person | cat |
| Torhalle | Artikel (the minigame *Artikel-Tore*) | Torwärter, stands in the middle of the courtyard | menu entry *Artikel-Tore spielen* | |
| Jagdhof | Wortschatz (the minigame *Wortjagd*) | Hühnerhirtin, stands in the middle of the pen | menu entry *Wortjagd spielen* | |

Right-click a villager: a short greeting (it depends on the time of day), the site's focus and how many of its exercises you have seen, then a menu with their scenarios (✓ marks finished ones), *Erzählen Sie mir eine Geschichte* (an unread story of this kind of ruin, with its question), *Schwerpunkt erklären*, *Schwerpunkt üben (5 Fragen)* and *Auf Wiedersehen*. A scenario is introduced in the speaker's own words, then by its own intro.

**The lectern** of a site only shows its grammar focus (name, tip in German and English) and offers *Schwerpunkt üben (5 Fragen)*; it does not start the scenario. Since 3.1.0 the scenario comes from the person who lives there (at the Lagerhaus from a chest with the stamp), so there is one way in, not two.

A green sparkle over the head means "this person has a scenario you have not finished". When you come within about eight blocks the person greets you once in chat.

## The ruins breathe

While you are inside a ruin, only you see and hear a little of its atmosphere: particles and a soft sound that fit the place (enchantment glyphs and page turns in the Lesehalle, rain at the Wetterstation, snowflakes at the Bergstation, campfire smoke in the Karawanserei, ...; set per site in `foci.json`). The new layouts also have candles, hanging lanterns, a reading nook, potted plants and a composter (Lesehalle), a cartography table, barrel, lanterns and a bell (Wortturm), and street lamps, a market stall, a campfire with a cauldron and hay (Sprachbrunnen).

## Data and settings

* `data/deutschquest/deutschquest/inhabitants.json`: roles (id, ruin, profession, name pool, greetings, story text, pet, `offers`: scenario id mapped to what the person says, `games`: minigame key mapped to the menu text, `centre`: stand in the middle of the ruin's first piece, or at the nearest free cell, instead of at a random free spot). Adding a scenario id to a role puts the scenario into the world.
* `inhabitants` (settings, default `true`): switch the people and their effects off. Already placed villagers stay in the world; they simply stop reacting.
* `Inhabitants` (Java): placement (`populate`, `findSpot`: ground floor and each upper floor of a tower, never on furniture), `onStructure` (called with the structure polling), `onInteract`, `talk`.
* Test aid (`-Ddq.test=true`): `/dqinhabit <structure> <x y z> <option>` places the people of the ruin at that position and opens the dialog for a fake player (option -1: only place).
* Milestones: `deutschquest:neighbour` (spoke to someone), `scenarios_3`, `scenarios_all`; FTB chapter 8 has quests for them.

## Not verified

* Looks and sounds in a real client; the quality of the German by a native speaker (the new texts were checked with LanguageTool only).
* Behaviour with mods that change villagers (for example mods that make every villager walk or trade). The villagers have no AI and no trades; another mod may still add behaviour.
* Many players at once in one ruin (placement is checked on each visit and runs on the server thread, so there is no race, but it has not been tried).
