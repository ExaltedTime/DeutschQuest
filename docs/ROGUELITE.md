# The roguelite layer (4.2.0)

DeutschQuest is now played as a small roguelite: a **camp** that grows, **expeditions** that are won or lost, and German that is used for **research**, not as an interruption.

## The loop

1. You live in the **camp**, a dimension of its own (always daylight, no hostile mobs, no weather problems). A new player arrives there on first login, gets a small **starter kit** (stone tools, a bow, leather armour, bread, torches; the boots wait in the stash) and a short welcome panel that explains the four stations; the old overworld stays untouched.
2. At the **Rüstkammer** (smithing table) you choose your **loadout**: the items you put into its window are what goes on the next expedition. The number of slots grows with the camp tier (9, 14, 18, 27).
3. At the **Forschungstisch** (lectern) you prepare: read the dossier of a target and answer its question (intel), or research enchantments (below).
4. At the **Einsatztafel** (cartography table) you take one of three jobs and leave. Each job takes place in the **expedition arena**, one ordinary dimension that ships with the mod: a structure is generated in land nobody has visited, a **world border** fences a small area around it (a few chunks wider than the structure), you land at the edge of that area facing it, and afterwards the arena is wiped (entities removed, border widened, the land itself deleted at the next server start). Only one expedition can be active at a time (single-player).
5. On the expedition **nothing asks you a question**. You carry only the loadout. You need to reach the structure and either open the required number of containers in it (*Beute sichern*) or kill the marked mob (*Jagdziel erlegen*), then go back to the **Rückholstein** where you landed and right-click it. *Beute sichern* has a guaranteed **Expeditionsbeute** chest in the middle of the structure; opening it completes the job. The Rückholstein cannot be broken or blown up. You arrive with a few seconds of strong protection, and no hint, notice or question interrupts you while you are out there.
6. **Success** (objective done, extracted): all you carry (surviving loadout and loot) goes into the **Lager** (stash, a barrel), you get Wissen and reward items, and your own gear from before the expedition is handed back. **Abort** at the stone: same, but no reward. **Death**: everything you took along or found is gone; your own gear and the stash are untouched. Leaving the game mid-expedition does **not** end it: the run is saved and picked up again when you come back (the area is regenerated identically). If the arena data is gone (for instance a copied world), you are sent back to the camp and the expedition is closed without loss of your own gear.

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

Since 4.2.0 all of the following are **off** unless `[rogue] classicFeatures = true`: questions of every kind outside the camp's research, minigames, punishment monsters, word/lore/bestiary notices, progress gates, the Akademie people.

* Questions, story entries, minigames and punishment monsters are **off during expeditions** and work as before in the camp.
* Waystones teleport normally (no question) and are blocked on expeditions. Corail Tombstone is not involved because death on an expedition is handled by this mod.
* CEFR levels (B2, C1) are no longer shown to the player; the content keeps its labels internally.
* The first login after the update backs up the old learning progress (`config/deutschquest/backup_pre_roguelite/`) and starts afresh; the old FTB quest chapters are moved to the same folder. Both can be switched off (`[rogue] cleanBreak`, `retireQuestBook`).

## Settings and commands

The language model is set up in game (Prüfstand or Forschungstisch: backend, key field in single-player, connection test). Everything else is in `config/deutschquest/settings.toml` (editable in game with the Configured mod). There are no player commands. Operator tools: `/deutsch rogue probe <structure>` (generate the structure in the arena, report the time, wipe it), `rogue endrun` (emergency: closes the current expedition), `rogue camp`, `rogue tier <1-4>`, `rogue give <wissen>`, `rogue ui <board|research|upgrade|bench|enchants|armory|stash>`, and with `-Ddq.test=true` `rogue selftest` (the whole loop, logged as PASS/FAIL).

## Menus

All roguelite screens (board, mission brief, research, upgrade, enchantments, Prüfstand, summary, welcome) share one design: a dark panel with a gold rule, item-icon cards with a tag, flat buttons, keys 1–9, arrow keys, Enter, mouse wheel, and **Esc closes every one of them** (the old mission screen could not be left). The Rüstkammer and the Lager are real chest windows with a themed header and capacity; locked slots are shown hatched and cannot be used. Panels pause a single-player game; the brief and the summary are shown a few seconds after arrival/return so they never replace the "loading terrain" screen.

## How it works and what it costs

* The mod ships two datapack dimensions: `deutschquest:camp` (flat) and `deutschquest:expedition`, whose generator (`deutschquest:arena`) behaves like the overworld except that **no structure generates by itself**. For a job the mod generates one structure of the chosen kind at a random far-away place (found by a biome search in the structure's allowed biomes, which is quick) and registers its start for that single chunk, so the normal pipeline builds it, with terrain, loot and mobs. Outside the border the land is plain terrain without structures, so it looks natural. Nothing is created or removed with reflection any more, and the dimension also works in an existing world.
* Starting a job takes about 1.5 to 4 seconds on the 80-mod test pack (measured: desert pyramid 3.7 s, plains village 2.3 s, igloo 1.4 s, ancient city, monument, mansion and stronghold 1.1–2.6 s). The old per-run dimensions and the 5–25 s structure locating are gone.
* Arena land is deleted at the next server start unless an expedition is still open.
* Curios and other equipment slots outside the vanilla inventory are **not** part of the loadout swap: they stay on the player.
* Structures with huge footprints get a bigger border; if no fitting spot is found within a few attempts the job is refused with a message instead of freezing.

## Verified and not verified

Verified: structure generation in the arena on a dedicated server with the 80-mod pack and an existing world (desert pyramid, village, igloo, ancient city, monument, mansion, stronghold, swamp hut, a Dungeon Crawl dungeon); the whole loop in a real client (35 checks in `RogueSelfTest`: gear swap, loot chest, border, protected Rückholstein, saving and resuming a run, death, extraction, rewards, stash, Wissen, hunt target, enchantment research); the arrival (stable position, full health, terrain loaded, brief panel after loading); quitting the client mid-run and resuming; the board, detail, research, upgrade, Prüfstand and armory screens and Esc in a real client; `./gradlew test build`.
Not verified: a human playing an expedition for real (walking to the structure, fighting the target), the loadout and stash windows with a mouse, the camp at night/in other tiers, very large structures, the LOCAL and CLOUD backends, the Configured screen, migration of a real old world, and German texts by a native speaker.
