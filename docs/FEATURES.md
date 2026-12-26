# DeutschQuest: every feature, and an ideal playthrough

**This is the living description of the mod.** It says what exists and how a player meets it. It is kept up to date with every release (rules in the last section). If this file and the code disagree, the code is right and this file has a bug: fix it.

*Describes version **8.5.9** (the optional Folder Images mod 1.0.0). Last checked against the code: 2026-12-25.*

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
| **Loading screens** | One look for every loading screen: a dark screen (or a picture from your folder if Folder Images is installed), the name, a line of text and a bar (a travelling light when the progress is not known). It is used by the mod's own jobs (login, "Das Gelände entsteht", leaving, coming back) and **replaces the game's own** (the start-up screen with the progress bar, loading a world, terrain after joining or changing dimension, the progress screen, the "Saving / Joining" screens); `[rogue] customLoading = false` brings the vanilla ones back. No other mod is needed. The player cannot be hurt behind it; the mod's screen closes by itself after 20 s without news. | ◐ (the mod's own screen, the film and the start-up screen seen in screenshots; the replaced world-loading screens were not; Forge's first window while mods are found stays) |
| **First login** | You arrive in the camp and get a small starter kit (stone tools, a bow, leather armour, bread, torches; the boots wait in the hall). The **opening film** now starts at once, over the loading screen (it needs no world): six stills of old-world places and the camp, each slowly drifting and fading into the next, five lines of text, the title, and CC0 music (from the first line to the title; the game's own music is held back). Space, Enter or Esc skips it. Then the welcome menu explains the stations. The ordinary overworld stays untouched. `/deutsch intro` plays the film again. | ◐ (film seen in screenshots; the stills are screenshots of vanilla structures taken in the test game; the sound was not heard on a real machine; the menu is a wall of text) |
| **Voices for the film** | Each of the five lines can have a voice: a resource pack that defines the sound events `deutschquest:intro.line1` to `line5` in its `sounds.json` gets them played when the line appears. The mod ships no recordings (it cannot make any); without a pack the film has soft chimes only. | ○ (no recordings ship; the hook was not tried with a resource pack) |
| **Panels** | Every menu is one design: dark panel, gold rule, cards, buttons; keys 1–9, arrows, Enter, mouse wheel; Esc closes all of them. A single-player game pauses while one is open. | ✔ |
| **Coins HUD** | Your Münzen in the top right corner. | ✔ |
| **Floating captions** | Every building and station has its name floating over it; it shrinks only when you are very close. | ✔ |
| **Own main menu** | DeutschQuest's title screen instead of vanilla's (setting `customTitleScreen`), in three looks (`titleStyle`): **dusk** (default; a camp under the stars: palisade, watchtower, tents, a flickering fire, a glass panel with the name), **grimoire** (an open book on a table; the six entries are its table of contents) and **classic** (the earlier design: panorama or picture, embers, a glow behind the name). One column of six entries: Neue Welt / Weiterspielen, Einzelspieler, Mehrspieler, Optionen, Mods, Beenden. | ◐ (dusk and grimoire seen at 1280x720; classic seen earlier; very small windows not checked) |
| **German by default** | The first start switches the game language to German once (client setting `defaultGerman`). All texts are German; there is no English text (see the audit). | ◐ |
| **Keys** | **K** opens the bestiary (also a button in the inventory screen; `notebookButton`: auto, corner or hidden). **J** opens the journal (in the camp and on an expedition). **O** shows or hides the objectives overlay on an expedition. No player commands. | ◐ |
| **Folder Images** (separate mod) | Random pictures from your folder on the loading overlay, the main menu, other menus and the world loading screens; a new picture every visit; any window size. See [IMAGES.md](IMAGES.md). | ✔ |
| **One creative tab per mod** | A mod with several creative tabs shows one tab named after the mod; the others are subtabs in a vertical strip at the left, with "Alle" first (`[rogue] compactCreativeTabs`). | ◐ (seen working in the real client with 16 folded mods; not checked next to JEI/EMI or with potion effects on screen) |
| **No experimental warning** | The game's "Experimental settings" confirmation for a world is answered with yes without being shown (`[rogue] skipExperimentalWarning`). | ◐ (a test screen was auto-answered; the real create-world screen was not opened) |
| **World switch** | The create-world screen has a checkbox (game rule `deutschquestEnabled`). Off: no camp, expeditions or loadout in that world; the catalogue, bestiary, book art and Jade articles stay. | ◐ (the rule gates the camp, login and tick code and the self-test runs with it on; the checkbox could not be opened in the test client, so its position and clicks are unchecked) |
| **Jade article** | Hovering a block or creature (vanilla or modded) shows der/die/das (blue/red/green), the German name and the English one: *das Gras · Grass*. About 4,800 nouns; the rest show the name only. | ✔ (seen: "das Gras · grass") |
| **German for the mod list** | `lang/de_de.json` for 62 mods (Cataclysm, Alex's Caves, Iron's Spells, Scorched Guns, Relics, Artifacts, Mowzie's, ...), about 10,900 strings, only where a mod has no German. Since 8.5.9 also Supplementaries, Create, JEI, Just Enough Structures (the browser, not its pack editor), JEED, Embeddium/Sodium options, Universal Enchantment Info and a few small ones. Since 8.5.8 the gaps in the mods' own German are filled too (about 1,100 strings: Iron's Spells spells, guides, effects, entities and advancements; Relics and RAR-Compat abilities; Mowzie's; Tom's Storage; ClientSort; Sophisticated mods; Jade; Neruina; ModernFix; and others). Machine-translated and cleaned; names of invented things stay English. | ◐ (Relics and Artifacts names seen in game; the 8.5.8 additions are checked by tests for valid files and by a script for matching placeholders, not read in game; not reviewed by a person) |

### 2.2 The camp

| Feature | What it does | Status |
| --- | --- | --- |
| **A dimension of its own** | `deutschquest:camp`: always daylight, no weather trouble, no border of its own (8.4.0). | ✔ |
| **Safe place** | Nothing hurts you (only the void and commands), hunger and health stay full, no creature spawns by itself (eggs, breeding and commands work). Gear is **not** repaired automatically. | ✔ |
| **Five tiers** | Tier 1: plaza, campfire, spruce palisade with three gates, the Einsatzzentrale and the Lagerhalle. Each tier makes the wall higher and stronger (tier 3 adds corner towers and the Zwinger, tier 4 battlements, tier 5 a dark wall). **Tiers 4 and 5 can only be reached in test worlds** (the campaign ends at tier 3). | ✔ (tiers 1–3 in play-like runs) |
| **Upgrading** | Right-click the **campfire**. The menu lists what the next tier brings and what it needs. Materials are taken from the hall's barrels; tiers 2 and 3 also need campaign progress (see 2.5). | ◐ |
| **Einsatzzentrale** (the acacia house in the north) | The **lectern** = research (2.7); the **cartography table** = the map of leads (2.5). | ✔ |
| **Lagerhalle** (stone building south-east) | Ground floor: storage. Upper floor: the equipment room. Roof from tier 3: the kennel. See 2.3. | ✔ |
| **Marktplatz** | East of the plaza: the Händler's stand (2.4), two more plots for specialist stalls. | ✔ |
| **Workshops** | Smithy, alchemy lab, library, dimension station, research institute, housing, each on its own plot (2.6). | ✔ (they stand and have captions) |
| **You can build** | Inside the fence you may break and build everything except the wall band, the stations, the hall's own blocks and the ground below the grass; outside the fence freely up to a radius that grows with the tier. The next tier and a new camp layout version lay the plaza, paths and wall afresh and overwrite what you built there. Explosions never damage the core. | ✔ |
| **Re-skin** | The houses come from the Adorabuild structures and are re-coloured to one wood palette; without that mod a small hut of our own is built. | ✔ |
| **Border** | Expeditions only: an ordinary world border, plus a server-side wall that also stops ender pearls, chorus fruit and teleport spells from leaving the area. The camp itself has no border, also after an upgrade (8.4.0, upgrades fixed in 8.5.5). | ◐ (the border helper is tested; a real upgrade was not run) |

### 2.3 Storage and gear

| Feature | What it does | Status |
| --- | --- | --- |
| **The hall is the storage** | Every barrel (or chest) touching the barrel wall in the Lagerhalle is the camp's storage; Tom's Storage's connector and **Storage Terminal** show all of them as one. Loot, shop goods and upgrade materials go in and out of here. If it is full, the rest is handed to you. What lies in the hall can never be lost. | ✔ |
| **Lagerbuch** (the lectern in the hall) | A shop for hall upgrades, paid in Münzen and applied at once: barrel tier (copper from tier 2, then iron, gold, diamond), stack upgrades ×2 to ×16, the Wireless Terminal (tier 4) and the Advanced one (tier 5). | ◐ |
| **Terminal tiers** | Tier 1 storage terminal, tier 3 crafting terminal. | ◐ |
| **Recipes locked** | The crafting recipes for Tom's wireless/crafting terminals and Sophisticated Storage's tier and stack upgrades are removed (`lockStorageRecipes`), so the progression cannot be skipped. | ◐ |
| **Equipment room** (smithing table, upper floor) | A chest window whose slots are your **loadout**: what you put in goes on the next expedition and can be lost. Slots by tier: 9, 14, 18, 27, 36; locked slots are shown hatched. | ✔ |
| **Curios** | When Curios is installed, everything in its slots (rings, charms, relics, ...) is stored with your inventory when you leave and returned when you come back; the loadout can hold curios items, which are put on into a free valid slot when the expedition starts (armour first, then off hand, then curios, then inventory). What you wear in curios slots on an expedition counts as carried (lost on death, brought home on success). | ○ (compiles and is wired; never run with a Curios item in the loadout; the death order was not checked) |
| **Loadout memory** | The loadout you leave with is remembered. When you come home (success, or abort at the stone) whatever of it you still carry goes back into **the same loadout slots**, worn gear included, so you need not put it in again; only the rest goes to the hall. Items count as the same despite wear; a used-up stack comes back as far as anything is left. Death loses it as before. The journal shows what you last went with. | ◐ (the return into the slots is checked by the self-test with the old start path; the map's lead path, stacks and wear were not run) |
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
| **Map of leads** (cartography table) | The mission-select screen. A **constellation map** sits above the list (a star field fills the whole box and wraps while you drag): the camp in the middle, every family of leads growing outward from it, faint "?" for what you do not know yet, done places ticked, glowing places you can follow (click). No tiers or levels are shown. Drag to move, wheel to zoom. Below it, the same leads as cards with intel stars. A lead is a *family* (e.g. "Die verstreuten Höfe") with a *variant* and a seed; you always have at least one. Aborting keeps the lead; success and death use it up. | ◐ (web, rings and "?" seen in a screenshot; the last layout tweak, click-to-select and the lead path in a live mission were not run) |
| **Start** | A new campaign begins with two safe exploration leads (a forest, plus plains or coast). | ◐ |
| **Chains** | Finishing a lead can unlock others with a clue ("Ein Bewohner beschreibt Plünderer ..."): village -> outpost / mine / witch hut, outpost -> mansion, and so on. About 40 families; optional rare *anomalies*. | ◐ |
| **Journal** (**J**, or the button on the map) | Works in the camp and on an expedition. Shows what you are doing now (on an expedition: every job with its progress, optional ones marked), what the camp still needs for its next tier, and what you last went out with. Three books behind it: the **Einsatzbuch** (every expedition so far: which family and variant, what came of it, the run number), the **Hinweise** (clues you carry, sorted newest first, with how sure they are) and the **Lager** (who lives in the camp, which workshops stand). | ◐ (the camp view was seen in a screenshot; the view during an expedition and the Einsatzbuch/Hinweise/Lager pages were not) |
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
| **Scouting** (replaced the "Akten" intel) | Costs nothing and has no screen: the more expeditions of the same family you have been on, the more of the briefing is shown (structure after 1, enemies after 3, ground after 4, loot and danger after 5), as "Kundschaft ★★☆☆☆" on the lead. It never changes a fight. The compass and extraction stone are always there. | ◐ (the lead list and detail seen; the counts per family not played through) |
| **Enchantment research** (lectern) | Every enchantment works from the start, but its name and description are shown as changing glyphs until researched. To research one it must have come home from an expedition; you need a **sample** (not used up), experience levels, time (1 to 10 minutes; one project at a time, runs while you are away) and, for rare ones, lapis, diamonds and pearls from the hall. It gives no power, only readable names and descriptions. | ✔ |
| **Catalogue** ("Verzauberungskatalog") | Every registered enchantment of every installed mod, by mod, paged: researched ones readable with a German description, the rest as glyphs with rarity, levels and research cost. Setting `enchantBrowserAll` shows all. | ✔ |
| **Enchanted-book art** | Every enchanted book is recoloured by enchantment (cover colour, ribbon, clasp, glyph for what it fits), plus a tooltip line "Für: ... · Mod: ..." for researched ones. The glint is tinted by the mod the enchantment comes from; its strength is `[rogue] bookGlint` (percent, default 55; 8.4.0 used 28 and was too subtle). Before 8.5.7 it was never drawn (draw order); the base layer is now drawn first. | ◐ (seen in the inventory in the test client: the glint moves and tints at 150 %; hand, frame and ground not checked; not tried with Embeddium) |
| **Bestiary** (key K) | Every living creature of every installed mod, found by reading the registries. Seen = name, kind **and a rotating 3D model of the creature**; defeated = values and loot. A few dozen creatures have hand-written German descriptions. Creatures whose model cannot be made are shown without it (the log says which). Fills while you play; gives no bonus. **In a test world (created in creative) every creature is shown with values, loot facts and biomes from the start.** | ◐ (the model seen for a Magma Cube; the test-world mode seen for all of Mowzie's Mobs' creatures, the values block of a modded creature not checked) |

### 2.8 Expeditions

| Feature | What it does | Status |
| --- | --- | --- |
| **Leaving** | Pick a lead on the map -> loading screen -> you land at the edge of a fenced area facing the structure, with a few seconds of strong protection -> the briefing opens. Only one expedition runs at a time (single-player). Leaving the game keeps the run; it is taken up again at your next login. | ✔ |
| **Three arenas** | `expedition` (overworld land), `expedition_nether` (ceiling, lava seas), `expedition_end` (void islands). A structure is generated on demand in land nobody has visited; afterwards the arena is wiped. | ✔ |
| **The 33 structures** | Villages (5), igloo, swamp hut, ocean ruins, shipwrecks, buried treasure, ruined portals (tier 1); pyramids, outpost, mineshafts, trail ruins (2); mansion, monument, stronghold, ancient city, fortress, bastion, ... up to the End city (see ROGUELITE.md). | ✔ |
| **Arena biomes** | `config/deutschquest/arena-biomes.json` narrows the biomes an expedition's structure may be set down in (never widens them): per structure id, `namespace:*` or `*`, an `allow` list and a `deny` list of biome ids or `#tags`. Read again whenever the file changes (applies to the next expedition). If the rules would leave no biome, they are ignored for that expedition and the log says so. | ◐ (compiles; not tried with a rule in a real expedition) |
| **Briefing** | Story of the job, the objectives, what you know (by scouting), the compass, the death warning. | ✔ |
| **Objectives overlay** | A small panel in the top right (under the coins) on every expedition: the jobs with ✔ done, ➜ open, ✘ failed, ◇ optional, their counts, and "Zum Rückholstein" lit when the way home is open. Sent by the server about once a second when something changes. **O** shows or hides it. | ✔ (seen in a screenshot on a forest expedition) |
| **Compass** | Every expedition gives a compass to the target; when the required jobs are done it points to the Rückholstein. | ✔ |
| **Objectives** | Open the structure's **own containers** (chests, barrels) a job names; free captives (they follow you and are escorted); kill a marked hunt target; recover or investigate tagged items; defend something; evidence that must reach the stone. Required and optional ones are listed. **The mod never adds a chest to a structure**: marked items are hidden among the structure's own loot, and a structure with no container left gets the item lying on the floor, glowing and unburnable; a job that asks for more containers than exist asks only for those that do. A data file can ask for a chest of our own with `@own`. | ◐ |
| **Guards and wild groups** | Every structure has its guards inside and wild groups outside, from an editable table (`config/deutschquest/threats.json`) with health/damage factors, effects, attributes, equipment, drops and abilities (summon, defend, alert, ambush, enrage, onhit, aura). Nothing else hostile spawns. **The numbers are a first guess.** | ✔ (the mechanics); ○ (the balance) |
| **Boss arenas** | The Dragon on a vanilla-style island with ten pillars and crystals; the Wither on a blackstone platform in the Nether arena. | ○ |
| **Extraction** | Right-click the **Rückholstein** where you landed. Once the required jobs are done, a **4-second channel** starts: a ring of light closes in, a bar fills, a note rises each second. **Moving or taking damage interrupts it**: red title with the reason, shattering sound, red burst, a red beam for 3 seconds, a line in the chat. | ✔ (the code path); ○ (the channel cues in play) |
| **Beam of light** | **Only once you can leave**: while the jobs are open there is no beacon and no particles (the place stays protected). When the required jobs are done a green beam of light appears at the stone (a beacon on an iron base), turns white/yellow during the channel and red after an interruption. A particle column stands where a roof hides the beam. The blocks cannot be broken. | ✔ (the self-test checks that there is no beam while the job is open and that it appears when ready) |
| **Success** | Everything you carry (surviving loadout and loot) goes into the hall; reward items are added; your own gear is handed back; the campaign advances (flags, residents, new leads, clues). An **abort** at the stone returns everything without reward. | ✔ |
| **Death** | What you took along or found is gone; your own gear and the hall are untouched; you wake in the camp. The loss is recorded and a **recovery lead** appears: a run where each lost stack is hidden once in one of the structure's own containers or in a guard's hand (on the floor if there is no container); failed attempts make the guards stronger. | ◐ (the loss and the return are checked; the recovery run is not) |
| **Waystones** | Teleport normally in the camp, blocked on expeditions. | ◐ |
| **Mowzie's Mobs: Earthrend Gauntlet** | A boulder thrown with the gauntlet normally explodes after 60 ticks in mid-air (its death timer). With Mowzie's Mobs installed it now flies until it hits a block or a creature, or until its chunk unloads (setting `compat.mowzieGauntletFix`). It still explodes if the thrower is gone. Found by class name, no dependency. | ○ (the cause was read from the mod's code; not yet thrown in a game) |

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
| **Commands** (operators; there are no player commands) | `/deutsch rogue camp`, `tier <1-5>`, `rebuild`, `coins <n>`, `start <structure>`, `endrun`, `probe <structure>`, `ui <...>` (board, journal, research, upgrade, shop, hall, test, enchants, armory, kennel, missions), `test`, `loading` (shows the loading screen); with `-Ddq.test=true` also `selftest`, `trial`, `lab`, `wall`, `gallery`. `/deutsch intro` (everyone) plays the opening film. |
| **Settings** | `config/deutschquest/settings.toml` (editable in game with the Configured mod); the client picture settings live in `config/folderimages-client.toml`. See CONFIGURATION.md. |

---

## 3. An ideal playthrough

The game is the **mission**. The camp exists to send you out, to keep what you bring back and to grow because of it, so an ideal playthrough is mostly a list of missions with short stops in the camp between them. Section 3.1 is the loop you repeat every time; 3.2 says what a mission can ask of you; 3.3 is the campaign mission by mission; 3.4 is what to do in the camp between two missions.

*Nobody has played all of this end to end. Times are guesses; the order is what matters.*

### 3.1 One mission, start to finish

| # | Stage | What you do | What the game does |
| --- | --- | --- | --- |
| 1 | **Prepare** (camp) | Press **J** and read the journal: what the camp still needs, what you did last. In the hall's equipment room put the gear you want to risk into the **loadout** slots. | Your last loadout is shown in the journal. What you brought home last time is already back in its slots. |
| 2 | **Choose** (cartography table) | Open the **map**. Each place is a lead; click one (or pick its card). Grey, veiled places are things the camp is not ready for; ticked ones are done. | The map is a web around the camp; lines join places that lead to each other. |
| 3 | **Brief** | Read the dossier: the story, the plan, how much is known (stars), how many items you take. Optionally evaluate the file at the research lectern first (costs levels, reveals enemies, ground, loot, risk). Press **Aufbrechen**. | The compass is always included, the file is never needed. |
| 4 | **Depart** | Wait for the loading screen. | The land is built; you stand at the **Rückholstein**, with a few seconds of protection. Your own inventory is stored safely; you carry the loadout only. |
| 5 | **Work** | Follow the compass to the structure. Open its containers, free captives, kill the marked target, carry marked items. Press **J** to see the job list with progress. | Guards sit in the structure, wild groups wander outside. **Containers are the structure's own; the mod never adds a chest.** |
| 6 | **Return** | When the required jobs are done the compass turns to the stone. Right-click it and **stand still for four seconds**. Take the optional jobs on the way if you can. | Moving or taking damage breaks the channel: red cue, red beam, try again. |
| 7 | **Home** | Read the result screen. | Loot and surviving gear go into the hall. What you went out with and still have returns to the **loadout slots**. Rewards, flags, residents, clues and new leads are added. |
| 8 | **If it goes wrong** | Dying loses everything you carried. Aborting at the stone keeps it but pays nothing. | A death makes a **recovery lead**: the lost items lie in the structure's own containers or in guards' hands (on the floor, glowing, if the structure has none), and the guards are stronger after each failed try. |

### 3.2 What a mission can ask of you

| Job | What you do | Notes |
| --- | --- | --- |
| **Open containers** (recover) | Open N chests, barrels or similar containers that belong to the structure. | Some jobs place a *marked item* in one of them instead; carry it to the stone. A hint such as "high" or "low" says where in the structure it is. |
| **Rescue** | Free a captive and bring them to the stone alive. | Rescued people can move into the camp as residents (trader, handler, smith, alchemist, scholar). |
| **Hunt** | Kill the marked target. |  |
| **Investigate / activate** | Use a desk or lectern in the structure. | Gives a clue for the journal. |
| **Destroy** | Break supply barrels or spider nests. | |
| **Defend** | Hold a cauldron while a sample is taken. | Waves come. |
| **Extract** | Always last: the four-second channel at the stone. | |
| **Exploration leads** | Open land with two or three points of interest; you choose which to visit and may do several. | They carry no flag themselves but unlock the real leads. |
| **Boss** (Dragon, Wither) | A dedicated arena with a single fight. | Tier 3. |

### 3.3 The campaign, mission by mission

#### Phase 0: arrival (before the first mission, about 10 minutes)

1. Log in. The **opening film** starts at once: six stills drift past, five lines of text, the title. Space skips it. (`/deutsch intro` plays it again.)
2. Read the welcome menu. Walk the camp: the **Einsatzzentrale** (north: cartography table, research lectern), the **Lagerhalle** (south-east, with the equipment room upstairs), the campfire in the middle.
3. Put your best gear into the **loadout** (9 slots at tier 1). Press **J** once to see what the first goal is.

#### Phase 1: tier 1, the first missions (about 5 to 8 missions)

| Mission (lead) | Jobs and variants | Gives | Can open |
| --- | --- | --- | --- |
| **Erkundung** (forest, plains or coast; you start with two) | Wander an open region, visit its points of interest (ruined portal, village, mineshaft), open their containers. | Nothing by itself | Always a **village**; also mine, witch hut, outpost |
| **Die verstreuten Höfe** (village) | *Besetztes Dorf*: drive the raiders out. *Evakuierung*: guide people out. *Verlassenes Dorf*: search it. Optional: a ledger, a survivor, supplies. | **Kontakt** (all three), **Sicherheit** (occupied), the **Siedlungsbauplan** if you still lack it (evacuation) | Outpost, mine, witch hut |
| **Verschollen** (mine) | *Verschollener Arbeiter*: find the notes and the ore. *Befall*: break the spider nests, free a miner. *Verlassener Nachschub*. | Kontakt (first variant); the freed miner of *Befall* always becomes the **smith** | Outpost, witch hut, village |
| **Die verschwundene Rezeptur** (witch hut) | *Rezeptur sichern*, *Gefangener Brauer*, *Kessel halten*. Kill the witch; optional mushrooms. | **Alchemie-Hinweis**; the brewer of *Gefangener Brauer* always becomes the **alchemist** | Igloo, outpost |
| **Der letzte Versuch** (igloo) | *Notizen bergen* or *Kranker Gefangener*. | Alchemie-Hinweis, Kontakt | Village, mine |
| **Hinter den Linien** (pillager outpost) | *Nachschublager*: destroy barrels. *Gefängnis*: free two prisoners. *Kommandoposten*: secure the records. In **every** variant the required job lies in the **top chest** of the outpost tower (the manifest or the orders), and one optional job is **freeing the prisoners** (the allays and the iron golem that generate in the cages; walk them more than 4 blocks away). | **Sicherheit**, the blueprint if still missing | **Mansion** (always), village |

**The gate to tier 2:** you need **Kontakt**, **Sicherheit** and the **Siedlungsbauplan** (the journal ticks them), then 32 iron, 64 logs and 16 stone in the hall. Any other rescued villager has a chance to be the **trader**. Between missions: sell loot to the **Händler** (once the trader lives in the camp), buy a first barrel upgrade at the **Lagerbuch**, bring an enchanted item home and start a **research** at the lectern. Upgrade at the campfire.

#### Phase 2: tier 2, a larger camp (about 10 missions)

| Group | Missions | What they give |
| --- | --- | --- |
| **Major operations** (you need two different ones) | *Befestigter Außenposten*, *Das Anwesen* (mansion), *Ausgrabungslager* (desert/jungle pyramid, trail ruins), *Ozeanmonument* | The **Vermessungskern**, and the **Portalbauteil** from mansion and excavation |
| **Overworld support** | Border patrol, convoy, occupied village, archaeology, deep trace, sunken archives, lost fleet, coast journey, portal traces | Contacts, clues, paths to the majors; *Portalspuren* also carries the portal component |
| **Camp building** | Workshops from the plans the missions bring: **Schmiede** first, then the library (faster research), the alchemy lab, the **Dimensionsstation** | The **Nether room** (level 1 of the station) |
| **Nether** | One *Nether exploration* (crimson, basalt, soul sand) for the **first Nether extraction**; then *Die Feuerfestung* and *Bastionen und Piglins* | Nether pattern, survey core, the ritual clue for the Wither |

**The gate to tier 3:** portal component, Nether room, first Nether extraction, survey core, two different major operations, then 48 iron, 24 gold, 32 stone bricks and 8 obsidian. Upgrade: stone wall with towers, the **Zwinger** and a first wolf, 18 loadout slots.

#### Phase 3: tier 3, the end of the vanilla campaign (about 8 missions)

| Order | Mission | What it gives |
| --- | --- | --- |
| 1 | *Spur in die Tiefe* (ancient city hint), then **Was in der Tiefe schläft** (ancient city) | The **pattern of the overworld**; the way to the strongholds |
| 2 | **Die Festungen** (stronghold) | **Portalzugang** |
| 3 | Build the **End room** (12 Eyes of Ender) | Opens the Dragon |
| 4 | Optional: *Ritualstätte* in the fortress, **Das verlorene Labor**, then **Der Wither** | The Wither is defeated |
| 5 | **Der Enderdrache** | The Dragon is down; the End city opens |
| 6 | **Endstadt** | The **pattern of the End**. With the patterns of the other two realms the journal shows the closing report: **vanilla complete** |

Anomalies (rare extra leads such as *Das Echo* or *Die Stille*) can appear in tier 3; they add to the overworld pattern and nothing else.

### 3.4 Between missions: the camp chores

| When | Do this |
| --- | --- |
| **After every success** | Look at the hall: the new loot is in the barrels. Your loadout is already back in its slots; swap what wore out. |
| **After a death** | Do the **recovery lead** first, with fresh gear: each failure makes the guards stronger. |
| **Every few missions** | Sell surplus to the Händler; buy a barrel or stack upgrade at the Lagerbuch; check the **journal** (J) for the next gate. |
| **When a plan arrives** | Build the workshop at the lectern's *Werkstätten* panel as soon as you have the materials. |
| **When you hold an enchanted item** | Start a research; read the **bestiary** (K) for what you met. |
| **When the gate list is full** | Upgrade at the campfire. |

### 3.5 Habits of a good player

* Keep the loadout light so a death costs little; the hall is safe, the loadout is not.
* Take one mission you can win rather than the next big one: aborting at the stone keeps everything.
* Read the file of a lead before a major operation; skip it for the first village.
* Do exploration leads early: they are the only ones that cannot fail you badly and they open the others.
* Watch the extraction cue; the beam appears only when you can leave, and the red beam means start again, not that the run is lost.

### 3.6 Where this plan is weak

From the audits: a first-time player is still told little about what to do first (the journal and the opening film help); the number of leads, the balance of the guards and the length of the middle game are untested; after tier 3 there is nothing to play for; research has no payoff beyond readable names.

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
