# Audit of 8.1.0: what does not feel right, what is missing

**How this was made.** By reading the code and data, by the in-game self-test (166 checks) and by screenshots from a headless client. **Nobody has played a full campaign**, neither I nor (as far as the
docs say) anyone else: the docs repeat "not verified: a human playing an expedition" in every release since 4.5. So the items marked *code* below are facts, and the items marked *feel* are
judgements from reading how the game is built; they need a playthrough to confirm.

## A. Defects and contradictions (code)

> **Update, 8.2.0:** A1 (Wissen) is resolved: Wissen is gone, and the library workshop now shortens research instead (C2 is moot). A3 is fixed for Wissen and the German study text. The rest still stands.

1. **Wissen is a currency that buys nothing.** Expeditions pay it (`Missions`, `Campaign`, workshops raise it), the camp menus show it, but no code ever subtracts it or requires a minimum
   (`RogueUi.wissenCost` returns 0; a search for `wissen -=` and `wissen >=` finds nothing). Since 8.0.0 removed the German points it is only a score. Either it gets a use (see C) or it goes.
2. **Camp tiers 4 and 5 cannot be reached outside test mode.** `RogueUi.openUpgrade` stops at tier 3 ("the vanilla campaign ends at tier 3"). Everything attached to them is therefore dead content for a
   real player: the second and third wolf, 27 and 36 equipment slots, the wireless terminals, gold and diamond barrels, stack upgrades ×8 and ×16, the dark wall, the soul lanterns.
3. **The docs contradict the code.** `ROGUELITE.md` still lists Wissen costs (40, 120, 300, 600) and building land for tiers 4 and 5 as if they were reachable; `CAMPAIGN.md` still says "German
   study of a file at the research lectern" and "free-text research is judged by the keyword check". Both were true once.
4. **Dead data.** `enchants.tsv` still has a `keywords` column that nothing reads (it fed the removed German answer judge); `Migration.retireQuestBook` and the `dq_punish` sweep serve worlds from before
   7.0.0 only; `Enchants.Info.keywords` is carried around for nothing.
5. **The welcome menu is a wall of text.** Five paragraphs naming five places, and none of them says what to do first. (The first step is the cartography table in the big northern house.)
6. **Plaza, paths and wall are laid again at every camp tier** (`buildTier`). Since 8.1.0 players may build in the core, so anything they put on the plaza or the paths is replaced at the next tier.
   A new camp layout version still clears the whole core. Both are noted in the docs, but a player will meet them as a surprise.
7. **One camp per world.** Tier, hall, residents and campaign flags are world-wide (`RogueData`/`CampaignState`); only coins, loadout, Wissen and research are per player. On a server two players share
   one progression and one hall. That may be intended, but nothing says so.

## B. What probably feels bad (feel)

1. **Nobody knows if a mission is winnable.** Every guard, wild group and ability in `threats.json` is "a first guess" by the release notes. A structure with three guards and a summoner can be either
   trivial or lethal, and death costs everything carried plus a recovery run. If the numbers are wrong, the game is either dull or punishing, and there is no feedback loop (no log of how a run ended
   by structure, no balance numbers). **This is the biggest risk in the project.**
2. **Danger without a reason to take it.** The reward profile of a job is by family, not by how hard the run was; `Rewards.java` says so on purpose. A player can pick the same pay for an easy and a hard
   structure and will take the easy one. Nothing on the board tells them which is which beyond the danger tier.
3. **The camp is a menu hub with no life.** It is always day, always safe, you are always full and unhurt, nothing spawns, nothing grows, the only living things are the trader and the wolves. That is deliberate
   and it reads clean, but between expeditions there is nothing to do except open screens. The new building rights help; nothing yet gives the camp a reason to be built (see C).
4. **Loot has one destination.** Everything found goes into barrels, is sold for coins, or is used for the tier gate. Coins buy barrels, stacks, wolves and workshops, all of them capacity rather than
   power. After tier 3 there is no way to get stronger except finding better gear on expeditions, which then risks being lost.
5. **The arc ends at tier 3.** Dragon down, "vanilla complete", an empty campfire menu. There is no second loop (harder versions of the same jobs, a seed or ascension counter, a score, a leaderboard
   of runs) to play for after that.
6. **Repetition.** 33 structures, but only a handful of objective types (open containers, kill a target, rescue a captive, recover items, defend something). The expeditions look different and are
   played the same: land, walk, open, walk back, hold the extraction channel.
7. **Research is a long waiting list.** It needs an enchanted sample brought home, then levels, minutes and lapis. For the common enchantments it is a chore; for the rare ones a good goal. There is no
   "wow" at the end: researching only turns glyphs into words.
8. **The bestiary is passive.** It fills while you play; it gives nothing, not even a stat to look forward to.
9. **Onboarding by panels.** Every system explains itself in a screen; there is no way to look a rule up again, no short list of "what can I do now" (a goal tracker), and the journal at the lectern is
   the only trace of where you are in the campaign.

## C. What is missing (proposals, in the order I would do them)

1. **A real balance pass with real runs.** Add a one-line log per finished run (structure, danger, camp tier, time, how it ended, what was carried) to a file; play ten runs; fix `threats.json` from the log.
   Everything else depends on this.
2. ~~**Give Wissen a job** (or delete it)~~ *(done in 8.2.0: deleted)*: e.g. a research slot, unlocking harder variants of a job ("Stufe II" of a structure with better pay), or the price of reading a dossier. Without a use it is noise.
3. **Pay for risk.** Scale the reward with the danger actually faced (intel level 3 already ×1.5; add "no deaths of companions", "no detours", a time bonus) and tell the player before they go.
4. **Open tiers 4 and 5**, or fold their goods into tiers 2 and 3. Tier 4 could simply be "after the Dragon", asking for materials only; it unlocks the second and third wolf and the big hall.
5. **A goal line** on the screen (the next step of the campaign in one sentence; K or the lectern shows the long version), and a welcome menu that ends with "Geh zum Kartentisch und nimm den ersten Auftrag an".
6. **Make the camp worth building**: a comfort score (beds, lamps, chests, crops, decorations the player places) that grants a small, visible bonus (more coins from sales, a free meal buff before an expedition).
   It is also the only thing that makes the new building rights matter.
7. **Variety in objectives**: timed defence, escort between two structures, a boss that appears only after something is taken, a chest that needs a key found elsewhere on the site.
8. **An endgame loop**: after `vanilla_complete`, jobs repeat with a "Schwere" counter (more guards, better pay) and the camp keeps a hall of records.
9. **Clean-up**: remove the `keywords` column and the leftover migrations, correct `ROGUELITE.md` and `CAMPAIGN.md`, split `Missions.java` (1,500 lines) and `Camp.java` (950).

## D. Things that are fine

* The loop is clear on paper: camp, loadout, job, extract, hall, coins, growth. No question ever interrupts the player.
* The camp, the storage hall and the shop are verified in a real client and by a 166-check self-test; the tests run in a few seconds.
* The structure guard, the memory report and the optimisation check are useful for a 150-mod pack and independent of the game's design.
* All text is German in one place (lang files and panels), so the pack language is easy to keep.
