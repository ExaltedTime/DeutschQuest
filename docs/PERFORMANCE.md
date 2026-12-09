# Performance and memory

What was measured, what was not, and what to change. DeutschQuest itself is a small part of the pack's memory; most of it is the other mods and the loaded world.

## The "90% memory usage" message

The red message ("You reached 90% memory usage, showing leaking objects so far...") comes from **AllTheLeaks** (Memory Leak Fix), not from DeutschQuest. It is a memory warning with a list of object counts, not proof of a leak:

* `LevelChunk (minecraft): 1107` is the number of chunks held in memory, client and integrated server together, and it is **normal for this pack at render distance 6, not a sign of a leak**. An idle server of this pack with nobody online holds exactly **529 LevelChunks**: the 23 x 23 area around the world spawn that Minecraft 1.20.1 always keeps loaded. On top of that come about 225 chunks of the server's view of the player (render distance 6 plus its border) and about 169 on the client, which is roughly 920; the border and ticket chunks around it make up the rest. (An earlier version of this page called the number high and a possible leak. That was a wrong calculation: it left the spawn area out.)
* `ServerPlayer: 2` and `LocalPlayer: 3` are small counts. A third copy of a player can be one that is still on its way out after a respawn or a dimension change. They are worth watching (see the memory census below), not worth worrying about alone.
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

DeutschQuest 3.7.0 writes **`config/deutschquest/optimization-report.txt`** at every start. It lists which of these settings are off in your installation, so the list below is the same one with the reasons.

1. **ModernFix settings** (file `config/modernfix-mixins.properties`; add the line, restart the game). ModernFix is already in the pack, and these are its own switches that are off unless you turn them on:
   * `mixin.perf.remove_spawn_chunks=true`: stops keeping the 23 x 23 spawn chunks loaded, 529 of the 1,107 chunks in the screenshot and the same on every server start. Cost: mobs, farms and machines at the world spawn only run while someone is near.
   * `mixin.perf.dynamic_resources=true`: loads block and item models when they are first needed instead of all at start; the largest saving in a pack with 33,000 model files. Marked experimental by its author: look at the creative inventory and a few modded blocks afterwards, and remove the line if anything is missing.
   * `mixin.perf.dynamic_entity_renderers=true`: the same idea for entity models (this pack has many mob mods). Also experimental.
   * `mixin.perf.clear_mixin_classinfo=true`: frees the information the Mixin library keeps about every class. Can upset mods that apply mixins late, so play once after changing it.
   * FerriteCore (`config/ferritecore-mixin.toml`): `compactFastMap = true` is a more compact block-state representation, slightly slower according to FerriteCore's own comment.
   Already on by default and not worth touching: ModernFix's dynamic structure manager (structure templates), released proto-chunks, removed biome temperature cache, deduplications, and the leak fixes (`world_leaks`, `ender_dragon_leak`, `buffer_builder_leak`).
2. **Give the game a fixed, sensible amount of memory.** The warning at 90% of a 6 GB limit is at 5.4 GB. If the computer has 16 GB, 8 GB (`-Xmx8G`) gives room; with less, keep 6 GB and do 1. Use `-Xms` no higher than half of `-Xmx` so the game can give memory back. Java 17 flags that are safe for this kind of pack: `-XX:+UseG1GC -XX:MaxGCPauseMillis=100`. Do not give the game more than about 60% of the computer's RAM.
3. **Video settings that cost memory:** mipmap levels 4 → 2 (smaller atlases), biome blend 5 → 3, entity distance 100% → 75%, particles Minimal. Keep Embeddium, ImmediatelyFast, EntityCulling, FerriteCore, ModernFix, Radium, Saturn and Smooth Boot (do not add a second mod that does the same job; the report says if you did).
4. **Send me the memory census** if memory is still high after 1 and 2: the files `logs/deutschquest-memory-*.txt` (see below) say what the memory is made of on your machine, which is the one thing I could not measure here.
5. **Fewer or thinner structure mods** (only if the above is not enough). Each one costs a chapter in the quest book if removed. The mods with the most template data are listed above (Moog's Soaring and End Structures, Cataclysm, Bloxy's, ATi). Pick by what you miss least and say which; its quest chapter is removed with it. The saving is not measured on the client.
6. **Pre-generate nothing.** Chunky was used for the tests; for normal play do not pre-generate a large radius (every generated chunk takes disk and, when loaded, memory).

## What DeutschQuest 3.7.0 adds

