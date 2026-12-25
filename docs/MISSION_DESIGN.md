# Mission design (design discussion, supplement to the campaign documents)

Design source: the discussion "DeutschQuest – Mission Design Discussion" (December 2026). It **supplements** the earlier design documents summarised in
[CAMPAIGN.md](CAMPAIGN.md) ("DeutschQuest Design and Tier 1", "DeutschQuest Tiers 2 and 3"). Part A is the decisions as they were made; part B compares them with
what the mod does today (8.5.5) and lists what is new, what conflicts, and what is still open. Nothing in part A is built just because it is written here.

---

## Part A – the decisions

### 1. General mission philosophy
* Combat rewards **tactical thinking** over rushing into structures: the player is encouraged to isolate enemies, observe their surroundings and choose engagements carefully.
* Use existing **vanilla and modded structures** extensively instead of hand-designed environments.
* Missions vary in **objectives, enemy compositions, loot and secondary objectives**; they do not always revolve around retrieving an item.
* A structure can have **several difficulty tiers**. Higher tiers raise enemy *coordination* and bring more complex compositions, not merely more health and damage.
* Vanilla **mining and building** stay generally unrestricted.

### 2. Starting expedition: forest exploration
* The first expedition is a relatively **peaceful, open-ended forest exploration**.
* It covers several predefined biomes and low-tier **surface** structures, **no significant underground** structures.
* **No mandatory objective** beyond returning safely.
* Single enemies by day, **small groups at night**.
* The player can find **clues that unlock other expeditions** (e.g. meeting a pillager patrol can reveal an outpost).
* Suitable structure-generation mods are to be investigated and tested with **Just Enough Structures**.

### 3. Availability and recovery
* Discovered expeditions are generally available for **one visit**, not permanently unlocked.
* **Dying turns the expedition into a recovery mission**: the player's equipment is distributed among chests throughout the structure.
* Recovery difficulty rises with **every further death** and with **every camp tier**; it should always stay **slightly ahead of the player's progression**.
* A potentially **endless death spiral is intentional and acceptable**. The player must still be able to progress through other expeditions.

### 4. Pillager outposts
Possible primary objectives: eliminate the garrison; assassinate a commander; rescue prisoners; raid supplies; sabotage operations; gather intelligence; defend a position; steal a valuable item.

Higher difficulties add: more diverse compositions; **predetermined patrol routes**; **retreating and regrouping**; **defensive formations** (vindicators protecting ranged pillagers); stronger commanders and specialised enemies.

**Stealth:** some missions, especially theft, have deliberately **disproportionately strong enemies** so that the player looks for alternatives to open combat. A custom **stealth system** handles detection, suspicion, investigation and patrols, so the player can watch and exploit openings.

### 5. Villages
* Unlike ordinary expeditions, a discovered village **stays on the campaign map**.
* Its purpose: **trading, gathering intelligence, discovering further expeditions**. It is not a source of consequence-free loot.
* **Stealing alerts guards and iron golems and damages reputation.** Guard strength scales with the value of the loot on offer.
* Falling reputation causes, in this order: (1) higher prices; (2) less willingness to give intelligence; (3) refusal to trade or give clues; (4) guards hostile on sight.
* Candidate supporting mods: ChoiceTheorem's Overhauled Village, Towns and Towers, Better Villages, Guard Villagers. **No final selection.**

### 6. Further ideas
* A special **jukebox** that replaces Minecraft's ambient music with the inserted disc.
* A reusable **enemy coordination and formation system**.
* A reusable **stealth and detection system**.
* A **village reputation and property-ownership system**.
* **Data-driven mission definitions** so large numbers of modded structures can be integrated.

### 7. Next steps
Review the vanilla structures one by one, then the modded ones, then pick content mods for the first demonstration playthrough. For **every structure** define:
primary and optional objectives; difficulty tiers; enemy compositions and behaviour; expected loot; eligible biomes; discoverable clues and follow-up expeditions; required gameplay systems; possible exploits, balance problems and sources of repetition.
Priority: a coherent, replayable expedition system with enough variety **without** heavy hand-crafting per structure.

---

## Part B – status against the mod (8.5.5)

| # | Decision | Today | What it means |
|---|----------|-------|---------------|
| 1 | Tactical combat | The threat toolkit (`threats.json`) already gives per-structure compositions, wild groups, summoners, equipment and effects. Nothing yet makes isolating or luring enemies pay off (no formations, no detection). | Needs the **coordination** and **stealth** systems (below). |
| 1 | Vanilla and **modded** structures | Only the 33 vanilla structures are offered; the mod structures are **switched off** (`Missions.MOD_MISSIONS`) because their danger was uneven. | **Reverses** the earlier "vanilla only" decision: modded structures come back one mod at a time, each with its own table (ROGUELITE.md). |
| 1 | Varied objectives | Objective types exist: chests, captives (escort), hunt targets, lecterns, barrels/cobwebs, defend the cauldron, evidence, "free prisoners" (outpost). | Add types per structure as listed in part A, point 4; the data format already allows it. |
| 1 | Difficulty tiers by coordination | Only `scale` per variant (enemy count) and the structure's danger tier 1–4. | Tiers must change **behaviour**, which needs the coordination system. |
| 1 | Mining and building free | In expeditions only the extraction stone is protected; the camp's fences and stations are protected. | Already as decided. |
| 2 | Forest exploration first | `explore_forest` exists next to plains, desert, snow, coast, sea and portal explorations; exploration regions have 2–4 points of interest, a clue site first, and need nothing but a safe return. | Needs a check against the wording: day singles / night groups, surface structures only, the clue to a pillager outpost. Structure mods: **not yet tested with Just Enough Structures.** |
| 3 | One visit; death becomes recovery | A lead is consumed on success and on death; an aborted run keeps it. A death creates a recovery lead with the lost items in chests and guards, scaled by earlier failures and camp tier; the loss only grows. | Largely built. "Slightly ahead of progression" is only approximated by the scale; the endless spiral is already the behaviour. |
| 4 | Outpost objectives | Built: free the prisoners (optional), the top chest (required). The data also has hunt, defend, evidence. | Missing: commander assassination as its own objective, sabotage, intelligence, steal-with-stealth. |
| 4 | Patrols, regrouping, formations | Not built. | New system: **enemy coordination** (patrol routes, retreat and regroup, protect-the-ranged formations). |
| 4 | Stealth | Not built. | New system: **detection** (sight/sound, suspicion levels), **investigation**, patrol timing, exploitable openings; theft missions get deliberately overpowered guards. |
| 5 | Persistent villages | A village is an ordinary one-visit lead (tier 1 `village`, tier 2 `occupied_village`); villagers are rescued as camp residents. | **New**: a place on the campaign map that stays, found by clues, lost to raids or bad reputation, then lost for good (decided). Conflicts with the current "a lead is consumed" model, so it needs a second kind of map entry. |
| 5 | Theft, reputation, guard scaling | Not built. | New: **reputation and property** system with the four-step deterioration; guards and golems alerted by stealing. |
| 5 | Village mods | None chosen. | Open decision. |
| 6 | Special jukebox | Not built. | Small, independent: a block that mutes the game's music while it plays. |
| 6 | Data-driven missions | Built: `data/deutschquest/missions/*.json` (families, variants, objectives, grants, unlocks). | Extend for per-tier behaviour and for modded structures. |

