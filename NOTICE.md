# Notices for bundled data

The code of DeutschQuest is MIT licensed (see `LICENSE`). Data files under `src/main/resources/data/deutschquest/deutschquest/` keep the licenses of
their sources:

| Data | Source | License |
|---|---|---|
| `vocab/dictionary.tsv` (headwords, gender, plural, English meaning) | TU Chemnitz *Ding* German-English dictionary | GPL-2.0-or-later |
| Cross-checks of gender, plural and word class in `vocab/dictionary.tsv` | Wiktionary data via kaikki.org and the `german-nouns` table | CC BY-SA |
| Example sentences and their translations | Tatoeba | CC BY 2.0 FR |
| `practice_gesetz.tsv` (law gap-fills) | Bürgerliches Gesetzbuch and Grundgesetz, from gesetze-im-internet.de | public domain (amtliche Werke) |
| Word frequency used to estimate levels | OpenSubtitles frequency lists | used only to derive a level estimate; no text is bundled |
| `vocab/vanilla_labels.tsv` (German names of vanilla items, blocks, mobs, biomes) | Minecraft's own German language file | © Mojang; names only |
| Names of other mods' items and mobs in `compat/*.tsv` | each mod's own German translation file | the respective mod's license; names only |

Everything else (the texts of the practice items, story entries, quest letters, structure texts, situations, grammar exercises) was written for this project.

Levels (A1 to C1) in the dictionary data are **estimates** derived from word frequency, not an official CEFR list.