### The optimization check (`optimization-report.txt`)

Runs on a background thread at start (and once more three minutes later) and changes nothing. It reports:

* which known performance mods are installed;
* two mods doing the same exclusive job (two chunk renderers, two Lithium ports);
* **places where two mods change the same method in ways that cannot both apply.** The mods' jars are read (mixin configs, the annotations of the mixin classes, the refmaps, so that names from different mods compare equal), and each mod's own mixin plug-in is asked whether it really applies that change, exactly as the game does. Several of these mods switch their changes off when they find the mod they overlap with (Saturn does for Radium and Memory Leak Fix, FerriteCore for Lithium, ModernFix for Radium and others), so a plain scan would raise false alarms;
* the **collisions Mixin itself logged** in this run (`Method overwrite conflict … Skipping method`): the first change is kept and the colliding one is skipped, so the feature of the skipped mod is missing;
* the memory-saving settings above that are off.

What it found on the reference pack with the real jars of Embeddium, ImmediatelyFast, EntityCulling, Dynamic FPS, Smooth Boot, Fast Paintings, FerriteCore, ModernFix, Radium, Saturn, Neruina, Memory Leak Fix and Dimension Leak Fix (the client-only ones were only read, not run): the pack starts without a crash, and the scan lists two overlaps, which are exactly the two that Mixin logs itself, both harmless: Radium's biome-temperature cache is skipped because ModernFix replaces the same method, and Radium's `SortedArraySet.removeIf` is skipped because ModernFix's chunk fix wrote first (the first change is kept, the second is dropped with a warning). Without the plug-in check the same scan lists four more overlaps (Saturn, FerriteCore, Radium on block-state and palette code) that the mods switch off themselves when they see each other; that is why the plug-ins are asked. AllTheLeaks, the mod behind your screenshot, is CurseForge-only and was not available to read.

Limits: it sees mixins, not other ways of changing the game, and says nothing about speed. A listed overlap is where to look when something breaks.

### The memory census (`logs/deutschquest-memory-*.txt`)

A diagnostic for exactly the case where memory is high and nobody knows why. It takes the JVM's own class histogram, inside the game, no tools needed (it costs one full garbage collection, a pause of a second or two) when

* the memory still in use after the last garbage collection stays at or above 80% of the limit (checked every 30 seconds, at most three times per run, 30 minutes apart; setting `memoryWatchPercent`), or
* 25 seconds after you left a world (client; setting `memoryWatchAfterLeaving`, at most once per 10 minutes): by then no world should be in memory, so a `ClientLevel`, `LocalPlayer`, `ServerLevel` or `ServerPlayer` that is still counted means a mod keeps a finished world alive, which is what fills memory over several visits. The log says so in a warning.

The file lists the counts that matter, the 25 biggest classes and the biggest modules. On the reference server, with nobody online, it reports 429 MB live, 529 LevelChunks and 5 ServerLevel objects (the dimensions). `/deutsch speicher` (operators) prints the one-line summary of both checks. Turn both off with `optimizationCheck` and `memoryWatch` in `settings.json`.

### Why no further fixes of our own

The measured contributors on the server were structure templates (about 110 MB), byte arrays, block-state data and class metadata, and on the client models and textures. ModernFix, FerriteCore and Saturn already cover each of them with switches, so rewriting them would be a worse copy: I had planned to evict structure templates and to shrink the spawn area myself and dropped both after finding `dynamic_structure_manager` (on) and `remove_spawn_chunks` (off by default) in the installed ModernFix. What was missing is knowing what is big on your machine, and that is what the census provides.

## What DeutschQuest does

* 3.6.1 closes the two places where DeutschQuest could have kept a finished world in memory: a player object stored across a respawn, and the structure guard's working data on a world-generation thread (it could stay behind if the generator threw an error). Both are now weak references. I found no evidence that either was the cause of the screenshot, and I could not run a client to check.

* 3.6.0 keeps the structure ledger as plain boxes (about 0.5 KB per structure, so 100,000 structures would be about 55 MB, and it is saved per dimension), 3.6.1 limits the cache of predicted landmarks to 4,096 entries.
* The quest book backdrops are 46 pictures of 1024 x 640 pixels. A texture is loaded when its chapter is first opened and stays loaded, so opening every chapter costs about 120 MB of graphics memory (video memory rather than the Java heap). If that matters, open fewer chapters, or ask for smaller backdrops (they would be less sharp).
