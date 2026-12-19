# Working notes (for Claude sessions)

Lean mode (agreed with the user): make the code change, `./gradlew compileJava --no-daemon -q 2>&1 | grep -E "error:" -A4`, run unit tests when logic changed, and stop. The user tests in game. No rig runs, no screenshots, no self-test unless asked. Read files by line range (Grep first). Keep reports short and say plainly what was not run.

## Build
- Compile check: `./gradlew compileJava --no-daemon -q`
- Full: `./gradlew test build --no-daemon -q` (about 3 min; run in background, wait for an `EXIT` line in the output file)
- Release zip holds the jar of DeutschQuest and, since 8.2.0, `folderimages-1.0.0.jar` (built with `./gradlew -p folderimages build`): `cd /home/user/deutschquest/out && zip -q -j deutschquest-<ver>.zip /home/user/dq-repo/build/libs/deutschquest-<ver>.jar /home/user/dq-repo/folderimages/build/libs/folderimages-1.0.0.jar`
- **Every release updates `docs/FEATURES.md`** (the living description of every feature and the ideal playthrough) in the same commit as the CHANGELOG entry; see its last section.
- Commits end with the two trailer lines from the session; no PR unless asked.

## Camp layout (version 11, `rogue/Camp.java`, `Hall.java`, `Market.java`)
- Dimension `deutschquest:camp`, ground y=64, core radius 34, tiers 1-5. Bump `Camp.VERSION` to rebuild existing camps.
- Einsatzzentrale: `acacia_house_medium_3` at (0,-22), front south. Lectern/cartography table set by `Rule.put` at template-local (4,2,3) / (8,2,3).
- Lagerhalle: `prison_large_1` at (24,13), front west (template door is east). Template-local coordinates: barrel wall x=5 (z 5-10, y 2-3), connector (5,2,7), terminal (6,2,7), book (8,2,5), smithing table (7,6,3), kennel bone block (13,10,7). World x = 32 - local x, world z = 20 - local z (180 degree turn). Use `Prefab.Placed.world(local)`.
- Market: `Market.X=25`, slots z = -8, -17, -26; only slot 0 is built (the Händler, tier 2+).
- Tom's wireless terminal: `Hall.noBeacon()` sets beacon level -1 and range 160 at server start.
- Coins HUD: `Net.Coins` packet, pushed once a second from `RogueEvents.pushCoins`, drawn by `client/CoinsHud`.

## Rig (only when asked)
Scratchpad `.../scratchpad/mc`: `run_rogue.sh` (self-test, or `-Ddq.probe.script='cmd:..;shot:name'`, one step per 50 ticks), `run_new.sh` (fresh 854x480 world). Copy the jar into `game/mods/` only when no rig runs. Screenshots land in `shots/rogue/screenshots/`.

## Standing rules
No player commands (op-only dev commands exist); no skip buttons; other mods stay user-installed; the mod makes no network calls (no AI service, no recording); German never changes mission difficulty; honest reporting.
