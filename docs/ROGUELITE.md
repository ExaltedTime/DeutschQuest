# The roguelite layer (4.0.0)

DeutschQuest is now played as a small roguelite: a **camp** that grows, **expeditions** that are won or lost, and German that is used for **research**, not as an interruption.

## The loop

1. You live in the **camp**, a dimension of its own (always daylight, no hostile mobs, no weather problems). A new player arrives there on first login; the old overworld stays untouched.
2. At the **Rüstkammer** (smithing table) you choose your **loadout**: the items you put into its window are what goes on the next expedition. The number of slots grows with the camp tier (9, 14, 18, 27).
3. At the **Forschungstisch** (lectern) you prepare: read the dossier of a target and answer its question (intel), or research enchantments (below).
4. At the **Einsatztafel** (cartography table) you take one of three jobs and leave. Each job is a **fresh dimension**: the structure is searched in land nobody has visited, you land a few hundred blocks from it, and nothing is changed afterwards because the dimension is deleted.
5. On the expedition **nothing asks you a question**. You carry only the loadout. You need to reach the structure and either open the required number of containers in it (*Beute sichern*) or kill the marked mob (*Jagdziel erlegen*), then go back to the **Rückholstein** where you landed and right-click it.
6. **Success** (objective done, extracted): all you carry (surviving loadout and loot) goes into the **Lager** (stash, a barrel), you get Wissen and reward items, and your own gear from before the expedition is handed back. **Abort** at the stone: same, but no reward. **Death**: everything you took along or found is gone; your own gear and the stash are untouched. Leaving the game mid-expedition counts as death.

Rules that follow from this: your inventory is swapped for the loadout when you leave (everything else is stored safely and returned when you come back), loot is only safe once extracted, the camp stash can never be lost, and death in the camp costs nothing.

## Camp tiers

Upgrade at the **Ausbau** station (stonecutter). Costs are materials from the stash (extracted loot) plus **Wissen** (knowledge points from research and successful expeditions):

| Tier | Materials | Wissen | Gains |
|---|---|---|---|
| 2 | 32 iron ingots, 12 gold ingots | 40 | 14 loadout slots, 36 stash slots, Lazarett (heals before departure), harder jobs |
| 3 | 8 diamonds, 24 emeralds | 120 | 18 / 45 slots, Werkstatt (repairs gear), more building land |
| 4 | 2 netherite ingots, 16 diamonds | 300 | 27 / 54 slots, Peilstation (every expedition gets a compass), more building land |

The core of the camp (palisade, plaza, stations, the Prüfstand hut) is protected; outside the fence you can build freely up to a radius that grows with the tier. The stations are ordinary vanilla blocks recognised by position, so no other mod and no extra assets are needed.

## Research (all German, none of it during an expedition)

* **Intel**: at the Forschungstisch pick a job and answer the question of its dossier (the story entries the mod already had, 500 structures). Each right answer raises the intel on that target by one (max 3): 1 = compass to the structure, 2 = supply chest at the Rückholstein, 3 = the target glows and the Wissen reward is 1.5×.
* **Enchantments**: every enchantment works from the start, but its name and description are hidden (shown as changing glyphs in the enchanting-table font) until researched. Carry an enchanted item on an expedition (it must be in your loadout), then at the Forschungstisch describe in German what it does. A description that is right in substance and mostly correct German unlocks the name and description (and pays Wissen). Descriptions for all vanilla enchantments are in `rogue/enchants.tsv`; for other mods' enchantments the mod's own description text is used if it has one, otherwise only a language model can judge.

## Who judges the German

`[llm] backend` in the settings: `OFF` (keyword check only), `CLOUD` (Groq, your key in `GROQ_API_KEY` or `config/deutschquest/groq.key`), `LOCAL` (any OpenAI-compatible server on your machine, e.g. Ollama) or `TEST` (offline stand-in). With no model, or when the model fails or is unsure, a **keyword check** is used: it only looks at whether the important words of the true description occur (alternatives with `/`, e.g. `brand/brenn/feuer`) and **does not check grammar**. Every result says which judge was used.

The **Prüfstand** (a hut east of the camp) is for trying this out: judge your own explanation of a sample enchantment and see the model and the keyword check side by side, or run the known-answer set (`rogue/bench.tsv`, 31 answers, expected verdicts written by the author and in need of review) and get the agreement rate, which is also written to `config/deutschquest/bench-report.txt`.

## What changed for the old features

* Questions, story entries, minigames and punishment monsters are **off during expeditions** and work as before in the camp.
* Waystones teleport normally (no question) and are blocked on expeditions. Corail Tombstone is not involved because death on an expedition is handled by this mod.
* CEFR levels (B2, C1) are no longer shown to the player; the content keeps its labels internally.
* The first login after the update backs up the old learning progress (`config/deutschquest/backup_pre_roguelite/`) and starts afresh; the old FTB quest chapters are moved to the same folder. Both can be switched off (`[rogue] cleanBreak`, `retireQuestBook`).

## Settings and commands

Everything is in `config/deutschquest/settings.toml` (editable in game with the Configured mod). There are no player commands. Operator tools: `/deutsch rogue probe <structure>` (create a fresh dimension, find the structure, report, delete it), `rogue camp`, `rogue tier <1-4>`, `rogue give <wissen>`, `rogue ui <board|research|upgrade|bench|enchants|armory|stash>`, and with `-Ddq.test=true` `rogue selftest` (the whole loop, logged as PASS/FAIL).

## How it works and what it costs

* Dimensions are created at run time by extending the server's level map (found by field type, so it does not depend on obfuscated names) with the overworld's generator, so every worldgen mod's structures can appear. No other mod is needed. A dimension is deleted when the run ends; leftovers from a crash are removed at the next start.
* Locating a structure in fresh land blocks the server for roughly 5 to 15 seconds (measured on the 80-mod test pack) when a job starts.
* Curios and other equipment slots outside the vanilla inventory are **not** part of the loadout swap: they stay on the player.

## Verified and not verified

Verified: runtime dimension creation, structure search and deletion on a dedicated server with the 80-mod pack (desert pyramid and ancient city); the whole loop in a real client (24 checks in `RogueSelfTest`: gear swap, death, extraction, rewards, stash, Wissen, hunt target, enchantment research); the board, detail, upgrade and Prüfstand screens in a real client; the enchantment masking (name lines replaced by obfuscated glyph-font lines).
Not verified: a human playing an expedition (walking to the structure, opening real containers, fighting the target), the loadout and stash windows with a mouse, the Rückholstein click in play, the camp at night/in other tiers, the LOCAL and CLOUD backends, the Configured screen, and German texts by a native speaker.
