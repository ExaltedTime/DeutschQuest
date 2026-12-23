# Campaign (tiers 1–3, version 6.0.0)

> A later design discussion (persistent villages, stealth, coordination, modded structures, forest start) is in [MISSION_DESIGN.md](MISSION_DESIGN.md), with a status table against the mod.

The lead system replaces the random offer board. Design source: the design document "DeutschQuest Design and Tier 1" (scope: tier 1 content; the architecture is built for nine tiers, the vanilla campaign plays tiers 1–3).

## Model (`dev.deutschquest.campaign`, pure Java, unit-tested)
* **Family** (data: `data/deutschquest/missions/*.json`): structure or exploration, variants with weights, required/optional objectives (`type:key:count`), grants (`contact`, `security`, `blueprint`, `blueprint_if_missing`), unlocks of further leads, reward profile (`rewards.json`).
* **Lead**: a family + variant + seed; abort keeps it and reseeds; success and death consume it. Intel mask bits (structure, threats, hazards, loot, risk) only change what the briefing shows.
* **LeadGraph**: never leaves the player without a lead, and always keeps a route to every missing flag that gates tier 2 (`ensureProgress`; tested with 300 random playthroughs).
* **CampaignState** (schema 1, saved in `RogueData` under `campaign`): flags, facts, clues (unconfirmed / probable / confirmed), leads, history, residents, facilities, recoveries.

## Runtime (`dev.deutschquest.rogue`)
* `Campaign` – start/succeed/abort/die. `Objectives` – placed chests, captives (follow and are escorted), hunt targets, lecterns, barrels/cobwebs, defend-the-cauldron, evidence items (tagged, must reach the extraction stone). Extraction takes a short channel that breaks on movement or damage.
* `Regions` – exploration regions (2–4 points of interest, clue site first). Several structures per run are supported (`Threats` plans and `ArenaGenerator` take a list).
* `Recoveries` – death escrow: everything carried goes into a record; a recovery lead sends the player back to chests and guards that hold the items, scaled by earlier failures and camp tier. Items are credited only for what is owed.
* `Gate` – camp tier 2 asks for 32 iron ingots, 64 logs (or 256 planks), 16 cobblestone/stone bricks, contact, security and the physical settlement blueprint (used up). Later tiers still ask for materials only. No tier asks for German.
* `CampaignUi` – the mission map at the cartography table, lead detail, journal (what is missing, residents, clues), evaluating a file at the research lectern (levels buy intel).

## Rules that hold
* German never changes mission difficulty; it reveals information. Skipping it costs information only.
* The Händler and the Tierpfleger must be found on expeditions (rescued captives become residents); test mode has both.
* Dying in a lead run: carried items go to escrow; a failed recovery run keeps its lead and the loss only grows.

## Workshops (`Facilities`, 5.1.0)
Smithy, alchemy lab and enchanting library, two levels each, bought in the research lectern's "Werkstätten" card. Need the resident (smith/alchemist/scholar), camp tier 2 (level 1) or 3 (level 2) and hall material. Plain huts at fixed plots, restored after a camp rebuild.

## Not built yet
Housing and the dimension station (later tiers). Tiers 2–9 content. 

## Tiers 2 and 3 (6.0.0; design source: "DeutschQuest Tiers 2 and 3")
* **Families** (all data, `data/deutschquest/missions/`): Tier 2 Overworld – `border_patrol`, `convoy`, `occupied_village`, `fort_outpost`, `mansion`, `archaeology`, `excavation`, `deep_trace`, `explore_sea`, `sunken_archives`, `lost_fleet`, `monument`, `explore_portal`; Nether – `explore_nether_crimson/basalt/soul`, `fortress`, `bastion`; Tier 3 – `ancient_city`, `stronghold`, `end_city`, `dragon` (boss), optional `wither_lab` and `wither` (boss), three curated anomalies (`anomaly_village`, `anomaly_echo`, `anomaly_stille`). New in the data format: `requires` (flags a lead's family needs, e.g. `nether_room`), `kind: boss` (a dedicated arena), per-variant `scale` (enemy count), and the grant `major` (counts as one major operation for the second gate).
* **LeadGraph** is generalised to three stages (`criticalFor(tier)`): tier 1 (contact, security, blueprint), tier 2 (portal component, first Nether extraction, survey core, two different major operations), tier 3 (portal access, Dragon, patterns of all three realms). Every missing flag always has a lead that can give it (`CampaignT23Test` plays 200 random campaigns through to `vanilla_complete`, including aborts and deaths).
* **Camp tier 3 gate** (`Gate`): 48 iron, 24 gold, 32 stone bricks, 8 obsidian, the Nether room, a first Nether extraction, the survey core and two different major operations. Tier 4 and 5 are not offered outside test mode: the vanilla campaign ends at tier 3 with `vanilla_complete` (Dragon down and the three-realm dossier assembled), and the journal shows the concluding report.
* **Dimension station** (`Facilities.DIMENSION`): level 1 is the Nether room (needs the portal component flag), level 2 the End room (needs portal access and 12 Eyes of Ender). Nether and End families wait for them on the map. A **Forschungsinstitut** (tier 3, opens the journal) and the three workshops from 5.1.0 (costs now follow the document).
* **Boss arenas** (`Boss`): the Dragon fights on a vanilla-style island at the world origin (the dragon's flight path circles the origin) with ten obsidian pillars, healing crystals and three cages; the Wither on a wide blackstone platform in the Nether arena. Extraction is on the platform's edge. Killing the Dragon leaves the egg on a plinth; the flag is granted only after extraction. A death on a boss lead creates a recovery lead with the lost items in chests on the platform (no second boss kill is needed).
* **Anomalies** are rare, curated unlocks (8–10 % from archaeology, occupied villages and the mansion), never a global effect.

## Deviations from the document (decisions to review)
* No per-facility blueprint IDs: a facility needs its resident (rescued on an expedition), camp tier, the flag it names and material. The document's "found blueprint alone does not construct" holds (a found resident does not either).
* The survey core is a flag granted by any variant of a major operation (not a physical item), so several routes reach it.
* Alchemy lab level 1 needs no blaze rod (it is built before the Nether is reachable); level 2 does.
* Not built: the neutral piglin trader (the bastion's caravan variant only has fewer guards), "mission-local faction ids", persistent named officer, Marktplatz stalls and Wohnraum, multi-document German comparison (C1) at the research lectern, `end ship`/`elevated cache` specifics of End cities (generic objectives), anomaly variants beyond three.
* Nothing was run in the game: boss arenas, Nether regions, ocean lands, objective placement in the Nether/End, resume after a quit, and all new panels are untested in play. The vanilla `EnderDragon` is used without the End dimension's fight manager (`dragonFight` is null in an arena); its flight and death are expected to work but are unverified.