| 2/5 | Knowledge through clues | Today the briefing's knowledge comes from **earlier expeditions of the same family** (8.5.0 "Kundschaft": structure 1, enemies 3, ground 4, loot and danger 5; recoveries are known in full). The campaign model already stores **clues** (unconfirmed, probable, confirmed, with a reliability), and a lead has five knowledge fields (structure, threats, hazards, loot, risk). | The clue system becomes the source of knowledge, replacing or joining the family-experience count; the knowledge fields need two more (coordination, objective) and a *nothing / a structure exists* stage. |
| 1/4 | Coordination rating | Not stored anywhere. | New field per variant next to the danger tier and `scale`, shown on the briefing once known. |

### Systems this design needs (not built)
1. **Coordination and formations** (reusable): roles, patrol routes, retreat/regroup, protect-the-ranged. Used by outposts, convoys, borders, bastions.
2. **Stealth and detection** (reusable): suspicion, investigation, patrols that can be observed. Used by theft, intelligence, sabotage.
3. **Reputation and property**: per village, with the four stages; hooks for stealing from containers and killing villagers.
4. **Persistent places on the campaign map** (villages), next to one-visit leads.
5. **Structure-mod pipeline**: find structures with Just Enough Structures, give each a table (objectives, tiers, threats, biomes, loot, clues).

### Decided after the discussion
* **Villages (settled 2026-12-23, corrected the same day):** a village is **found through clues** (like a pillager patrol hinting at an outpost, or intelligence from another village) and then **stays on the campaign map**. It can be **lost** through **raids** or through **bad reputation**, and a lost village is **lost for good** (it cannot be recovered or won back; an earlier note that said "recoverable" was wrong). That is what gives the reputation steps and the guards their weight. Still open: whether reputation is **per village** or one bad deed also costs standing with other villages, and whether a raid can be **prevented** (a defence mission) before it happens.

* **Two related ratings (settled 2026-12-23):** a structure has a **danger tier** (1–4, as now) and a **coordination** rating. They are **two ratings, not unrelated**: the player must be able to tell from the briefing what kind of fight to expect. How tightly they are tied is open (see below).
* **Coordination stays within one step of the danger tier (settled 2026-12-23).** Danger is the main number the player reads; coordination changes how the fight feels. **How many coordination levels there are, and how far coordination goes, is left to the implementation**: what is feasible decides it (the author: decide when it is actually built, whatever levels make sense).
* **The objective is revealed with the first clue (settled 2026-12-23; replaces the "second clue" note of the same day).** The objective is fundamental, and with the commitment rule below the player must know it **before** they enter, so the first clue says *that a structure exists* **and what the objective is**. The later clues add what the place is, coordination, danger and loot. (An objective such as "free the prisoners" can hint at the kind of place; how much the wording gives away is open.)
* **A scouting minute, then commitment (settled 2026-12-23):** on entering a mission the player has **one minute** in which they can still **abort**. After that minute a mission can only be left by **dying** or by **completing the objective**. The reason: today leaving early keeps whatever you carried out, so the objective has no reason to be finished (code: an abort pays nothing but the carried loot and keeps the lead; only a success pays the reward profile, the optional bonus, residents, flags, new leads and clues). Open details:
  * missions **without a required objective** (the forest exploration: "return safely") must stay free to leave at any time;
  * a way out for **stuck states** (the target is gone, a bug, a modded structure that cannot be finished): the design must guarantee that completion is always reachable;
  * when the minute **starts** (after the arena has loaded and the player can move) and whether it ends **early** at the first kill or the first item taken (so a chest cannot be emptied and then aborted for free);
  * what an abort inside the minute costs (nothing, or the lead, or a clue); with the objective known from the first clue, a free peek matters much less;
  * the name: "Kundschaft" is already the 8.5.0 star rating on a lead.
* **The forest's night groups do not scale with the camp tier (settled 2026-12-23).** The forest is the starter area and stays peaceful: day singles and small night groups, the same at every camp tier.
* **Knowledge comes from clues (settled 2026-12-23):** a discovered expedition does **not unlock with its details**. What the player knows grows with the **clues** found, in this order: with **no clue** there is nothing; with **one clue** the player knows *there is a structure* (where) and *what the objective is*, nothing else about it; with **more clues** they learn *what it is*, *how coordinated the enemies are*, *how dangerous it is*, and, with still more, *what loot* can be found and *what the objective is*. The exact number of clues per step is open.

### Open questions for the author
* The clue ladder: how many clues per step, what counts as a clue (a find on an expedition, a village's intelligence, a patrol met), and does a **wrong or unconfirmed clue** show wrong information (the clue model already has *unconfirmed / probable / confirmed* and a reliability)?
* Which structure mods first? (None chosen; the village mods in point 5 are candidates, not decisions.)
* Special missions taken from other maps (parkour; see the private repository `DeutschQuest-Special_Missions`) are a separate track and are not part of this document.

---

## Part C – which structures exist (inventory of the test mod set, 2026-12-23)

Counted from the `worldgen/structure` files of the mods in the test client's mod folder (a superset of the author's list; the count of the author's own folder may differ). 553 structure definitions in 37 mods besides vanilla's 33. A "structure" here is whatever the mod registers: dungeons and fortresses, but also small houses, camps and single trees. Roles are a first guess from the names and need the review of part A, point 7.

**Big, expedition-sized places (candidates for missions)**

| Mod | # | Examples |
|---|---|---|
| Cataclysm | 14 | abandoned spire, abandoned temple, abandoned village, acropolis |
| Born in Chaos | 31 | dark tower, clown caravans (many biome variants) |
| Terramity | 17 | chthonic cathedral, chthonic dungeon, chthonian breach, ancient outcrop |
| Moog's Nether / Ocean / End / Soaring structures | 48 / 27 / 24 / 35 | nether bridges, Atlantis tribune, conduit arch, astral hideaway, ender spire, arena, castle ruin |
| ATi Structures | 55 | ancient temple, arachnid dwelling, stoneworks |
| Iron's Spells 'n Spellbooks | 9 | citadel, evoker fort, catacombs, ancient battleground |
| Threateningly Mobs | 13 | distortion dungeon, flame palace, creature nests |
| Cult of Azazel (+ Wrath of Paimon) | 11 + 1 | believer house, gast chamber, Paimon's castle |
| Mowzie's Mobs | 4 | monastery, umvuthana grove, wrought chamber, frostmaw spawn |
| Scorched Guns | 6 | Asgharian citadel and tower, Osgood lab |
| Bloxy's Structures | 9 | battle tower, catacombs, forgotten ruins |
| Frozen Dominion | 4 | frozen citadel, expedition camp, powder shaft |
| T.O Magic 'n Extras | 4 | ancient laboratory, void cathedral, echo shrine |
| Awesome Dungeon: The End | 5 | end castle, end palace |
| Alex's Caves | 14 | abyssal ruins, acid pit, cake cave, dino bowl (cave biomes) |
| Species / Call of Yucatán / Malum / Dungeon Crawl / Masik's Puzzle Dungeon | 4 / 2 / 1 / 1 / 1 | dig site, crypt, weeping well, dungeon, puzzle dungeon |

**Small or ambient (flavour, village-like, camps; probably not missions on their own)**
AdoraBuild: Structures (100 houses in many wood types), Piglet Structures (80 ruins, houses, pillager barrel outposts per biome), Caves and Creatures (15, candy cottages), Windswept (5), Autumnity, Environmental, Under the Moon, Eldritch End, Saloon, Corail Tombstone (abandoned graves), Forbidden & Arcanus (floating nipa), ISS: Magic From The East, Pact Magic.

**Things to settle before testing**
* Which of these are *expeditions* (a mission with objectives), which are *ambient* (they only appear along the way, or give clues), and which are *village variants* (AdoraBuild and Piglet could supply occupied villages, outposts and camps).
* A structure of a mod needs a table (objectives, tiers, threats, biomes, loot, clues). The mod's own monsters (Cataclysm, Born in Chaos, Mowzie's) already hold part of the danger: the toolkit can name their creatures.
* The structure gallery dimension (4.7.0, test menu) shows every structure of one mod in a grid, which is the fastest way to look at them before choosing.

