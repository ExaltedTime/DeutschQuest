# Tools

Small scripts used to produce data and to test. None of them is needed to build or run the mod.

| Folder | Script | Purpose |
|---|---|---|
| `quests/` | `vanilla.py` | The 99 vanilla quests as data (chapters, texts, tasks, rewards, dependencies) |
| `quests/` | `quest_common.py` | Mod → chapter table, mod order, rewriting of the old "work order" wording |
| `quests/` | `ftbgen2.py` | Builds `src/main/resources/ftbquests/parts.json` from `vanilla.py` and `contracts/*.tsv` |
| `quests/` | `vstruct.py`, `genstruct.py` | Texts of the vanilla-structure entries → `lore/deutschquest.tsv` and `structure_books.json` |
| `structures/` | `sg.py`, `build.py` | A tiny structure-template writer (needs `pip install nbtlib`) and the three ruins |
| `test/` | `*.js` | mineflayer scripts that drive a test server (see `docs/TESTING.md`) |

All Python scripts locate the repository from their own path and write into `src/`. Run them from anywhere:

```bash
python3 tools/quests/ftbgen2.py
python3 tools/quests/genstruct.py
python3 tools/structures/build.py
```

After changing quest data, bump `QuestInstaller.VERSION` (see `docs/DEVELOPMENT.md`).
