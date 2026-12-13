# The roguelite layer (4.4.0)

DeutschQuest is now played as a small roguelite: a **camp** that grows, **expeditions** that are won or lost, and German that is used for **research**, not as an interruption.

## The loop

1. You live in the **camp**, a dimension of its own (always daylight, no hostile mobs, no weather problems). A new player arrives there on first login, gets a small **starter kit** (stone tools, a bow, leather armour, bread, torches; the boots wait in the storage hall) and a short welcome panel that explains the stations; the old overworld stays untouched.
2. At the **Rüstkammer** (smithing table) you choose your **loadout**: the items you put into its window are what goes on the next expedition. The number of slots grows with the camp tier (9, 14, 18, 27, 36).
3. At the **Forschungstisch** (lectern) you prepare: read the dossier of a target and answer its question (intel), or research enchantments (below).
4. At the **Einsatztafel** (cartography table) you take one of three jobs and leave. Each job takes place in the **expedition arena**, one ordinary dimension that ships with the mod: a structure is generated in land nobody has visited, a **world border** fences a small area around it (a few chunks wider than the structure), you land at the edge of that area facing it, and afterwards the arena is wiped (entities removed, border widened, the land itself deleted at the next server start). Only one expedition can be active at a time (single-player).
5. On the expedition **nothing asks you a question**. You carry only the loadout. You need to reach the structure and either open the required number of containers in it (*Beute sichern*) or kill the marked mob (*Jagdziel erlegen*), then go back to the **Rückholstein** where you landed and right-click it. *Beute sichern* has a guaranteed **Expeditionsbeute** chest in the middle of the structure; opening it completes the job. The Rückholstein cannot be broken or blown up. You arrive with a few seconds of strong protection, and no hint, notice or question interrupts you while you are out there.
6. **Success** (objective done, extracted): all you carry (surviving loadout and loot) goes into the barrels of the **Lagerhalle** (the storage hall; whatever does not fit is handed to you), you get Wissen and reward items, and your own gear from before the expedition is handed back. **Abort** at the stone: same, but no reward. **Death**: everything you took along or found is gone; your own gear and everything in the hall are untouched. Leaving the game mid-expedition does **not** end it: the run is saved and picked up again when you come back (the area is regenerated identically). If the arena data is gone (for instance a copied world), you are sent back to the camp and the expedition is closed without loss of your own gear.

Rules that follow from this: your inventory is swapped for the loadout when you leave (everything else is stored safely and returned when you come back), loot is only safe once extracted, what lies in the hall can never be lost, and death in the camp costs nothing.

## Camp tiers

The camp starts small and grows. At tier 1 there is a round plaza with a **campfire** in the middle, inside a palisade (gates south, east and west), with four houses and the hall: Forschungstisch (large house), Einsatztafel (jungle house), Rüstkammer (acacia house), Händler (cherry house) and the Lagerhalle. Every further tier adds something you can see: the Lazarett (tier 2), the Werkstatt (tier 3), the Peilstation (tier 4), the hall's beacon (tier 5), and lamp posts along the fence.

The houses are taken from the **Adorabuild structures** when that mod is installed, and **re-skinned to one palette**: every wood family (oak, birch, jungle, acacia, dark oak, cherry, mangrove) becomes spruce, like the hall and the palisade; leaves, beds and tinted glass are unified, vines removed. If a template is missing, a small hut of our own is built instead, so the camp also works without that mod. Every building faces the plaza, has a sign and path, and a **floating caption** above its door ("Einsatztafel – Kartentisch: Auftrag wählen, aufbrechen"); the blocks you use carry a small caption too ("Rechtsklick: …"). The captions are ordinary text display entities (tag `dq_label`), kept in sync with the layout every few seconds.

**The camp is expanded at the campfire** (right-click it). The menu first lists what the next tier brings (new houses, slots, hall upgrades, shop stock, job danger, building land) and what it costs; after the upgrade the same list is shown again as "new in this camp". Costs are materials taken from the **barrels of the hall** plus **Wissen** (knowledge points from research and successful expeditions):

