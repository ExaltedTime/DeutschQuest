# Loot nerf (data-driven)

The mod can lower the loot of chosen loot tables, vanilla or modded, without another mod (LootJS was considered and not needed; see MISSION_DESIGN.md, "Loot nerf"). One Forge global loot modifier, `deutschquest:loot_nerf` (`loot/LootNerf`, registered like `PiglinBarter`), applies **rule files**. A table that no rule names is returned untouched.

## Where the rules live

`data/<namespace>/loot_nerf/<name>.json`, read with the data packs and again on `/reload`. The mod ships one file, `data/deutschquest/loot_nerf/structure_chests.json`. A data pack (or another mod) can add files or replace ours by using the same path. Every file is checked when it is read: a file that is not valid JSON is logged and skipped; a rule that is not sound is logged (`[loot]` in the log, with the file name and the rule's number) and ignored, the other rules of the file still count. Nothing here can crash the game.

## Format

```json
{
  "comment": "free text, ignored",
  "placeholder": true,
  "rules": [
    {
      "tables": ["minecraft:chests/desert_pyramid", "minecraft:chests/ruined_portal"],
      "tableRegex": "minecraft:chests/(jungle_temple|igloo).*",
      "items": ["minecraft:diamond", "#forge:ingots", "@iceandfire"],
      "multiply": 0.7,
      "dropChance": 0.1
    }
  ]
}
```

| Field | Meaning |
|---|---|
| `placeholder` | Optional marker (default `false`) for amounts the author has not decided. Only shown in the log; it changes nothing. |
| `tables` | Exact loot table ids. A bare path (`chests/x`) means `minecraft:chests/x`. |
| `tableRegex` | A Java regular expression that must match the **whole** id (`namespace:path`). Use it for many tables at once. |
| `items` | Optional filter. Entries are item ids (`minecraft:diamond`), item tags (`#forge:ingots`) and whole mods (`@iceandfire`). A stack is touched if **any** entry matches. Left out: every item of the table. |
| `multiply` | Optional, default `1`, from `0` to `16`. The stack count is multiplied and rounded; the result is at least 1, never above the item's stack size. `0` removes the stack. |
| `dropChance` | Optional, default `0`, from `0` to `1`. Each matching stack is removed with this chance (one roll per stack and rule), before `multiply` is applied. |

A rule needs `tables` and/or `tableRegex` (both given: a table matches if either does) and has to change something (`multiply` other than 1, or a `dropChance`). Several rules may name the same table; they apply one after the other in file order (files in id order).

The nerf works on what a table has rolled, so it applies to every container that uses the table (a chest, a minecart, a bartering roll if someone names that table); it does not change the table's own files.

## The shipped rule set

`structure_chests.json`: the desert pyramid chest (`minecraft:chests/desert_pyramid`) and the ruined portal chests (`minecraft:chests/ruined_portal`, one table for all variants), `multiply` 0.7.

**The 0.7 is a placeholder.** The author has not decided how strong the nerf is; the file says so (`placeholder: true`, and a `comment`). To change it, edit `multiply` (or add `dropChance`) and nothing else needs to move.

Loot Integrations (a mod of the test set) adds modded items to structure loot. **Not checked:** whether it does so with a loot modifier or by editing tables, and in which order the modifiers run, so whether its items are scaled too is unknown. A rule with an `items` filter (`@modid`) can single them out once that is known.

## Tests

`LootRulesTest` covers parsing (also malformed files and rules), table matching (exact id, whole-id regex, other tables untouched) and the stack arithmetic (rounding, minimum 1, stack-size cap, drop chance), and checks that the shipped file is sound and names only the two tables. **Not unit-tested:** the real loot roll (`LootNerf.doApply` with a `LootContext`, item tags against the live registry) and the reload listener; they need a running game and have not been run.
