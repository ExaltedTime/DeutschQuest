# Notices

The code of DeutschQuest is MIT licensed (see `LICENSE`).

Since 8.0.0 the mod bundles no third-party text data: the dictionary, example sentences, law texts and mod name lists of the German-learning layer were removed (they are in the git history, branch `archive/learning-layer-7.4.0`, with their licences in that version's `NOTICE.md`).

What remains was written for this project:

* the enchantment table (`data/deutschquest/deutschquest/rogue/enchants.tsv`), the bestiary texts (`bestiary.tsv`, `bestiary_facts.tsv`) and the mission data (`data/deutschquest/missions/`);
* the structure templates of the camp are not bundled: they are read from the Adorabuild structures mod when it is installed;
* the German names of the mod's own items come from `lang/de_de.json`;
* the opening film's music (`sounds/intro_music.ogg`) is "Adventure Intro Title [Cinematic, Epic]" by blufox, from OpenGameArt.org, released under **CC0** (public domain; no credit required, given here anyway);
* `assets/<modid>/lang/de_de.json` for third-party mods are machine translations of those mods' English texts, filling only keys the mods have no German for; the original English texts belong to their mod authors.
