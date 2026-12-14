# Reference modpack and how DeutschQuest treats each mod

This is the modpack DeutschQuest is developed against (Forge 1.20.1). Other mods stay installed by the player; DeutschQuest ships none of them. "Tested" means the mod's jar was loaded on a dedicated server together with DeutschQuest and the log was checked. **No mod below has been seen in a graphical client.** CurseForge-only mods could not be downloaded in the development environment, so they are listed as *untested*; their content is still covered if its ids were known (names and quests only reference ids from the mod's jar or lang files).

## Content mods (names, story entries, quests)

| Mod | Version | German labels | Quests / story | Punishment mobs | Notes |
|---|---|---|---|---|---|
| Alex's Caves | 2.0.2 | 405 names (`compat/alexscaves`) | 19 work orders, 8 story entries (`Tiefe` chapter) | Bombers and machines blocked | Caves are triggered by biome / advancement ids from the jar |
| Terramity | 0.9.8 | yes | 6 work orders, 3 story entries (`Abenteuer`) | `terramity:decoy` blocked | Four advancements of the mod (fairy, angel feather, opaline moonstone, ocarina) do not load in this version (their parent is a deleted element), so they have no quests |
| Cult of Azazel (`netherman`) | 1.1.4.12 | 106 names | 4 work orders, 3 story entries | all blocked (scripted fights) | |
| Legendary Creatures | 1.1.3.2 | yes | - | uses the generic filter | |
| Opposing Force | 2.0.3 | yes | - | uses the generic filter | |
| Piglet Structures | 2.954 (tested: 1.455) | yes | - | all blocked | structures only; version 2.954 untested |
| ISS: Magic From The East | 1.1.3 | yes | - | - | needs Iron's Spells |
| Scorched Guns | 0.5.5 | 27 names | chapter *Scorched Guns · Die Waffenschmiede* (115 advancement quests, 6 structures) | - | needs Framework (CurseForge-only); **untested on a server** |
| Flying Unicorns | 2.3 | yes (`in2bubble_flying_unicorns`) | - | - | |
| Corail Tombstone | 9.1.5 | yes | - | - | graves; DeutschQuest keeps its own death logic off |
| Relics | 0.8.0.13 | yes (items) | 5 work orders | - | earlier versions had quests only |
| Iron's Spells 'n Spellbooks | 3.16.4 | yes | yes | - | |
| Born in Chaos / Cataclysm / Mowzie's Mobs / Dungeon Crawl / Artifacts | 1.7.5 / 3.31 / 1.8.2 / 2.3.15 / see jar | yes | yes | filtered, see `docs/INTEGRATIONS.md` | |
| Sophisticated Backpacks / Storage | 3.26 / 1.5 | 52 / 59 names | - | - | the storage report reads their item handlers |
| Waystones (+ Balm) | 14.1.21 | 29 names | - | - | teleport requires a correct answer |

## Everything else in the list

| Group | Mods | Status |
|---|---|---|
| Quests | FTB Library, FTB Quests 2001.4.22, FTB Teams, Architectury | integrated; chapters written at start-up |
| Information | Jade 11.13.3, Jade Addons, JEI, JER, Better Advancements, Durability Tooltip, AppleSkin, Overflowing Bars, Pick Up Notifier, Explorer's Compass, Nature's Compass, Xaero's Minimap / World Map | Jade integrated (German name); tooltip mods show our German names; compasses and maps need no hook |
| Quality of life | Right Click Harvest, Easy Magic, Easy Shulker Boxes, Fast Workbench, Visual Workbench, Polymorph, Double Doors, Cut Through, Leaves Be Gone, Mouse Tweaks, Controlling, TrashSlot, ClientSort, Tom's Simple Storage, Not Enough Recipe Book | Right Click Harvest integrated; the others need no hook |
| Gameplay | Curios, Artifacts, Apothic Attributes, AttributeFix, Caelus API, Clumps, Placebo, Collective, Opposing Force | no code; content only where listed above |
| Performance | Embeddium, ImmediatelyFast, Dynamic FPS, EntityCulling, FerriteCore, ModernFix, Radium, Saturn, Fast Paintings, Smooth Boot, Neruina, spark, Chunky, Crash Assistant | client or server only; nothing to hook |
| Libraries | Balm, Citadel, Cloth Config, Configured, Cupboard, Framework, GeckoLib, GTBC's SpellLib, ISS lib, JamLib, LionfishAPI, MezzConfig, Moonlight, OctoLib, Patchouli, Player Animator, Puzzles Lib, Searchables, SuperMartijn642's Config Library | nothing to hook |
| World | Dungeon Crawl, Piglet, No Structure Overlap, Legendary Creatures, Born in Chaos, Cataclysm | structures show up in story entries and chest questions |
| Loot | Lootintegrations (base, Born in Chaos, Cataclysm, Dungeon Crawl, Piglet), RAR-Compat, SomakeSpells, T.O Magic 'n Extras | CurseForge-only; **untested**. Loot tables are read from the registry, so chest questions apply to them as long as the container uses a loot table |