| Tier | Materials | Wissen | Gains |
|---|---|---|---|
| 2 | 32 iron ingots, 12 gold ingots | 40 | Lazarett (heals), 14 loadout slots, Sophisticated Storage barrels in the hall (copper barrels and stack upgrades ×2 can be bought), more shop goods, jobs up to danger 3, building land 72 |
| 3 | 8 diamonds, 24 emeralds | 120 | Werkstatt (repairs gear), 18 slots, crafting terminal in the hall (iron barrels, stack ×4), jobs up to danger 4, building land 88 |
| 4 | 2 netherite ingots, 16 diamonds | 300 | Peilstation (every expedition gets a compass), 27 slots, wireless terminal for sale (gold barrels, stack ×8), building land 104 |
| 5 | 4 netherite ingots, 32 diamonds, 64 emeralds | 600 | a beacon at the hall and the advanced wireless terminal for sale (diamond barrels, stack ×16), 36 slots, building land 120 |

Tier 5 is a camp tier only: the danger of the jobs stops at the level of tier 4.

The core of the camp (palisade, plaza, stations, houses, the hall) is protected; outside the fence you can build freely up to a radius that grows with the tier. The stations are ordinary vanilla blocks recognised by position, so no other mod and no extra assets are needed. **No creature spawns by itself in the camp** (animals, monsters, patrols; eggs, breeding, buckets and commands still work); creatures that had wandered in earlier are removed once. **The layout changed in 4.4.0** (smaller start, campfire as the upgrade station, no separate stash house): the first time an older camp is loaded, the area inside the fence is cleared and rebuilt once; Wissen, tier and coins are kept, and **whatever lay in the old hall's barrels is put back into the new ones** (an old personal stash, from before the hall was the only storage, is moved in too, as far as it fits); anything you built inside the fence is gone.

## Storage hall (Lagerhalle)

A hall east of the plaza (built by the mod itself) **is the camp's storage**: loot from expeditions, goods from the shop and the materials for camp upgrades go into and out of its barrels. There is no second, hidden stash. It needs **Tom's Storage** (terminal, connector, wireless terminals) and **Sophisticated Storage** (barrels and their upgrades), both installed by the player; without them the hall still stands, with vanilla barrels.

The hall's storage is every barrel (or chest) inside the hall that touches the barrel wall: exactly what Tom's connector joins and its terminal shows. More room: set more barrels against the others. If the hall is full, whatever does not fit is handed to you instead of being lost.

1. **Tier 1:** a wall of nine barrels with an **Inventory Connector** in the middle and a **Storage Terminal** in front.
2. **Tier 2:** the barrels (also those you added) become Sophisticated Storage barrels (contents kept).
3. **Tier 3:** the terminal becomes a **Crafting Terminal** (automatic).
4. **Tier 4:** the **Wireless Terminal** can be bought (it operates a terminal you look at from up to 16 blocks).
5. **Tier 5:** the **Advanced Wireless Terminal**, already bound to the hall's terminal, can be bought, and a **beacon** is lit at the hall. With the beacon the terminal works at any distance inside the camp dimension. It does not work in other dimensions (Tom's Storage needs a beacon of level 4 for that, which the camp does not have), so it is useless on an expedition. That is intended.

**Nothing of this is handed out.** The **Lagerbuch** (the lectern in the hall) is a shop for the hall's upgrades, paid in **Münzen** and applied at once:

* **Barrel tier** (copper from camp tier 2, then iron, gold, diamond at tiers 3–5): 12 / 24 / 48 / 96 Münzen per barrel. The tier upgrade of Sophisticated Storage itself is run on each barrel, so contents, wood and upgrades stay.
* **Stack upgrade** ×2 / ×4 / ×8 / ×16 (tiers 2–5): 8 / 16 / 32 / 64 Münzen per barrel, put into a free upgrade slot of the barrel (or replacing a smaller stack upgrade).
* **Wireless Terminal** 120 Münzen (tier 4), **Advanced Wireless Terminal** 400 Münzen (tier 5); a lost one can be bought again.

If you cannot afford all barrels, as many as you can pay are upgraded and the menu offers the rest again. In test mode everything is free. Münzen come from selling loot to the Händler. The prices are constants in `Upgrades` and easy to change.

