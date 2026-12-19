# DeutschQuest: every feature, and an ideal playthrough

**This is the living description of the mod.** It says what exists and how a player meets it. It is kept up to date with every release (rules in the last section). If this file and the code disagree, the code is right and this file has a bug: fix it.

*Describes version **8.2.1** (the optional Folder Images mod 1.0.0). Last checked against the code: 2026-12-19.*

**Status marks** (honest about what was actually checked):

| Mark | Meaning |
| --- | --- |
| ✔ | Checked by the in-game self-test or seen in a screenshot from a real client |
| ◐ | Built and partly checked (a part is only covered by unit tests or by reading the code) |
| ○ | Built, never checked in a running game |

Nobody has played a full campaign from the first login to the Dragon. Everything marked ✔ was checked in short, scripted runs, not by playing.

---

## 1. The mod in one paragraph

You live in a **camp**, a dimension of your own that grows in tiers. From the camp you go on **expeditions** into the 33 structures of vanilla Minecraft; each one is generated fresh in an **arena dimension**, fenced by a world border. You carry only your **loadout**; loot is safe only when you **extract** at the Rückholstein; if you die you lose what you carried and get a **recovery job**. A **campaign** of leads decides which structures are on offer and unlocks camp tiers 1 to 3 (village to Ender Dragon). Between runs you **research** enchantments, upgrade the camp, sell loot for **Münzen**, and fill a **bestiary**. German is only the language of the interface; it never changes difficulty.

**Needs:** Minecraft 1.20.1, Forge 47.4.x. **Works best with:** Tom's Simple Storage and Sophisticated Storage (the hall), Adorabuild structures (the camp's houses). Without them the camp still works with plain fallbacks. **Optional second mod:** Folder Images (your own pictures on loading and menu screens).

---

## 2. Features by area

### 2.1 Arriving and the interface

| Feature | What the player sees | Status |
| --- | --- | --- |
| **Loading screen** | A dark screen with a bar and one line of text (and a picture from your folder if Folder Images is installed) covers the game at login, when an expedition is being built ("Das Gelände entsteht"), when you leave and when you come back to camp. The player cannot be hurt behind it; it closes by itself after 20 s without news. | ✔ |
| **First login** | You arrive in the camp, get a small starter kit (stone tools, a bow, leather armour, bread, torches; the boots wait in the hall) and a welcome menu that explains the stations. The ordinary overworld stays untouched. | ◐ (the menu is a wall of text; see the audit) |
| **Panels** | Every menu is one design: dark panel, gold rule, cards, buttons; keys 1–9, arrows, Enter, mouse wheel; Esc closes all of them. A single-player game pauses while one is open. | ✔ |
| **Coins HUD** | Your Münzen in the top right corner. | ✔ |
| **Floating captions** | Every building and station has its name floating over it; it shrinks only when you are very close. | ✔ |
| **Own main menu** | DeutschQuest's title screen instead of vanilla's (setting `customTitleScreen`). | ◐ |
| **German by default** | The first start switches the game language to German once (client setting `defaultGerman`). All texts are German; there is no English text (see the audit). | ◐ |
| **Keys** | **K** opens the bestiary (also a button in the inventory screen; `notebookButton`: auto, corner or hidden). No other keys, no player commands. | ✔ |
| **Folder Images** (separate mod) | Random pictures from your folder on the loading overlay, the main menu, other menus and the world loading screens; a new picture every visit; any window size. See [IMAGES.md](IMAGES.md). | ✔ |

### 2.2 The camp