The list the player gave also contains `DeutschQuest 3.0.0`; the current version is newer, replace the jar.

## Mods with a quest chapter (3.5.3)

The chapters follow the **current** mod list (checked again for 3.5.1: mods that are no longer in it, such as Farmer's Delight, the Let's Do mods, Biomes O' Plenty, Create-adjacent industry mods like Modern Industrialization, Ad Astra, Spectrum, Aether, Deeper and Darker, Galosphere, Better End, Mine Cells, Aquamirae, Illager Invasion, Friends & Foes, MR Dungeons, Mythic Metals, Immersive Aircraft and others, lost their chapters; their names, story entries and old work orders stay in the jar and load only when the mod is installed). See [QUESTBOOK.md](QUESTBOOK.md) for the table. Each mod below has its own chapter, or shares one with a mod that adds only a biome or two:

* **Natur und Landschaft:** Regions Unexplored, Species, Environmental, Fangs 'n Claws, and a group chapter for Windswept and Autumnity.
* **Magie und Mystik:** Hex Casting, Botania, Iron's Spells 'n Spellbooks (with ISS: Magic From The East), Malum, Forbidden & Arcanus, Biomancy, Under The Moon, Celestisynth.
* **Technik und Werkstatt:** Create, Industrial Foregoing, Scorched Guns (115 advancements, 6 structures), Cyberspace.
* **Abenteuer und Gefahr:** Mowzie's Mobs, Born in Chaos, Cataclysm, Terramity, Alex's Caves, Archie's Dinosaurs (`ec_ad`), Artifacts + Relics + Tombstone, Cult of Azazel + Dungeon Crawl + Call of Yucatan + Awesome Dungeon: The End, Threateningly Mobs + Caves and Creatures, Pact Magic (Otherverse), and a group chapter for Saloon and Majrusz's Enchantments.
* **Nether, Himmel und Ende:** Better Nether, Moog's Nether / Soaring / End Structures (three chapters), Eldritch End.
* **Bauwerke und Strukturen:** ATi Structures, AdoraBuild: Structures, Piglet Structures, Bloxy's Structures (9 structures, the Adventure Realm dimension, 14 mobs; the mod's single advancement is a credits entry and has no quest).

**In the list but without a chapter:**
* Libraries, performance, map, enchantment-helper and quality-of-life mods (Lootintegrations, Waystones with its own integration, Jade, and the rest) add nothing to learn from.
* Legendary Creatures and Opposing Force (its three advancements do not load in the game) add mobs or tweaks only; their names are covered in `compat/`.
* **Dropped from the pack (they do not fit the roguelite direction):** Aquaculture 2, Beautiful Enchanted Books, Easy Villagers, Stardew Fishing. Nothing in the code depends on them (vanilla fishing questions accept any rod). The word and contract files for Aquaculture and Stardew Fishing (`compat/`, `contracts/`) are still in the jar; they are read only when the mod is installed, so they do nothing now.
* **No jar available, so no data:** Curse Spells, Cosmic Entropy, Frozen Dominion, God Wand, Masik's Puzzle Dungeon, Oceanic Realms, Summonity, Celestial Core / Enchantments and Cult of Azazel: Wrath of Paimon (CurseForge-only or no version for 1.20.1 found). Their quests and names could be added when their ids are known.
* Scorched Guns needs Framework, which is CurseForge-only, so its chapter (and its 115 advancement ids) was **not** checked on a running server.

## Mods that hurt the game

* **No Structure Overlap 1.0 (remove it).** Measured on the test pack: with it, a 2,400 x 2,400 block area of a fresh world held 419 structures of 25 kinds; without it, 2,660 structures of 178 kinds. It also removed nearly all villages and the temples, outposts and shipwrecks of vanilla, and 61 of the 63 sites of DeutschQuest. Details in [INTEGRATIONS.md](INTEGRATIONS.md). DeutschQuest 3.6.0 has its own structure guard that only cancels structures whose pieces really touch (it keeps all 152 kinds of the test area and cuts the overlapping pairs from 119 to 28); it stays off while No Structure Overlap is installed.
