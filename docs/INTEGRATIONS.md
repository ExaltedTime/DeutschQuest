# Integrations

| Mod | Status | What it does |
|---|---|---|
| Waystones (+ Balm) | integrated | Teleports work normally in the camp and are blocked on expeditions |
| Adorabuild structures | read at runtime | The camp's houses are taken from its templates and re-skinned to one palette; without it the camp is built from simple fallbacks |
| Tom's Simple Storage, Sophisticated Storage | integrated | The storage hall's network and barrels; their key recipes are removed (`lockStorageRecipes`) and handed out as the camp grows |
| Corail Tombstone | no code | Not involved: death on an expedition is handled by this mod |
| Enchantment mods | read from the registries | Every registered enchantment shows up in the catalogue and can be researched; mods' own descriptions are used when they have them |
| Easy Magic, Pick Up Notifier, Better Advancements, Xaero's Minimap / World Map, performance and library mods | nothing to hook | Standard events only |

## Waystones

`WaystonesCompat.init()` runs only if both `waystones` and `balm` are loaded. It registers one Balm event handler, `WaystoneTeleportEvent.Pre`: for a player in an expedition dimension the event is cancelled and the player is told that waystones do not work there. Everywhere else, including the camp, Waystones behaves as it does without this mod.

## Adding an integration

1. Make the other mod a compile-only dependency (see `build.gradle` and `compile-libs/`).
2. Touch its classes only from a class that is loaded when the mod is present (check with `Platform.isModLoaded`).
3. Prefer a standard Forge event over a mixin.
4. Test on a real server with the real mod (the dev environment cannot run most third-party Forge mods; see DEVELOPMENT.md).

## No Structure Overlap (not compatible with a big modpack)

The mod (`nostructureoverlap` 1.0) mixes into `Structure.generate`. Before a structure is placed it looks at every structure it has already allowed (one global set, with no dimension in it, cleared only when a level unloads) and cancels the new one if **a structure of a different id** lies within 160 blocks horizontally. The vertical check (40 blocks) compares an invented height (minimum build height + 64), so it never separates anything. With a hundred and more structure kinds, nearly every position is within 160 blocks of another kind, so the first structures win and the rest vanish. The set also grows with every structure and is scanned in full for each new candidate. It has no configuration.

**Measured** (same seed, 22,800 chunks of the overworld pre-generated with Chunky, structure starts counted from the region files; test pack plus ATi, AdoraBuild, Moog's, Awesome Dungeon: The End and Call of Yucatan):

| | With the mod | Without |
|---|---|---|
| Structure starts | 419 | 2,660 |
| Different structures | 25 | 178 |
| Vanilla villages / outposts / shipwrecks / ocean ruins / ancient cities | 0 / 0 / 0 / 0 / 0 | 7 / 1 / 11 / 15 / 2 |
| Vanilla mineshafts | 6 | 110 |
| AdoraBuild / Moog's Soaring | 0 / 0 | 52 / 16 |

It also removes the structures that expedition missions are built from. **Recommendation: remove the mod** and use DeutschQuest's own structure guard (next section). DeutschQuest logs a warning at start-up when the mod is installed, and keeps its guard off while it is there.

## Structure guard (3.6.0)

Without No Structure Overlap, structures from different mods can grow into each other. In the measured area (same seed and pack as above, 22,201 chunks, 2,004 structures of 152 kinds) 119 pairs of structures had pieces on the same blocks, mostly underground (Terramity shrines with fairy fountains, mineshafts and Netherman mazes; Alex's Caves cabins with mineshafts and dungeons). The guard removes most of them and keeps every kind.

**What it does.** A mixin on `ChunkGenerator` (`ChunkGeneratorMixin`) wraps the call `Structure.generate` inside `tryGenerateStructure`. `worldgen.StructureGuard` then looks at the new structure's pieces:

1. It compares the box of every piece (plus one block of clearance, all three axes) with the pieces of the structures already kept in this dimension (`worldgen.Ledger`, a grid of 64-block cells; stored in `data/deutschquest_structures.dat` of the dimension on every save, read again when the level loads).
2. If they touch, the **rarer kind wins** (`Tiers`): a *landmark* is never cancelled; a kind of which fewer than five have been kept in the dimension is never cancelled for touching a commoner one; otherwise the structure that was generated first stays and the new one is dropped (the game then simply has no structure there; `/locate` and the quest book skip it).
3. A landmark can be generated *after* the common structure that stands where it will go, and the common one cannot be removed then. So before a non-landmark is accepted, the guard asks every landmark placement (`StructurePlacement` of the set: random spread, concentric rings, or any custom type through `isStructureChunk`) for its next points within 160 blocks and, where the biome fits, **runs the landmark's own generator for that chunk** (the game's selection loop, copied, with the same seed, so it gets the result the game will get later; remembered per point). If the predicted pieces would touch the new structure, the new structure gives way.

**What is a landmark.** A set whose placement area (`spacing² / frequency`, in chunks) is at least `structureGuardLandmarkArea` (900), strongholds (concentric rings), and anything matching `structureGuardLandmarks` (villages, ancient city, mansion, ocean monument, pillager outpost, fortress, bastion, end city, trail ruins, `deutschquest:*`, `cataclysm:*`). Areas below 150 are *common* (ruins, shrines, cabins), the rest in between.

**Measured** (seed 424242, radius 1000 around 0,0 with Chunky, same jars, region files read afterwards; `tools` scripts in the session notes of 3.6.0, see TESTING.md):

| | No guard | With guard |
|---|---|---|
| Structure starts | 2,004 | 1,912 |
| Different kinds | 152 | 152 |
| Kinds with at most 5 structures: starts | 188 | 183 |
| Landmarks (villages, ancient cities, ...) | 2 + 1 + 2 + 38 | the same |
| Pairs of structures with pieces on the same blocks | 119 | 28 |
| Cancelled | – | 132 for touching, 40 for lying where a landmark is due |
| 28 let through | – | rarer structures that overlapped a commoner one that was already there |

Opening the world again remembered all 1,912; extending the area to radius 1160 gave 2,484 structures of 177 kinds and 50 overlapping pairs in total. World generation was not slower (7:41 without, 6:45 with the guard for the same 16,129 chunks).

**Limits.** The 28 remaining pairs are mostly a scarce kind that came after a commoner one (the commoner cannot be removed once stored). A structure whose pieces are generated later than the start (a few mods) is compared by the pieces it has at start. Structures that exist before the guard was installed are not in the ledger. Mods that call `Structure.generate` themselves instead of going through the chunk generator are not seen. The biome test for a predicted landmark is approximate (the biome in the middle of the chunk, at y 64 and y -16); a landmark that would not really have appeared can still make a common structure give way.

**Settings** are listed in CONFIGURATION.md (`structureGuard*`). `-Ddq.test=true` adds the cancelled kinds to the log line written when the level unloads.
