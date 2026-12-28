# Backlog (decided, not yet built)

Features the author has asked for and wants **collected before they are built** ("wait until actually implementing it until we stack up a few features"). Nothing here is implemented. When a batch is built, each item moves to `CHANGELOG.md` and `docs/FEATURES.md`.

## Delete-all-worlds button (asked 2026-12-28)

A button in DeutschQuest that deletes every saved world at once (for resetting a test setup quickly).

Open questions, to ask before building:
* **Where:** the world-select screen, DeutschQuest's own main menu, or the options? (Suggestion: the world-select screen, next to the vanilla Delete button.)
* **Which worlds:** every world in the saves folder, or only worlds DeutschQuest knows (test worlds created in creative)? (Suggestion: all, but the confirmation shows the count.)
* **Safety:** it is irreversible. Suggestion: a confirmation that shows how many worlds and their total size, and needs the word `LÖSCHEN` typed in; worlds currently open are skipped; a setting to hide the button.
* **Backups:** vanilla keeps automatic backups in `backups/`; should those stay untouched? (Suggestion: yes.)

## Compatibility with Reccomplex (found 2026-12-27, waiting for the author's answer)

DeutschQuest's `ChunkGeneratorMixin` redirects `Structure.generate` in `tryGenerateStructure`; Reccomplex 0.7.3.2 redirects the same call, so ours is skipped and, with `defaultRequire: 1`, the game fails to start. Planned: make the hook optional and move the structure review to a call Reccomplex does not touch. Open: whether Reccomplex stays in the author's pack, and a crash report to confirm the cause.