The crafting recipes of the Tom's Storage crafting terminal, wireless terminal and advanced wireless terminal, and of Sophisticated Storage's tier and stack upgrades, are **removed from the game** (`[rogue] lockStorageRecipes`, on by default; done at every start and `/reload`, the other mods' files are not touched), so the progression cannot be skipped by crafting. Everything else of those mods is as usual.

## Händler (shop)

The shopkeeper stands in the cherry house east of the plaza (a Wandering Trader without AI that cannot be hurt; right-click opens the shop; the loom is the station too). You **sell** items from your backpack or the hall for **Münzen**, and **buy** goods with them (the stock grows with the tier). Prices come from a table (ores, gems, food, loot of the mods, gear by material and wear, enchantments, potions) with a rarity-based fallback. Not bought: filled containers, the hall's devices, everything this mod or Waystones hands out, and items the camp itself needs.

## Test mode

For trying things without working for them: `[rogue] testMode = true` in the settings, or the card "Testmodus" at the Forschungstisch (single-player owner or operator), or `/deutsch rogue test on|off`. In test mode you are in creative mode, upgrades and shop goods are free, dying on an expedition counts as an abort (nothing is lost), and the research table offers shortcuts (next tier, +200 Wissen, +500 Münzen, new jobs, rebuild the camp). Turning it off puts you back in survival.

## Research (all German, none of it during an expedition)

* **Intel**: at the Forschungstisch pick a job and answer the question of its dossier (the story entries the mod already had, 500 structures). Each right answer raises the intel on that target by one (max 3): 1 = compass to the structure, 2 = supply chest at the Rückholstein, 3 = the target glows and the Wissen reward is 1.5×.
* **Enchantments**: every enchantment works from the start, but its name and description are hidden (shown as changing glyphs in the enchanting-table font) until researched. Carry an enchanted item on an expedition (it must be in your loadout), then at the Forschungstisch describe in German what it does. A description that is right in substance and mostly correct German unlocks the name and description (and pays Wissen). Descriptions for all vanilla enchantments are in `rogue/enchants.tsv`; for other mods' enchantments the mod's own description text is used if it has one, otherwise only a language model can judge.

## Who judges the German

`[llm] backend` in the settings: `OFF` (keyword check only), `CLOUD` (Groq, your key in `GROQ_API_KEY` or `config/deutschquest/groq.key`), `LOCAL` (any OpenAI-compatible server on your machine, e.g. Ollama) or `TEST` (offline stand-in). With no model, or when the model fails or is unsure, a **keyword check** is used: it only looks at whether the important words of the true description occur (alternatives with `/`, e.g. `brand/brenn/feuer`) and **does not check grammar**. Every result says which judge was used.

The **Prüfstand** is for trying this out (the hut is gone since 4.3.0; the card "Sprachmodell" and the test panel are at the Forschungstisch, and for operators `rogue ui bench` opens it): judge your own explanation of a sample enchantment and see the model and the keyword check side by side, or run the known-answer set (`rogue/bench.tsv`, 31 answers, expected verdicts written by the author and in need of review) and get the agreement rate, which is also written to `config/deutschquest/bench-report.txt`.

## What changed for the old features

Since 4.2.0 all of the following are **off** unless `[rogue] classicFeatures = true`: questions of every kind outside the camp's research, minigames, punishment monsters, word/lore/bestiary notices, progress gates, the Akademie people.

* Questions, story entries, minigames and punishment monsters are **off during expeditions** and work as before in the camp.
* Waystones teleport normally (no question) and are blocked on expeditions. Corail Tombstone is not involved because death on an expedition is handled by this mod.
* CEFR levels (B2, C1) are no longer shown to the player; the content keeps its labels internally.
* The first login after the update backs up the old learning progress (`config/deutschquest/backup_pre_roguelite/`) and starts afresh; the old FTB quest chapters are moved to the same folder. Both can be switched off (`[rogue] cleanBreak`, `retireQuestBook`).

## Settings and commands

The language model is set up in game (Forschungstisch, card "Sprachmodell": backend, key field in single-player, connection test). Everything else is in `config/deutschquest/settings.toml` (editable in game with the Configured mod). There are no player commands. Operator tools: `/deutsch rogue probe <structure>` (generate the structure in the arena, report the time, wipe it), `rogue endrun` (emergency: closes the current expedition), `rogue camp`, `rogue tier <1-5>`, `rogue rebuild` (rebuild the camp), `rogue test <on|off>`, `rogue give <wissen>`, `rogue ui <board|research|upgrade|bench|enchants|armory|shop|hall|test>`, `rogue coins <n>`, `rogue go <1-3>` (leave on job n of the board at once), and with `-Ddq.test=true` `rogue selftest` (the whole loop, logged as PASS/FAIL).

## Menus

All roguelite screens (board, mission brief, research, upgrade, enchantments, language-model test panel, shop, hall, summary, welcome) share one design: a dark panel with a gold rule, item-icon cards with a tag, flat buttons, keys 1–9, arrow keys, Enter, mouse wheel, and **Esc closes every one of them** (the old mission screen could not be left). The Rüstkammer is a real chest window with a themed header and capacity; locked slots are shown hatched and cannot be used. Panels pause a single-player game; the brief and the summary are shown a few seconds after arrival/return so they never replace the "loading terrain" screen.


## Title screen

The main menu is DeutschQuest's own (`[rogue] customTitleScreen`, on by default; switch it off to get the vanilla menu or another mod's): the panorama under a dark veil, the two-colour title, a rule and a subtitle, flat buttons (Weiterspielen with the last world, Einzelspieler, Mehrspieler, Optionen, Mods, Beenden), a random German tip and the version. It replaces exactly the vanilla title screen and nothing else.

