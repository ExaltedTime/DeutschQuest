# Campaign (Tier 1 slice, version 5.0.0)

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
* `Gate` – camp tier 2 asks for 32 iron ingots, 64 logs (or 256 planks), 16 cobblestone/stone bricks, contact, security and the physical settlement blueprint (used up). Later tiers still ask for materials only. No tier asks for Wissen or German.
* `CampaignUi` – the mission map at the cartography table, lead detail, journal (what is missing, residents, clues), German study of a file at the research lectern.

## Rules that hold
* German never changes mission difficulty; it reveals information (plus a little Wissen). Skipping it costs information only.
* The Händler and the Tierpfleger must be found on expeditions (rescued captives become residents); test mode has both.
* Dying in a lead run: carried items go to escrow; a failed recovery run keeps its lead and the loss only grows.

## Workshops (`Facilities`, 5.1.0)
Smithy, alchemy lab and enchanting library, two levels each, bought in the research lectern's "Werkstätten" card. Need the resident (smith/alchemist/scholar), camp tier 2 (level 1) or 3 (level 2) and hall material. Plain huts at fixed plots, restored after a camp rebuild.

## Not built yet
Housing and the dimension station (later tiers). Tiers 2–9 content. LLM grading of free-text research is the existing gateway; the offline fallback is the authored answers.
