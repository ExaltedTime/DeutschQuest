# Backlog (decided, not yet built)

Features the author has asked for and wants **collected before they are built** ("wait until actually implementing it until we stack up a few features"). Nothing here is implemented. When a batch is built, each item moves to `CHANGELOG.md` and `docs/FEATURES.md`.

## Delete-all-worlds button (asked 2026-12-28)

A button in DeutschQuest that deletes every saved world at once (for resetting a test setup quickly).

Open questions, to ask before building:
* **Where:** the world-select screen, DeutschQuest's own main menu, or the options? (Suggestion: the world-select screen, next to the vanilla Delete button.)
* **Which worlds:** every world in the saves folder, or only worlds DeutschQuest knows (test worlds created in creative)? (Suggestion: all, but the confirmation shows the count.)
* **Safety:** it is irreversible. Suggestion: a confirmation that shows how many worlds and their total size, and needs the word `LÖSCHEN` typed in; worlds currently open are skipped; a setting to hide the button.
* **Backups:** vanilla keeps automatic backups in `backups/`; should those stay untouched? (Suggestion: yes.)

## Config option to turn off the enchantment glyphs (asked 2026-12-28)

"A config option to disable the enchanted book cypher": the tooltip lines of enchanted books and enchanted gear that show an unresearched enchantment as changing glyphs (`client/EnchantMask`, Minecraft's `alt` font, obfuscated) should be switchable off, so names and descriptions are readable without researching.

Reading of the request (to confirm): a setting `[rogue] hideUnresearched`, default `true` (today's behaviour). With `false` every enchantment shows its normal name on books, tooltips and the catalogue, with the German description; research stays in the game but only unlocks nothing visible. The enchantment itself works the same either way.
* **Open:** should `false` also make the catalogue ("Verzauberungskatalog") readable (today that is the separate `enchantBrowserAll`, which could then be folded into the new setting), and should the research lectern stay (as a pure collection) or be hidden?
* Where the code is: `client/EnchantMask` (tooltips; stays idle while the server sends no list of known enchantments), `rogue/EnchantBrowser` (catalogue), `Settings`/`DqConfig` for the setting, `docs/CONFIGURATION.md`.

## Compatibility with Reccomplex (found 2026-12-27; the author disabled Reccomplex on 2026-12-28, "don't worry about it")

DeutschQuest's `ChunkGeneratorMixin` redirects `Structure.generate` in `tryGenerateStructure`; Reccomplex 0.7.3.2 redirects the same call, so ours was skipped and, with `defaultRequire: 1`, the game failed to start. Not being fixed now. If another mod ever redirects that call, the same crash would return; the cheap protection is `require = 0` on that one hook.