| Feature | What it does | Status |
| --- | --- | --- |
| **A dimension of its own** | `deutschquest:camp`: always daylight, no weather trouble, a world border around it (256 blocks across at tier 1). | ✔ |
| **Safe place** | Nothing hurts you (only the void and commands), hunger and health stay full, no creature spawns by itself (eggs, breeding and commands work). Gear is **not** repaired automatically. | ✔ |
| **Five tiers** | Tier 1: plaza, campfire, spruce palisade with three gates, the Einsatzzentrale and the Lagerhalle. Each tier makes the wall higher and stronger (tier 3 adds corner towers and the Zwinger, tier 4 battlements, tier 5 a dark wall). **Tiers 4 and 5 can only be reached in test worlds** (the campaign ends at tier 3). | ✔ (tiers 1–3 in play-like runs) |
| **Upgrading** | Right-click the **campfire**. The menu lists what the next tier brings and what it needs. Materials are taken from the hall's barrels; tiers 2 and 3 also need campaign progress (see 2.5). | ◐ |
| **Einsatzzentrale** (the acacia house in the north) | The **lectern** = research (2.7); the **cartography table** = the map of leads (2.5). | ✔ |
| **Lagerhalle** (stone building south-east) | Ground floor: storage. Upper floor: the equipment room. Roof from tier 3: the kennel. See 2.3. | ✔ |
| **Marktplatz** | East of the plaza: the Händler's stand (2.4), two more plots for specialist stalls. | ✔ |
| **Workshops** | Smithy, alchemy lab, library, dimension station, research institute, housing, each on its own plot (2.6). | ✔ (they stand and have captions) |
| **You can build** | Inside the fence you may break and build everything except the wall band, the stations, the hall's own blocks and the ground below the grass; outside the fence freely up to a radius that grows with the tier. The next tier and a new camp layout version lay the plaza, paths and wall afresh and overwrite what you built there. Explosions never damage the core. | ✔ |
| **Re-skin** | The houses come from the Adorabuild structures and are re-coloured to one wood palette; without that mod a small hut of our own is built. | ✔ |
| **Border** | An ordinary world border, plus a server-side wall that also stops ender pearls, chorus fruit and teleport spells from leaving the area. | ✔ |

### 2.3 Storage and gear

| Feature | What it does | Status |
| --- | --- | --- |
| **The hall is the storage** | Every barrel (or chest) touching the barrel wall in the Lagerhalle is the camp's storage; Tom's Storage's connector and **Storage Terminal** show all of them as one. Loot, shop goods and upgrade materials go in and out of here. If it is full, the rest is handed to you. What lies in the hall can never be lost. | ✔ |
| **Lagerbuch** (the lectern in the hall) | A shop for hall upgrades, paid in Münzen and applied at once: barrel tier (copper from tier 2, then iron, gold, diamond), stack upgrades ×2 to ×16, the Wireless Terminal (tier 4) and the Advanced one (tier 5). | ◐ |
| **Terminal tiers** | Tier 1 storage terminal, tier 3 crafting terminal. | ◐ |
| **Recipes locked** | The crafting recipes for Tom's wireless/crafting terminals and Sophisticated Storage's tier and stack upgrades are removed (`lockStorageRecipes`), so the progression cannot be skipped. | ◐ |
| **Equipment room** (smithing table, upper floor) | A chest window whose slots are your **loadout**: what you put in goes on the next expedition and can be lost. Slots by tier: 9, 14, 18, 27, 36; locked slots are shown hatched. | ✔ |
| **Swap on departure** | When you leave, your own inventory is stored safely and replaced by the loadout; on return it is handed back. | ✔ |

### 2.4 Money and trade

| Feature | What it does | Status |
| --- | --- | --- |
| **Münzen** | The mod's coin item and currency. You earn them by selling loot. | ✔ |
| **Händler** | A shopkeeper at a stand on the Marktplatz (camp tier 2 **and** the trader rescued on an expedition; in test worlds always). Only he opens the shop: sell from your backpack or the hall, buy goods (stock grows with the tier). Prices come from a table with a rarity fallback. He cannot be hurt. | ✔ |
| **Specialist stalls** | Two more stalls on the Marktplatz: gear (armour, shields, crossbows, arrows) and rarities (ender pearls, diamonds, blaze rods). Each needs its plan and a trader. | ○ |
| **Not for sale** | Filled containers, the hall's devices, anything this mod or Waystones hands out, items the camp needs. | ◐ |

### 2.5 The campaign: leads, flags, tiers