## How it works and what it costs

* The mod ships two datapack dimensions: `deutschquest:camp` (flat) and `deutschquest:expedition`, whose generator (`deutschquest:arena`) behaves like the overworld except that **no structure generates by itself**. For a job the mod generates one structure of the chosen kind at a random far-away place (found by a biome search in the structure's allowed biomes, which is quick) and registers its start for that single chunk, so the normal pipeline builds it, with terrain, loot and mobs. Outside the border the land is plain terrain without structures, so it looks natural. Nothing is created or removed with reflection any more, and the dimension also works in an existing world.
* Starting a job takes about 1.5 to 4 seconds on the 80-mod test pack (measured: desert pyramid 3.7 s, plains village 2.3 s, igloo 1.4 s, ancient city, monument, mansion and stronghold 1.1–2.6 s). The old per-run dimensions and the 5–25 s structure locating are gone.
* Arena land is deleted at the next server start unless an expedition is still open.
* Curios and other equipment slots outside the vanilla inventory are **not** part of the loadout swap: they stay on the player.
* Structures with huge footprints get a bigger border; if no fitting spot is found within a few attempts the job is refused with a message instead of freezing.

## Verified and not verified

Verified: structure generation in the arena on a dedicated server with the 80-mod pack and an existing world (desert pyramid, village, igloo, ancient city, monument, mansion, stronghold, swamp hut, a Dungeon Crawl dungeon); the whole loop in a real client (35 checks in `RogueSelfTest`: gear swap, loot chest, border, protected Rückholstein, saving and resuming a run, death, extraction, rewards, stash, Wissen, hunt target, enchantment research); the arrival (stable position, full health, terrain loaded, brief panel after loading); quitting the client mid-run and resuming; the board, detail, research, upgrade, Prüfstand and armory screens and Esc in a real client; `./gradlew test build`.
Not verified: a human playing an expedition for real (walking to the structure, fighting the target), the loadout and stash windows with a mouse, the camp at night/in other tiers, very large structures, the LOCAL and CLOUD backends, the Configured screen, migration of a real old world, and German texts by a native speaker.

4.3.0 additions, verified in a real client: the new camp at tier 1 and 5 (buildings, orientation, hall, beacon), the hall, shop and test-mode panels, the tier-2 kit, the recipe lock (49 recipes removed), test mode on and off, no rain and no lightning in the camp, the title screen at GUI scales 2 to 4, the 36-step self test, `./gradlew test build`.
Not verified in 4.3.0: the storage terminal's window with the barrels in it, upgrading a barrel, the wireless terminals in the hand (all read from the other mods' code), a right click on the shopkeeper, the camp on a dedicated server, other mods that replace the title screen.

4.4.0 additions, verified in a real client: the camp at tier 1, 3 and 5 (one spruce palette, joined palisade fences, captions on every house and station), the campfire menu (what a tier brings, what it costs), the Lagerbuch buying barrel tiers and a stack upgrade for all hall barrels with their contents kept, the rebuild of an old camp keeping the old barrels' contents, the border wall (walk stopped at the edge; a teleport far past it was put back, no damage), no respawn of animals or monsters in the camp after killing them all (65 s), the self test on the final build at tier 3 (55 passed, 0 failed, including the barrel tier and stack upgrades with contents kept; a run on a world whose barrels already sit at the tier's cap skips the tier-upgrade checks, because they only run while there is something left to upgrade), the crafting terminal in the hall at tier 3, `./gradlew test build` (216 tests, 0 failures, 1 skipped).
Not verified in 4.4.0: the wireless terminals bought at tier 4 and 5 and used in the hand, the terminal window with the barrels in it, barrel tiers above iron and stack upgrades above ×2, the hall on a dedicated server, the one-time rebuild on a real player's older world, whether "the screen turns red but you can pass the border" is gone for good (the walk was stopped at the edge in the client; the server wall is a safeguard), German wording by a native speaker.
