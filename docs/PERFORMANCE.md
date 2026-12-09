# Performance and memory

What was measured, what was not, and what to change. DeutschQuest itself is a small part of the pack's memory; most of it is the other mods and the loaded world.

## The "90% memory usage" message

The red message ("You reached 90% memory usage, showing leaking objects so far...") comes from **AllTheLeaks** (Memory Leak Fix), not from DeutschQuest. It is a memory warning with a list of object counts, not proof of a leak:

* `LevelChunk (minecraft): 1107` is the number of chunks held in memory. A square of chunks around you has `(2r+1)²` chunks: render distance 16 is 1,089 (the client's copy plus the integrated server's own chunks put it in this range). That is the loaded world, not a leak.
* `ServerPlayer: 2` and `LocalPlayer: 3` are tiny counts (a player object or two lingering from a respawn or dimension change); they are not what fills 5 GB. If those counts keep growing over a long session, that would be worth a report to the mod that holds them.
* The message appears when usage reaches 90% of the memory the game was given. So it says "this pack needs more headroom than it has", which is the same as "it uses too much".
* The mod has a setting `memoryUsageWarningPercentage` (0 turns the warning off). That hides the message, not the memory use.

I could not run a client, so the figures B / C / Diff on the screen could not be reproduced here.

## What was measured (dedicated server, 79 mods, 6 GB limit, heap after a full garbage collection)

| | Heap |
|---|---|
| Whole pack without DeutschQuest | 854 MB |
| With DeutschQuest 3.6.0 | 867 MB (DeutschQuest: about 13 MB, 1.5%; its 5,536 words, 1,496 exercises and 486 story entries are under 0.5 MB, the structure ledger of 1,914 structures about 1 MB) |
| After pre-generating 22,201 chunks (radius 1000), then collected | 1,016 MB |

* Loaded structure templates are the biggest single block on the server: 2.3 million block entries and as many positions, about **110 MB (13%)**. The jars with the most template data are Moog's Soaring Structures (31 MB of NBT), L_Ender's Cataclysm (23 MB), Bloxy's Structures (17 MB), ATi Structures (12 MB) and Moog's End Structures (10 MB). In single player this sits in the same JVM as the client.
* Class metadata (Metaspace) is 221 MB: that is the number of mods, not the content.

On the **client**, what is added is baked models, textures and the chunk renderer. Counted from the jars (148 mods, some of which may not be in your current list): 33,000 model files with 56,000 block-state variants, 159 MB of atlas textures (uncompressed, with mipmaps) and 160 MB of entity textures. Models are the largest part of the heap. Heaviest by model files and variants: Create (2,684 / 8,231), Better End (2,935 / 6,952), Regions Unexplored (2,296 / 5,139), Better Nether (2,149 / 4,860), Botania (2,311 / 3,244), Vanilla Backport (1,289 / 3,447), Windswept (1,024 / 2,906), Alex's Caves (1,284 / 2,342), Malum (1,159 / 2,449). By texture memory: Piglet Structures, Scorched Guns, Caves and Creatures, Terramity (12 to 17 MB each); by entity textures: Alex's Caves 46 MB, Cataclysm 36 MB, Cult of Azazel 23 MB.

**Not measured:** the real client heap, the frame rate, and the effect of any of the changes below on it. The figures above say where the weight is; the savings below are expectations, to be checked with F3 (memory line) or `/spark heapsummary`.

## What to change, in the order of expected effect

1. **Render distance 16 → 10, simulation distance 10 → 6** (Video Settings, or `renderDistance:10` and `simulationDistance:6` in `options.txt`). Chunks held drop from 1,089 to 441 on the client (-60%), and the integrated server loads, ticks and generates fewer chunks, which is also where most CPU goes in a pack with this many structure mods. This is the one change whose effect can be calculated.
2. **ModernFix dynamic resources.** ModernFix is already in the pack. In `config/modernfix-mixins.properties` add `mixin.perf.dynamic_resources=true` (restart). It loads block and item models when they are needed instead of baking all of them at start, which is aimed at exactly this situation (tens of thousands of models). It is marked experimental and has known incompatibilities with some mods that touch models, so after enabling it look at the creative inventory and a few modded blocks, and switch it off again if anything is missing or wrongly drawn.
3. **Give the game a fixed, sensible amount of memory.** The warning at 90% of an 6 GB limit is at 5.4 GB. If the computer has 16 GB, 8 GB (`-Xmx8G`) gives room; with less, keep 6 GB and do 1 and 2. Use `-Xms` no higher than half of `-Xmx` so the game can give memory back. Java 17 flags that are safe for this kind of pack: `-XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication`. Do not give the game more than about 60% of the computer's RAM.
4. **Video settings that cost memory:** mipmap levels 4 → 2 (smaller atlases), biome blend 5 → 3, entity distance 100% → 75%, particles Minimal. Keep Embeddium, ImmediatelyFast, EntityCulling, FerriteCore, ModernFix, Radium, Saturn and Smooth Boot (they are already in the list; do not add a second mod that does the same job).
5. **Check for a second memory warner.** AllTheLeaks, MemorySweep and DimensionLeakFix do related jobs; one is enough.
6. **Fewer or thinner structure mods** (only if 1 to 3 are not enough). Each mod below costs a chapter in the quest book if removed. The mods with the most template data are listed above (Moog's Soaring and End Structures, Cataclysm, Bloxy's, ATi). Pick by what you miss least and say which; its quest chapter is removed with it. This was not measured on the client, so the saving is unknown.
7. **Pre-generate nothing.** Chunky was used for the tests; for normal play do not pre-generate a large radius (every generated chunk takes disk and, when loaded, memory).

## What DeutschQuest does

* 3.6.0 keeps the structure ledger as plain boxes (about 0.5 KB per structure, so 100,000 structures would be about 55 MB, and it is saved per dimension), 3.6.1 limits the cache of predicted landmarks to 4,096 entries.
* The quest book backdrops are 46 pictures of 1024 x 640 pixels. A texture is loaded when its chapter is first opened and stays loaded, so opening every chapter costs about 120 MB of texture memory. If that matters, open fewer chapters, or ask for smaller backdrops (they would be less sharp).