| Feature | What it does | Status |
| --- | --- | --- |
| **Map of leads** (cartography table) | Not a list of structures but leads: a *family* (e.g. "Die verstreuten Höfe") with a *variant* (occupied village, evacuation, abandoned village) and a seed. You always have at least one lead. Aborting keeps the lead; success and death use it up. | ◐ |
| **Start** | A new campaign begins with two safe exploration leads (a forest, plus plains or coast). | ◐ |
| **Chains** | Finishing a lead can unlock others with a clue ("Ein Bewohner beschreibt Plünderer ..."): village -> outpost / mine / witch hut, outpost -> mansion, and so on. About 40 families; optional rare *anomalies*. | ◐ |
| **Journal** | What you still miss for the next tier, who lives in the camp, the clues you found. Opens at the lectern ("Journal") or the institute. | ◐ |
| **Flags and gates** | Tier 2 needs contact with survivors, a stand against the raiders (security), and the physical settlement blueprint (used up), plus 32 iron, 64 logs, 16 stone. Tier 3 needs the Nether room, a first Nether extraction, the survey core and two different major operations, plus materials. The Dragon family needs the End room. The game never leaves you without a lead and always keeps a route to every missing flag. | ◐ (the graph is unit-tested with hundreds of random playthroughs; the in-game gate screens are not) |
| **Vanilla complete** | Dragon down and the dossier of all three realms assembled; the journal shows the closing report. This is the end of the campaign. | ○ |
| **Residents** | Captives you rescue on expeditions move into the camp with a role: trader, animal handler, smith, alchemist, scholar. Workshops and the Händler need their person. | ◐ |

### 2.6 Camp growth: workshops

All workshops are built at the research lectern's "Werkstätten" card once a **plan** (an item an expedition brings home), the right **resident**, the camp tier and hall materials are there.

| Workshop | Effect | Status |
| --- | --- | --- |
| **Schmiede** (smith, 2 levels) | Repairs everything you carry for Münzen; level 2 at half price. | ○ |
| **Alchemielabor** (alchemist, 2 levels) | Sells healing potions; level 2 adds strong healing and speed. | ○ |
| **Bibliothek** (scholar, 2 levels) | A second research table: enchantment research takes 25 % less time at level 1, half the time at level 2. | ◐ |
| **Dimensionsstation** | Level 1 = the Nether room (Nether leads appear on the map; needs the portal component). Level 2 = the End room (needs portal access and 12 Eyes of Ender). | ○ |
| **Forschungsinstitut** (tier 3) | Opens the journal / survey dossier. | ○ |
| **Wohnraum** (housing) | One more place in the kennel per level. | ○ |
| **Zwinger** (kennel, tier 3+) | Tame wolves: one at tier 3, two at tier 4, three at tier 5. Bought at the bone block (120 Münzen, each further one +100); needs the animal handler. They come on **every** expedition, fight for you, have 20 life plus 4 per tier above 2; a wolf that dies on an expedition is gone for good. | ✔ |

### 2.7 Research and knowledge

| Feature | What it does | Status |
| --- | --- | --- |
| **Intel on a lead** (lectern, "Akten") | Costs experience levels (2, 3, 4 ...) and reveals one more field in the briefing when you leave: target structure, enemies, ground, loot, danger. It never changes a fight. The compass and extraction stone are always there. | ◐ |
| **Enchantment research** (lectern) | Every enchantment works from the start, but its name and description are shown as changing glyphs until researched. To research one it must have come home from an expedition; you need a **sample** (not used up), experience levels, time (1 to 10 minutes; one project at a time, runs while you are away) and, for rare ones, lapis, diamonds and pearls from the hall. It gives no power, only readable names and descriptions. | ✔ |
| **Catalogue** ("Verzauberungskatalog") | Every registered enchantment of every installed mod, by mod, paged: researched ones readable with a German description, the rest as glyphs with rarity, levels and research cost. Setting `enchantBrowserAll` shows all. | ✔ |
| **Enchanted-book art** | Every enchanted book is recoloured by enchantment (cover colour, ribbon, clasp, glyph for what it fits), plus a tooltip line "Für: ... · Mod: ..." for researched ones. | ○ (see BOOKS.md) |
| **Bestiary** (key K) | Every living creature of every installed mod, found by reading the registries. Seen = name and kind; defeated = values and loot. A few dozen creatures have hand-written German descriptions. Fills while you play; gives no bonus. | ✔ |

### 2.8 Expeditions

