# Tools

Small scripts used to produce data and to test. None of them is needed to build or run the mod.

| Folder | Script | Purpose |
|---|---|---|
| `quests/` | `vanilla.py` | The 105 vanilla quests as data (chapters, texts, tasks, rewards, dependencies) |
| `quests/` | `quest_common.py` | Mod → chapter table, mod order, rewriting of the old "work order" wording |
| `quests/` | `ftbgen2.py` | Builds `src/main/resources/ftbquests/parts.json` from `vanilla.py` and `contracts/*.tsv` |
| `quests/` | `vstruct.py`, `genstruct.py`, `structure_stories_extra.tsv` | Texts of the structure entries (base + hand-written extra stories) → `lore/deutschquest.tsv` and `structure_books.json` |
| `structures/` | `sg.py`, `build.py` | A tiny structure-template writer (needs `pip install nbtlib`) and the three original ruins |
| `structures/` | `variants.py` | Five generated layouts per ruin (size, material, decay, furnishing, book) and the template pools |
| `content/` | `draft_structure_stories.py` | Drafts extra story entries with a Groq model (a draft only; needs review) |
| `check/` | `languagetool_check.py`, `model_review.py` | German checks (LanguageTool, model review); see `docs/LANGUAGE_CHECKS.md` |
| `test/` | `*.js` | mineflayer scripts that drive a test server (see `docs/TESTING.md`) |

All Python scripts locate the repository from their own path and write into `src/`. Run them from anywhere:

```bash
python3 tools/quests/ftbgen2.py
python3 tools/quests/genstruct.py
python3 tools/structures/build.py
(cd tools/structures && python3 variants.py)
```

After changing quest data, bump `QuestInstaller.VERSION` (see `docs/DEVELOPMENT.md`).