**Structure mods that are not in the set (from memory, not checked)**
Candidates commonly used with 1.20.1: the YUNG's Better series (dungeons, mineshafts, strongholds, fortresses, desert and jungle temples, ocean monuments, witch huts), Repurposed Structures (biome variants of vanilla structures), Dungeons and Taverns, Towns and Towers, When Dungeons Arise, Integrated Dungeons and Structures, ChoiceTheorem's Overhauled Village, Better Villages and Guard Villagers (the last three from point 5). Their availability and licences for 1.20.1 would need checking one by one.

---

## Part D – notes on the mod list (2026-12-23)

The author is still working out what the intended mod list is. For now: **no map mods, no minimaps (Xaero's Minimap is no longer meant to be played with the mod) and no waystones**. The mod's own mission map and the camp are meant to cover finding places and getting around. Nothing in the code depends on those mods (checked: no reference to Xaero in the repository).

**Update, same day:** the mod list in the test client was only a **test**, not the final list. Mods can be added or taken out. **Iron's Spells 'n Spellbooks stays for certain**: the author wants a magic mod, and this one fits well.

Its 9 structures (from its worldgen files): **ancient battleground** and **citadel** (both Nether, in bastion biomes), **catacombs**, **evoker fort**, **pyromancer tower**, **mountain tower**, **ice spider den**, **impaled icebreaker**, **mangrove hut**. Roles are still to be decided with the author.

* **Every tier gets its own exploration missions (settled 2026-12-23).** All three tiers (Overworld, Nether, End) have open-ended exploration missions of their own, not just the forest at the start. Today (checked in the data files): Overworld has `explore_forest`, `plains`, `coast`, `snow`, `desert`, `sea` and `portal`; the Nether has `explore_nether_crimson`, `basalt` and `soul` (camp tier 2); **the End has no exploration family yet**. Open: whether the Overworld needs a harder tier-2 and tier-3 exploration on top of the tier-1 ones, and what an End exploration is (the outer islands, the void, the End cities' surroundings).

* **Tier 1 explorations only cover gentle, forest-like biomes (said 2026-12-23, details open).** The first tier should only generate forest and taiga biomes, "or other similar things". That does not match the data today: at camp tier 1 there are also `explore_plains`, `explore_coast`, `explore_snow` and `explore_desert`. **Plains count too** ("planes or whatever"). The author is **not sure about the other biomes** (coast, snow, desert): undecided whether they stay at tier 1 or move later. Open: which other biomes count as "similar" (birch or flower forest, snowy taiga?), whether coast, snow and desert move to a later tier, and whether this restricts only the exploration missions or the arena terrain of every tier-1 mission.

* **Desert exploration moves to tier 2 (said 2026-12-23).** The desert is its own exploration and harsher (husks, temples), so it belongs to tier 2. Tier 2 may also get a **snowy, icy sea** exploration and a **mountains** exploration; the author is not sure whether these two can be coupled nicely. **What the code allows (checked):** an exploration family has one `region`, and each region is a list of "home" biomes the arena looks for (`Regions.home`) plus its own wild groups (`Regions.wildPlan`). A region can name **several biome types** (the `snow` region already lists snowy plains, snowy taiga, snowy slopes, grove and ice spikes), so *one* exploration over "icy sea + mountains" is easy to define. The catch: the arena settles on whichever of the biomes is **closest**, so a run would be one or the other, not a trip across both. Two separate explorations (icy sea, mountains) are the cleaner fit. Today `explore_sea` is tier 2 and has no icy variant; there is no mountains region yet. Not changed in the code yet: desert is still camp tier 1.

* **Explorations cover a family of similar biomes, not one exact biome (said 2026-12-23).** The desert exploration includes the **badlands** and its variants, "always similar biomes". This is already how the `desert` region works in the code (desert, badlands, wooded badlands, eroded badlands). The author also said that icy sea and mountains are **not combined into one exploration** ("two separate pairings"); what exactly the second pairing is (e.g. icy sea with frozen or snowy coast, mountains with their own family of peaks and slopes) is still to be settled, and the earlier note above that suggested "one or the other" for a combined run no longer applies.

* **Tier 2 gets three separate explorations (clarified 2026-12-23):** **desert** (with badlands), **icy sea** and **mountains**, each its own exploration, none combined. The author is unsure whether that is **too many**. For counting: the Overworld already has `explore_sea` and `explore_portal` at camp tier 2, and the Nether has three more; with the three new ones the Overworld would have five at tier 2. A way to keep the number down is to make the icy sea a **variant of the existing sea exploration** (frozen ocean added to its biomes) instead of a new family, which leaves two new families (desert, mountains). Open.

* **Correction, same day: icy sea and mountains ARE together (settled).** Tier 2 gets **two** new explorations, not three: **desert (with badlands)** and one **icy exploration** that covers the icy sea *and* the mountains (frozen ocean, frozen and jagged peaks, snowy slopes). This replaces the three-separate note and the "not combined" notes above, and the worry about too many mostly goes away (the Overworld ends up with four at tier 2: sea, portal, desert, icy). Code facts that matter when it is built: a region can list many biomes, but the arena settles near the **closest** of them, so a run lands in the sea part *or* the mountain part and the other part has to be within reach on foot (frozen oceans often border peaks, but not always). The existing tier 1 `snow` exploration (snowy plains and taiga, slopes, grove, ice spikes) overlaps the new icy one; open whether `snow` stays a gentle tier 1 exploration or is folded into the icy one at tier 2. Nothing is built yet.

* **Colder seas count as sea (said 2026-12-23).** The icy sea exploration does not need ice on the water: the colder ocean biomes in general belong to it (cold, frozen, deep cold and deep frozen ocean). Whether the icy exploration is a family of its own or a variant of `explore_sea` is still open.
* **Explorations unlock with their dimension (said 2026-12-23).** The Nether explorations unlock once the Nether is unlocked, and the End exploration once the End is.
* **End exploration (said 2026-12-23):** moving across **islands** (no gateway chain needed). On the islands are **smaller structures, essentially only modded ones**, because vanilla gives the End only one base structure, the End city (confirmed by the author: the End exploration will basically have only modded structures). **The End city itself stays a separate mission, found through clues**, not part of the exploration. Mods in the test set that bring End structures: Moog's End Structures (24, e.g. astral hideaway, ender spire, enderbloom grove), Awesome Dungeon: The End (5), Eldritch End (1) and Pact Magic's end cottage. Open: how many islands per run, what the small structures do (clue sites, small loot, small fights), and whether the void between islands needs a way to cross.

* **So the End exploration depends on End structure mods (consequence of the above).** With no vanilla structure in it, the End exploration only works if the final mod list contains End structure mods; the test set has several, but the list is provisional. Open: what the exploration does when no such mod is installed (hidden, or a plain islands run).

* **Design for one player and a fixed mod list (said 2026-12-23).** The mod is for the author alone for now. The design may assume that **every mod it needs is installed**: the End structure mods will be there, so the End exploration needs no "hide it if the mod is missing" fallback. This applies to everything that depends on the mod list; nobody else's setup has to be handled until that changes. (This closes the open question at the end of the End exploration note.)

* **Iron's Spells: the impaled icebreaker belongs to the icy exploration (said 2026-12-23).** It is a place inside that exploration (the icy sea and mountains, tier 2), not a mission of its own. This also shows how modded structures fit: a modded structure can be a **place within an exploration** (the explorations already have 2–4 points of interest, a clue site first). Not decided yet for the other eight; the **ice spider den** looks like another candidate for the icy exploration (guess from the name).

* **Iron's Spells, more roles (said 2026-12-23):** the **ancient battleground** is part of the **Nether exploration** (I read "Nettle exploration" as Nether; it lives in bastion biomes, so probably the crimson or basalt explorations, to be settled). The **ice spider den** is **its own mission**, found **through clues on the icy exploration**, not a place inside it. So far: impaled icebreaker = place in the icy exploration; ancient battleground = place in the Nether exploration; ice spider den = clue-led mission. Still undecided: catacombs, citadel (also a Nether bastion structure), evoker fort, pyromancer tower, mountain tower, mangrove hut.

* **Iron's Spells: the citadel is its own mission (said 2026-12-23),** found **through clues in the Nether** (from the Nether exploration). So far: impaled icebreaker = place in the icy exploration; ancient battleground = place in the Nether exploration; ice spider den and citadel = clue-led missions. Still undecided: catacombs, evoker fort, pyromancer tower, mountain tower, mangrove hut.

* **Iron's Spells: the catacombs are their own exploration (said 2026-12-23),** found **through clues in the Overworld**. Note the word: the author said "exploration", not "mission" (the others were "its own mission"); an exploration here would be an open-ended run with places inside it, not a single structure to clear. To confirm. Also open: which tier it belongs to, and which Overworld exploration gives the clue. Still undecided: evoker fort, pyromancer tower, mountain tower, mangrove hut.

* **A swamp exploration is needed (said 2026-12-23).** There is none today (the Overworld explorations are forest, plains, coast, snow, desert, sea, portal). It **unlocks at some point**; tier not decided. Iron's **mangrove hut** generates only in swamp biomes (checked in its biome tag), so it is the natural place inside it. Iron's **pyromancer tower** also spawns in swamps (besides hills, forests and plains).
* **Where the catacombs fit (author still thinking, 2026-12-23).** Checked in Iron's biome tag: the catacombs generate in **many** Overworld biomes (hills, taiga, jungle, forest, plains, savanna, desert, swamp, mangrove swamp, ice spikes, snowy plains, stony shore, dripstone and lush caves), so any Overworld exploration can reasonably hand out the clue. Suggestion, not a decision: the clue comes from the forest or plains exploration, which are the common biomes and come first. Other biome facts: the **evoker fort** spawns in hills, forests, deserts, plains and savanna; the **mountain tower** in mountains and snowy biomes (so it fits the icy exploration).

* **Correction: the catacombs are their own mission, not an exploration (said 2026-12-23).** The earlier "their own exploration" note was a slip. The catacombs are a **mission** found **through clues in the Overworld**, like the ice spider den and the citadel. Which Overworld exploration hands out the clue is still open (see the biome facts above). Iron's so far: impaled icebreaker = place in the icy exploration; ancient battleground = place in the Nether exploration; ice spider den, citadel, catacombs = clue-led missions. Undecided: evoker fort, pyromancer tower, mountain tower, mangrove hut.

* **Desert: tier and unlock (said 2026-12-23, tier to confirm).** The author said "move the desert to **tier one**", which contradicts the earlier "desert to tier 2" note above (and the code today, where desert is already camp tier 1). I did not change either; to confirm which is meant. New in the same message: the desert exploration is **unlocked by one of several methods**, and the **main one is talking to a villager**. The village should **show that a villager has a quest for you** (a visible marker, for example). The other unlock methods are not named. This ties into the village design (point 5 of part A): villages as places with quest-giving villagers. Not built; today the unlock of explorations is by camp tier only.

* **Swamp exploration is tier 2; desert stays tier 1 (said 2026-12-23).** "In that case also adding swamp as a tier two exploration": I read this as confirming **desert at tier 1** (which is what the code does today, so nothing changes there) and replacing the earlier "desert to tier 2" note. Tier 2 Overworld explorations are then: **sea, portal, icy (sea and mountains) and swamp**; the swamp one is **new** (Iron's mangrove hut lives there). Tier 1: forest, plains, coast, snow, desert. Open: is the swamp unlocked by camp tier alone or also by a villager quest or another method like the desert.

* **Iron's Spells: the mangrove hut is a place in the swamp exploration (said 2026-12-23).** "In the swamp we can find the mangrove hut." The words before it ("and fruits. Through the swamp") were unclear on the voice line and are **not recorded**; if something about fruit (a swamp reward or a find) was meant, it still needs to be said again. Iron's so far: impaled icebreaker = icy exploration; ancient battleground = Nether exploration; mangrove hut = swamp exploration; ice spider den, citadel, catacombs = clue-led missions. Undecided: evoker fort, pyromancer tower, mountain tower.

* **Confirmed (2026-12-23): the desert exploration is tier 1.** This settles the conflict flagged above; the code already has it at camp tier 1, so no change is needed. Its unlock by a villager quest (see the desert note) is still only a design.

* **Iron's Spells: the evoker fort is its own mission, clued in the swamp (said 2026-12-23).** A clue-led mission whose clue comes from the **swamp exploration**. Note: the fort itself does not generate in swamps (its biomes: hills, forests, deserts, plains, savanna); that is fine for a mission, since the mission builds its own arena and looks for a suitable biome there, so the clue's origin and the structure's home biome need not match. Iron's so far: icebreaker = icy exploration; battleground = Nether exploration; mangrove hut = swamp exploration; ice spider den, citadel, catacombs, evoker fort = clue-led missions. Undecided: pyromancer tower, mountain tower.

* **Iron's Spells: the last two roles (said 2026-12-23).** The **mountain tower** is a place in the **icy exploration**. The **pyromancer tower** is **its own mission** (the author corrected "exploration" to "mission"), found through the **swamp exploration** as well (so the swamp exploration hands out clues for both the evoker fort and the pyromancer tower; "also" read as: in addition to the evoker fort). **All nine Iron's structures now have a role:**

| Structure | Role | Where |
|---|---|---|
| impaled icebreaker | place in an exploration | icy |
| mountain tower | place in an exploration | icy |
| ancient battleground | place in an exploration | Nether |
| mangrove hut | place in an exploration | swamp |
| ice spider den | clue-led mission | clue from the icy exploration |
| citadel | clue-led mission | clue in the Nether |
| catacombs | clue-led mission | clue in the Overworld (which exploration: open) |
| evoker fort | clue-led mission | clue from the swamp |
| pyromancer tower | clue-led mission | clue from the swamp |

Open: how many places an exploration shows per run (2–4 today), and how the clue-led missions rank by danger tier.

---

## Part E – vanilla structures (sorting started 2026-12-23)

**Where each vanilla structure sits today** (from the mission data files; "camp tier" is when it opens; every structure is its own one-visit mission lead today, nothing is yet a place inside an exploration):

| Camp tier | Mission family (danger) | Vanilla structures |
|---|---|---|
| 1 | `village` (1) | village plains, savanna, taiga, snowy, desert |
| 1 | `mine` (1) | mineshaft, mineshaft mesa |
| 1 | `igloo` (1) | igloo |
| 1 | `witch` (1) | swamp hut |
| 1 | `outpost` (2) | pillager outpost |
| 2 | `occupied_village` (3) | the same five villages |
| 2 | `fort_outpost` (3) | pillager outpost |
| 2 | `archaeology` (2), `excavation` (3) | desert pyramid, jungle pyramid, trail ruins, mineshaft mesa |
| 2 | `lost_fleet` (2) | shipwreck, shipwreck beached |
| 2 | `sunken_archives` (3) | ocean ruin cold, warm |
| 2 | `deep_trace` (3) | mineshaft, mesa |
| 2 | `mansion` (4), `monument` (4) | woodland mansion, ocean monument |
| 2 (Nether) | `fortress` (4), `bastion` (4) | nether fortress, bastion remnant |
| 3 | `ancient_city` (4), `stronghold` (4), `end_city` (4) | ancient city, stronghold, end city |
| 3 | `wither_lab` (3) | mansion, ruined portal |
| 3 | `anomaly_*` | mixes of village, igloo, pyramid, swamp hut, mineshaft, mansion |

**Not used by any mission family today:** buried treasure, nether fossil, and the ruined portals as a mission of their own (one variant appears only inside `wither_lab`; the `explore_portal` exploration is about a portal ruin as a place, not the structure mission).

The sorting of these into *places in explorations*, *clue-led missions* and *special cases* is still to be decided with the author.

**Decisions so far for vanilla structures**
* **Buried treasure is a reward you can find inside the icy exploration (said 2026-12-23; I read "ICC" as icy, as before).** So it is a *find within an exploration*, not a mission of its own. Vanilla buried treasure generates on **beaches**, so for it to appear the icy exploration's biomes need the **snowy beach** (and its shore) as well as cold seas and peaks. Not built.
* **Buried treasure map (said 2026-12-23, cut off):** if a map is generated for the buried treasure, it should be **found within the same (icy) exploration**, and explorations should have **fairly large zones**. The sentence broke off after "so"; the rest is missing.
* **Ancient city (said 2026-12-23):** its own **mission**, found **through clues once at tier 3**. The author is not sure whether an exploration comes before it. (Today `ancient_city_hint`, a tier 2 exploration in forest terrain, plays that part; whether it stays is open.)
* **Bastion remnant:** its own **mission**, found **through clues in the Nether**.
* **Nether fortress** and **end city:** each is a **mission** (how they are found is not said; the end city is clue-led, as recorded earlier).
* **Desert pyramid:** a **place found in the desert exploration**. Its **loot should be nerfed a little**. For that the author asks whether a mod like **LootJS** is needed or we can do it ourselves. **Findings (checked in the repo and the test mod set):** LootJS is not in the test set and would also need KubeJS and script files. The mod **already uses a Forge global loot modifier** (`PiglinBarter`, `data/forge/loot_modifiers`), and a data pack can also simply **override a loot table** (for the desert pyramid, `chests/desert_pyramid`). So we can do it ourselves without another mod; I would override the table (simple, visible, easy to tune) and use a loot modifier only where several structures need the same change. A mod in the test set, Loot Integrations, adds modded items into structure loot, so it must be checked when the nerf is made.
* **Igloo:** a **place found in the ice** (the icy or snow exploration).
* **Jungle pyramid:** the author's sentence broke off at "The Jungle Pyramid,"; **not decided**.
* **Woodland mansion (said 2026-12-23):** its own **mission**, **unlocked through an outpost** (the pillager outpost leads to it, which fits the illager family: an outpost mission gives the clue). Today the mansion is a tier 2 mission (danger 4) and an outpost is a separate lead; the link outpost → mansion is new. Not built.
* **Mineshaft and mineshaft mesa (said 2026-12-23):** both are **found inside the explorations** ("expeditions" read as explorations), not missions of their own. The **mesa mineshaft** fits the **desert exploration** (it includes badlands, where mesa mineshafts generate); the ordinary **mineshaft** can appear in the overworld explorations (forest, plains and others; which ones is open). This would replace the `mine` mission (tier 1) and `deep_trace` (tier 2), which are mineshaft missions today; whether those two go away or stay is open. Not built.
* **Ocean monument (said 2026-12-23):** its own **mission** (it is one today, tier 2 with danger 4). How it is found (which clue, from which exploration) is not said yet.
* **Nether fossil (said 2026-12-23):** found **on an exploration** (a place inside a Nether exploration; which one is open: the basalt and soul explorations are the likely fit, I guess). Not a mission of its own.
* **Ocean ruins (said 2026-12-23):** found **on an exploration** (cold and warm ocean ruins, a place inside the sea exploration or the icy one for the cold ruin). This replaces the `sunken_archives` mission (tier 2, danger 3), which is an ocean ruin mission today; whether it stays is open.
* **Ruined portals (said 2026-12-23):** found **on explorations**; their **loot is to be nerfed a little** (same override or loot-modifier approach as the desert pyramid).
* **Shipwrecks (said 2026-12-23):** found **on explorations**; the author said "all RC expeditions", where "RC" was unclear on the voice line (read as the sea and coast ones; to confirm).
* **Stronghold:** a **mission**.
* **Swamp hut:** found **on an exploration** (the swamp one, the obvious fit). The `witch` mission (tier 1) is a swamp hut mission today.
* **Trail ruins:** found **on explorations** (which ones is open; trail ruins generate in taiga, snowy taiga, old growth and jungle biomes, so the forest exploration is the likely fit).

### Vanilla sorting, summary (2026-12-23, first pass)
| Role | Structures |
|---|---|
| **Missions** (clue-led) | ancient city (tier 3), woodland mansion (clue through an outpost), ocean monument, stronghold, nether fortress, bastion remnant (clue in the Nether), end city, **pillager outpost** (already designed, see below) |
| **Places inside explorations** | jungle pyramid (in the swamp exploration, see below), desert pyramid (loot nerfed), igloo, mineshaft, mineshaft mesa, buried treasure (icy), nether fossil, ocean ruins, ruined portals (loot nerfed), shipwrecks, swamp hut, trail ruins |
| **Not decided yet** | **villages** (special: found by clues, persistent, can be lost; see the village decision above) |

Consequences to settle when building: the families that become places (`mine`, `deep_trace`, `witch`, `igloo`, `lost_fleet`, `sunken_archives`, `archaeology`, `excavation`) are one-visit missions today and would turn into places inside explorations, which is a larger change than a data edit; and explorations need the matching biomes (for example snowy beach for the buried treasure, jungle for the jungle pyramid if it becomes a place).

* **Correction: the pillager outpost is already designed and stays a mission (author, 2026-12-23).** It was one of the places that were properly designed earlier: Part A point 4 (objectives, patrols, formations, stealth) and the status row 4 in Part B (built: free the prisoners, the top chest as the required job; hunt, defend and evidence also exist in the data). In the code it is the `outpost` family (tier 1, danger 2, variants *Nachschublager*, *Gefängnis*, *Kommandoposten*) and `fort_outpost` (tier 2, danger 3). Its chain to the **woodland mansion already exists** (finishing an outpost always gives the mansion's clue; also a village clue), which is exactly the link said above, so that link is **not new**. My earlier "undecided" entry for the outpost was wrong, and the line above that called the outpost → mansion link new is corrected here.
* **Outpost tiers and the mansion link (author, 2026-12-23): the mansion clue should depend on the outpost's tier, not always be given.** What the data says today: the tier 1 `outpost` (danger 2) gives the mansion's clue with **100 %** (plus a village clue with 40 %); the tier 2 `fort_outpost` (danger 3) gives it with **70 %**. So "always" was only true for the first one, and my earlier "always" was too broad. How the chance (or the knowledge it gives) should rise or fall with the outpost's tier is open. **Where the outpost is in this document:** design in Part A point 4, status in Part B row 4, tiers in the Part E table above (outpost = camp tier 1, danger 2; fort_outpost = camp tier 2, danger 3). **Stealth:** designed in Part A point 4 and in the systems list (detection, suspicion, investigation, patrols) and marked **"Not built"** in Part B; there is no stealth code in the mod yet.
* **Outposts form a ladder toward the mansion (author, 2026-12-23): higher-tier outposts give the mansion clue MORE reliably.** The most basic outpost **cannot give a mansion clue at all**, but has a **decent chance of giving a clue to a more dangerous outpost**; the mansion's clue then comes from the stronger ones. This is the **opposite of the data today** (tier 1 `outpost` = mansion clue 100 %, tier 2 `fort_outpost` = 70 %), so the numbers would flip and the tier 1 outpost would point at `fort_outpost` instead. With only two outposts the ladder has two rungs (basic → fort → mansion); whether it needs a third, more dangerous outpost is open. This is the same idea as the clue ladder of the design (the knowledge grows with what you find). Not built.

* **Jungle pyramid: a place in the swamp exploration (said 2026-12-23).** The author first thought of a jungle exploration but was worried about **too many explorations**, so **jungle goes into the swamp exploration**, which then covers the overgrown biomes together: swamp, mangrove swamp and **jungle** (bamboo jungle and sparse jungle presumably too; to settle). That makes the jungle pyramid a place found there, next to the Iron's mangrove hut. The swamp exploration is still new and not built; its biome list must include jungle. **This finishes the first pass over the vanilla structures** except the villages, which keep their own rules.
* **More than two outpost tiers (author, 2026-12-23).** The ladder needs **more than two** outpost tiers (today there are two: `outpost` and `fort_outpost`). The **first** (basic) outpost cannot give a mansion clue; **from the second tier onwards** an outpost has a **chance of giving the mansion clue**, and the chance **rises with the tier** (as said before: higher tiers give it more reliably). Each tier also keeps a chance of pointing to the next, more dangerous outpost. How many tiers (three or four?) and the exact chances are open. All tiers use the same vanilla structure (there is only one pillager outpost), so they differ by garrison, formations, objectives, stealth difficulty and loot, not by the building. Not built.
* **The outpost's tier changes how dangerous the mansion is (author, 2026-12-23).** Which outpost tier gave the clue sets the danger of the mansion you then find. The direction was not said; my reading is that a **higher-tier outpost leads to a more dangerous mansion** (to confirm). Today the mansion is a fixed **danger 4**, so this needs a **range of mansion danger levels** (variants or a scaling threat plan). This also means the clue carries *which* mansion you get, not just that it exists, which fits the clue ladder (the clue tells you the danger). Not built.
* **Four outpost tiers (author, 2026-12-23).** "I think four are good": the outpost ladder has **four tiers** (two exist today: `outpost`, `fort_outpost`). With the earlier rules: tier 1 cannot give a mansion clue; tiers 2 to 4 can, with a chance that rises; each tier can point to the next. Whether a higher-tier outpost leads to a **more dangerous mansion** was asked in the same breath and is **still unconfirmed** (the answer only named the number). The four danger levels line up with the 1–4 danger tiers used elsewhere (to confirm: does outpost tier = danger tier?). Not built.

### Camp tier, danger and gating (discussed 2026-12-23)
* **Two separate numbers today (checked in the data):** the **camp tier** (five levels) decides *when a mission family opens* (`minCampTier` is a field of each family file); the **danger level** (1–4, bosses 5) says *how hard a place is*. They rise roughly together but are not the same: the tier 1 outpost is danger 2; the mansion opens at camp tier 2 and is danger 4.
* **Whether to keep camp-tier gates was asked (said 2026-12-23).** Pros of dropping them: freedom, clues pace the player. Cons: a danger 4 place far too early, and less control over progression and loot. A middle route was offered: camp tier as a soft warning, clues as the real gate.
* **Decision (author, 2026-12-23): there should still be gates and a difference between tiers, but they apply to whole mission families** (explorations, outposts and so on), **not to each mission one by one and never in the middle of a mission.** (The author's own wording was partly unclear; this is my reading, agreed with the voice assistant's restatement.) What this means: the camp tier opens a **family**; **inside a family** the individual levels (such as the four outpost tiers, or the mansion's danger) are reached through **clues and the ladder**, not by a camp-tier check on each. Note that `minCampTier` is already per family, so the gate itself is not a change; what is new is that the levels *within* a family (outpost 1–4) are not gated one by one by camp tier. Open: whether the camp tier should still **limit how high a ladder can climb** (for example no tier 4 outpost before camp tier 4), and how camp tier and danger should relate in general.
* **Camp tier still caps how high a ladder can climb (author, 2026-12-23).** Answer to the open question above: **yes**. Inside a family the levels are reached through clues, but the **camp tier sets the highest level that can turn up** (for example no tier 4 outpost before the camp is far enough). How the cap maps camp tier to ladder level is not decided. (A separate, speculative idea about tiered explorations unlocking camp tiers is **not** part of this design; it is in `IDEAS.md`.)

### Loose ends settled or raised (2026-12-23)
* **Shipwrecks are found on the sea and coast explorations (confirmed by the author).**
* **The catacombs' clue comes from the swamp exploration (author),** the "overgrown" family (swamp, mangrove swamp, jungle). So the swamp exploration now hands out the clues for the **evoker fort, the pyromancer tower and the catacombs**, and holds the mangrove hut and the jungle pyramid as places.
* **Question raised: why is there a "danger" rating at all? (author, 2026-12-23, left open).** The author does not see the point of it. What it does today: each family has a danger (1–4, bosses 5) that scales its threats and is the number shown to the player. The earlier decision about **two related ratings** (danger and coordination, within one step of each other) and the clue ladder ("a clue tells you how dangerous it is") both rest on it. Options if it goes: judge a place by what it is and by the camp's strength, or fold danger into the clue's knowledge. To discuss; nothing changed.
* **Harder explorations for later tiers: deferred (author, 2026-12-23): "we are just not going to care about that right now".** (Closes that open question for now; it is not decided, only postponed.)
* **Loot nerf: what LootJS would allow compared with doing it ourselves (researched 2026-12-23).** LootJS (AlmostReliable, 1.20.1 Forge, latest I found 2.13.x) is a **KubeJS add-on**: it needs KubeJS and script files in the pack's `kubejs/server_scripts`. It lets a script pick loot tables by id or regex, put conditions on them, and then add, remove or replace entries, also by item tag or mod id (`LootEntry.of("#tag")` / `("@modid")`), with an option to log every change. It sits on top of Forge's global loot modifiers. **It cannot do anything that the game's own mechanisms cannot:** a data pack can replace a loot table outright, and a Forge global loot modifier (which this mod already registers, for the piglin barter) can filter and change any table in Java or data. What LootJS gives is **convenience**: change many tables at once with a regex, filter by tag or mod, no recompiling, quick tuning. I could **not confirm** from the search whether it can condition on the structure or biome a chest sits in (the pages I could reach did not say). **Suggestion:** do it ourselves with one data-driven global loot modifier in the mod (a list of tables with a multiplier or an item filter), so there is no extra mod, no scripts outside the repository, and it behaves the same for you in every setup; use data pack overrides for single tables. Loot Integrations in the test set adds modded items to structure loot, which a loot modifier would also catch. Sources: [LootJS on Modrinth](https://modrinth.com/mod/lootjs), [LootJS Forge repository](https://github.com/AlmostReliable/lootjs-forge).
* **Loot nerf: we do it ourselves (author, 2026-12-23).** Agreed: no LootJS; one **data-driven loot modifier in the mod** (plus data pack overrides for single tables) for the desert pyramid and the ruined portals. Not built; amounts are not decided.

---

## The exploration list (author, 2026-12-23) – replaces all earlier exploration lists in this document

The author found the earlier lists had **too many** explorations and gave this one. About **six** in total:

| # | Exploration | Biomes | Unlock |
|---|---|---|---|
| T1-1 | **Mild** (forest, taiga, plains, "every other mild grassy biome") | the gentle, green biomes | from the start (the peaceful starter area) |
| T1-2 | **Dead** (desert, badlands, "every other sort of dead biome") | desert, badlands and similar | **by talking to a villager** (a village shows that a villager has a quest) |
| T2-1 | **Sea and ice, together** | seas (including cold seas) and icy terrain | camp tier 2 |
| T2-2 | **Swamp** (overgrown) | swamp, mangrove swamp, jungle | camp tier 2 |
| N | **Nether**, its own | the Nether | when the Nether is unlocked (tier 2 or 3) |
| E | **End**, its own | the End islands | when the End is unlocked |

* **The portal exploration is dropped.** "What does portal even mean? We don't need that." How the camp gets the **portal component** (which gates the Nether today) is to be worked out **later, through the other explorations**.
* **My reading of what this does to the existing families** (to confirm): `explore_forest` + `explore_plains` become T1-1; `explore_desert` becomes T1-2 (badlands already included); `explore_sea` + `explore_coast` + `explore_snow` become T2-1 (coast with the sea, snow with the ice; the mountains of the icy plan go with the ice); swamp is new; the three Nether explorations (crimson, basalt, soul) become **one** Nether exploration, because six only works with one each; the End is new. Mild coast beaches could also belong to T1-1: not said.
* **Not discussed, still existing as "explore" families in the data:** `border_patrol`, `convoy`, `ancient_city_hint` and `anomaly_widerspruch`. They are tier 2 or 3 families of kind explore (not the open regions above); whether they stay is open.
* **How the structures from the earlier notes land in this list** (only where the structure's earlier home no longer exists): the places listed for the *icy* exploration (impaled icebreaker, mountain tower, buried treasure, igloo) now sit in **T2-1**; the *sea* and *coast* places (shipwrecks, ocean ruins) also in T2-1; the *desert* places (desert pyramid, mesa mineshaft) in T1-2; the *swamp* places (mangrove hut, jungle pyramid, swamp hut) and the clues for the evoker fort, pyromancer tower and catacombs in T2-2; the *Nether* places (ancient battleground; fossil open) in N; ruined portals (they were tied to the portal exploration) have **no home now** and need one (T1-1 is the obvious fit). Trail ruins, ordinary mineshafts: still open.

* **Confirmed (author, 2026-12-23): the Nether is ONE exploration.** The three Nether explorations (crimson, basalt, soul) merge into one ("I don't know why it ever would have been three"; the voice line read "free", taken as "three"). The six-exploration list above stands as written.

### The base mod list (author, 2026-12-25)
The author gave the **base mod list** (about 95 entries, DeutschQuest 8.5.4 in it; it differs from an earlier list only by Caelus API, Patchouli and Pehkui, which were removed). It is the **base for the demo**: the mods in it are to be **sorted first** (their structures placed in explorations or as missions), and **more mods will be added later**, including for the Nether and the End. Structure mods in the base today: **AdoraBuild: Structures** (about 100 village-style houses), **Iron's Spells 'n Spellbooks** (9, sorted above) and **Mowzie's Mobs** (4: frostmaw spawn, monastery, umvuthana grove, wrought chamber; **not sorted yet**). No minimap, map or waystone mods (as decided). Library leftovers worth a later check (nothing I could verify needs them): CoroUtil, MezzConfig, Configured; Fast Paintings only speeds up vanilla paintings.

#### What the base structure mods really contain (checked in the jars, 2026-12-25)
* **Correction:** AdoraBuild is **not only houses**. Its 101 structures sit in seven structure sets, **including Nether and End sets**, so the base does have Nether and End structures. Earlier statements here and in chat that the base had "no End structure mod" and "almost nothing for the Nether" were wrong.
* **AdoraBuild by set** (spacing in chunks): *overworld* (45 structures, spacing 24: small and medium houses per wood type: oak, birch, spruce, dark oak, acacia, cherry, mangrove, jungle, bamboo, frozen, sand, red sand; mountain mine x2, tree house, huts); *rare overworld* (10, spacing 36: trees, mushroom, acacia well, sand pyramid, sand castles, sand underground castle, red sand temple); *epic overworld* (4, spacing 96: library large/small, prison large/small); *floating* (6, spacing 72: ships and rafts); *ocean* (5, spacing 36: ocean bubble, ocean temples); *Nether* (15, spacing 18: basalt chambers, blackstone bastions, blackstone temple, crimson and warped houses, nether fortress large x2/medium, nether fossil, nether portal small, nether temple); *End* (15, spacing 36: end gateway large/small, ancient palace x2, end bubbles, end temples, end houses, end ship).
* **Mowzie's Mobs, the four structures** (all in every Overworld biome by default, narrowed by its own config; the first three keep 10 chunks away from villages or pillager outposts): **wrought chamber** (Ferrous Wroughtnaut, spacing 15, the most common), **frostmaw spawn** (Frostmaw), **umvuthana grove** (Umvuthana tribe, chest), **monastery** (Sculptor, gong, bluffs, bookshelves, chests). All four are **boss-style**: one named creature or tribe, not a loot house.
* **Proposal, not confirmed by the author:** AdoraBuild's houses, huts, trees, wells, castles by biome become **places inside the matching exploration** (wood type decides which: oak, birch, spruce, dark oak in mild; sand, red sand, acacia in dead; frozen, ships, ocean in sea and ice; mangrove, jungle, bamboo in swamp), with small rewards. The **libraries and prisons** (epic, rare) are better as **clue-led missions** than as places. Its **Nether set** becomes the places of the Nether exploration and its **End set** the places of the End exploration, which also answers "the End has essentially only modded structures" for the demo. **Decided by the author (2026-12-25, the voice line said "Mousy's mobs"): all four Mowzie's Mobs structures (wrought chamber, frostmaw spawn, umvuthana grove, monastery) can be their own missions.** My suggestion for how they are found, not confirmed: through clues from an exploration whose biomes fit (frostmaw: the ice side of T2-1; umvuthana grove: swamp or mild; wrought chamber and monastery open); tiers open.
* **Curse Spells** (iriri; adds the Curse school and the Cursed Eye spell to Iron's Spells; the author named it as a base mod with **three structures**). Read from the **1.21.1 build** (`cursespells-1.21.1-1.0.0.jar`, the only one available; the author's 1.20.1 build is "1.20.1-1.0.0" and may differ): **altar of remnants** (island structure in the End highlands and midlands, spacing 95; a chest), **heretic temple** (a jigsaw temple in **dark forest, swamp and mangrove swamp**, spacing 85; chest and barrel loot), **throne of the transcendent** (a large End island, radius 62, in all End biomes, spacing 160, 8 chunks away from End cities; its own loot table). Besides the structures it adds a **"remnant" monster** that spawns in the stronghold, Iron's catacombs and citadel, and in its own structures, and **worshippers** that spawn in dark forest. **Decided by the author (2026-12-25):** the **altar of remnants** is found **in the End exploration** (a place there); the **throne of the transcendent** is **its own mission**; the **heretic temple** is **its own mission**, too. How each mission is found (clues, from which exploration; the temple generates in dark forest, swamp and mangrove swamp, which suggests clues from the swamp exploration) and its tier are open.

#### How the other base mods fit (author's answers, 2026-12-25)
* **Relics, Artifacts, More Relics and RAR-Compat:** their items should come **only as mission loot and rewards** ("that'd make sense"). Open: how to enforce it (their own world-generated chests, mob drops, crafting and trades; the loot-modifier mechanism of `docs/LOOT.md` can remove or add items to loot tables, crafting and trades need other means) and which missions give which items.
* **Create and Supplementaries stay** (author: "it's fair to let them stay, many players are used to them, and many mods require them anyways"). Neither has a role in the design; they are ordinary mods in the pack.
* **Backpacks (Sophisticated Backpacks) and shulker boxes are allowed on expeditions (author, 2026-12-25), but "any loot inside them counts against the total allowed slots, so they're more for carrying more out than in".** My reading, to confirm: the **slot limit of the loadout or of what you may carry** also counts what is inside a backpack or box, so they do not let you bring in more than the limit; they only help carry **more loot out**. Open: what the total is (the loadout size today, or a separate loot limit), whether the contents are lost on death like the rest (the earlier suggestion), and how the count is done in code.
* **Iron's Spells (author, 2026-12-25):** spells **can be cast in the camp** ("no reason why you couldn't"). Spells, scrolls and books are **not tied to the enchantment research for now** ("let's not tie it to the research yet"); this may come back later.
* **German:** the author wants German for every string the included mods lack (measured: about 1,150 strings in the base mods that matter, about 540 of them Iron's Spells; the translations live in `src/main/resources/assets/<mod>/lang/de_de.json`).