| Feature | What it does | Status |
| --- | --- | --- |
| **Leaving** | Pick a lead on the map -> loading screen -> you land at the edge of a fenced area facing the structure, with a few seconds of strong protection -> the briefing opens. Only one expedition runs at a time (single-player). Leaving the game keeps the run; it is taken up again at your next login. | ✔ |
| **Three arenas** | `expedition` (overworld land), `expedition_nether` (ceiling, lava seas), `expedition_end` (void islands). A structure is generated on demand in land nobody has visited; afterwards the arena is wiped. | ✔ |
| **The 33 structures** | Villages (5), igloo, swamp hut, ocean ruins, shipwrecks, buried treasure, ruined portals (tier 1); pyramids, outpost, mineshafts, trail ruins (2); mansion, monument, stronghold, ancient city, fortress, bastion, ... up to the End city (see ROGUELITE.md). | ✔ |
| **Briefing** | Story of the job, the objectives, what you know (by intel), the compass, the death warning. | ✔ |
| **Compass** | Every expedition gives a compass to the target; when the required jobs are done it points to the Rückholstein. | ✔ |
| **Objectives** | Open placed loot chests; free captives (they follow you and are escorted); kill a marked hunt target; recover or investigate tagged items; defend something; evidence that must reach the stone. Required and optional ones are listed. | ◐ |
| **Guards and wild groups** | Every structure has its guards inside and wild groups outside, from an editable table (`config/deutschquest/threats.json`) with health/damage factors, effects, attributes, equipment, drops and abilities (summon, defend, alert, ambush, enrage, onhit, aura). Nothing else hostile spawns. **The numbers are a first guess.** | ✔ (the mechanics); ○ (the balance) |
| **Boss arenas** | The Dragon on a vanilla-style island with ten pillars and crystals; the Wither on a blackstone platform in the Nether arena. | ○ |
| **Extraction** | Right-click the **Rückholstein** where you landed. Once the required jobs are done, a **4-second channel** starts: a ring of light closes in, a bar fills, a note rises each second. **Moving or taking damage interrupts it**: red title with the reason, shattering sound, red burst, a red beam for 3 seconds, a line in the chat. | ✔ (the beam, the code path); ○ (the channel cues in play) |
| **Beam of light** | A beacon on an iron base beside the stone: cyan while the job is open, green when the stone can be used, red after an interruption. A particle column stands where a roof hides the beam. The blocks cannot be broken. | ✔ |
| **Success** | Everything you carry (surviving loadout and loot) goes into the hall; reward items are added; your own gear is handed back; the campaign advances (flags, residents, new leads, clues). An **abort** at the stone returns everything without reward. | ✔ |
| **Death** | What you took along or found is gone; your own gear and the hall are untouched; you wake in the camp. The loss is recorded and a **recovery lead** appears: a run where each lost stack is hidden once in a chest or a guard's hand; failed attempts make the guards stronger. | ◐ (the loss and the return are checked; the recovery run is not) |
| **Waystones** | Teleport normally in the camp, blocked on expeditions. | ◐ |

### 2.9 Side services of the mod

| Feature | What it does | Status |
| --- | --- | --- |
| **Handbook removal** | Other mods' starter handbooks are taken from your inventory during the first minute after each login. | ✔ |
| **Piglin barter extras** | A piglin's barter can carry one extra offer from `barter.json`, some only after a campaign flag. | ○ |
| **Structure guard** | Stops structures from overlapping in normal worlds (the rarer kind wins); configurable. Does not touch expeditions. | ◐ |
| **Diagnostics** | At start: a report on your performance mods and memory settings; a memory census when memory stays high. Files in `config/deutschquest/` and `logs/`. | ◐ |

### 2.10 Test worlds and operator tools

| Feature | What it does |
| --- | --- |
| **Test mode** | Only in a world that was **created in Creative mode** (decided once; a survival world cannot get it). Everything is free and fast, you can pick any of the 33 structures with either job type ("Alle Aufträge"), nothing is lost on death, and a **Rückruf** (echo shard) brings you home at once. |
| **Commands** (operators; there are no player commands) | `/deutsch rogue camp`, `tier <1-5>`, `rebuild`, `coins <n>`, `start <structure>`, `endrun`, `probe <structure>`, `ui <...>`, `test`, `loading` (shows the loading screen); with `-Ddq.test=true` also `selftest`, `trial`, `lab`, `wall`, `gallery`. |
| **Settings** | `config/deutschquest/settings.toml` (editable in game with the Configured mod); the client picture settings live in `config/folderimages-client.toml`. See CONFIGURATION.md. |

---

## 3. An ideal playthrough

What a player who plays well would do. Times are guesses; the order is what matters. Nothing here was played end to end.

**Phase 0 – Arrival (first 10 minutes)**
1. Log in. The loading screen runs, you stand on the plaza of the camp with the starter kit; read the welcome menu.
2. Walk the camp: the **Einsatzzentrale** (north), the **Lagerhalle** (south-east), the campfire in the middle. Read the captions.
3. In the hall's **equipment room** (upstairs, smithing table), put your best gear into the loadout (9 slots at tier 1). Keep your boots in mind: they wait in the hall.

**Phase 1 – Tier 1: first expeditions**
4. At the **cartography table** open the map: two exploration leads (a forest, plus plains or coast). Pick the forest. Optionally, first at the **lectern**, evaluate its file for one level of intel (2 levels).
5. Leave. Walk to the marked place, finish the jobs, return to the **Rückholstein**, stand still for four seconds. Loot lands in the hall, the exploration may unlock a **village** lead.
6. Do the village (occupied village: free a captive and bring him home, contact and security flags). The rescued villager moves in as a resident, perhaps the **trader**.
7. Sell loot to the **Händler** (once the trader lives here and the camp is tier 2), buy a first barrel upgrade at the **Lagerbuch**.
8. Do the **outpost** (security, and the settlement blueprint if you still lack it), maybe the **mine** (a smith) or the **witch hut** (an alchemy clue and a possible alchemist).
9. Bring home an enchanted item from a run. At the lectern **research** it (sample + levels + time) while you are away on the next run.

**Phase 2 – Tier 2: a larger camp**
10. When the journal says contact, security and blueprint are in hand, gather 32 iron, 64 logs and 16 stone in the hall and **upgrade at the campfire**. The wall rises; you get 14 loadout slots and copper barrels.
11. Build workshops from plans the expeditions bring: smithy first (repairs), then the library (faster research), then the alchemy lab.
12. New leads appear: border patrol, convoy, occupied village, mansion, archaeology and excavation, the sea (sunken archives, lost fleet, monument). Do several different **major operations** (fort outpost, mansion, excavation, monument) for the survey core. Do the **portal** lead for the portal component.
13. Build the **dimension station level 1** (the Nether room). Nether exploration leads appear; do one for the first Nether extraction, then fortress and bastion.

**Phase 3 – Tier 3: the end of the vanilla campaign**
14. With the flags and materials (48 iron, 24 gold, 32 stone bricks, 8 obsidian) **upgrade to tier 3**: stone wall with towers, the Zwinger and a first wolf, 18 slots.
15. Follow the chain: ancient city hint -> ancient city -> stronghold (portal access). Build the **End room** (12 Eyes of Ender).
16. Optionally the **Wither** (a fortress ritual lead, then the Wither lab and the Wither).
17. Fight the **Ender Dragon**; extract. The End city opens. Assemble the dossier of all three realms: **vanilla complete**.

**Throughout:** keep your loadout light so a death costs little; do **recovery runs** at once after a death (each failure makes the guards stronger); research enchantments so your finds become readable; check the **bestiary** to learn what you meet.

**Where this plan is weak** (from the audits): a first-time player is told little about what to do first; the number of leads, the balance of the guards and the length of the middle game are untested; after tier 3 there is nothing to play for; research has no payoff beyond readable names.

---

## 4. Known gaps

Kept short; the long lists are in [AUDIT_8.1.md](AUDIT_8.1.md) and [AUDIT_CODE_8.2.md](AUDIT_CODE_8.2.md).

* The in-game self-test starts its expeditions through the old direct path, **not** through the campaign's lead path, so leads, objectives of lead runs, flags and the camp gates are covered only by unit tests of the pure model and by reading the code.
* Tiers 4 and 5 and everything attached are unreachable outside test worlds.
* Boss arenas, Nether regions, ocean lands, resuming a run after a quit, recovery runs and the workshop screens have never been run in a game.
* All text is German only.

---

## 5. Keeping this file up to date

* **Every release** that adds, changes or removes anything a player can see updates this file in the same commit as the CHANGELOG entry. A feature row is changed when its behaviour changes; a new feature gets a row; a removed one is deleted (and listed in the CHANGELOG).
* Change the **status mark** only after checking: ✔ needs a self-test check or a real-client screenshot, not a reading of the code.
* Bump "Describes version" and "Last checked" at the top.
* If the ideal playthrough no longer works (a gate changed, a station moved), fix section 3 at once; it is the part most likely to rot.
* Numbers (slots, prices, costs, seconds) belong to the code; when you change one, search this file for the old value.
* Details of a feature belong in its own doc (ROGUELITE, CAMPAIGN, IMAGES ...); this file stays the index and the map. Link instead of copying.
