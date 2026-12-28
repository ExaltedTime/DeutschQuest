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

## Bestiary: ten entries per page, and "back" keeps the page (asked 2026-12-28)

Two changes to the bestiary list in `client/NotebookScreen`:
* **Ten entries per page.** Today the number of rows follows the window: `rows() = max(3, (bookH - 74) / 15)`, which is 9 at the largest book size (220 px high) and fewer in a small window. Wanted: 10. A fixed 10 would need the book taller (10 rows x 15 px + 74 = 224 px, 4 px more than the 220 px cap) or slightly tighter rows; a window too small for 10 rows would need a fallback (fewer rows, or scrolling).
* **Going back stays on the page you were on.** Today opening a chapter resets the list to page 1 (`update()` sets `listPage = 0` when the chapter changes), and "Inhalt" (back to the contents) shows the contents from page 1 again. Wanted: leave a chapter by "Inhalt" and the contents list is on the page where the chapter was; most likely also: open a chapter, go back, open it again, and it is on the page you left it.
* **Answered (2026-12-28):** it is the contents list: from the bestiary you open a specific mod, press back, and you always land on the first page of the contents. Wanted: you land on the page the mod was on. (Whether the position is kept after closing and reopening the book is not asked; default: only while the book is open.)

## Compatibility with Reccomplex (found 2026-12-27; the author disabled Reccomplex on 2026-12-28, "don't worry about it")

DeutschQuest's `ChunkGeneratorMixin` redirects `Structure.generate` in `tryGenerateStructure`; Reccomplex 0.7.3.2 redirects the same call, so ours was skipped and, with `defaultRequire: 1`, the game failed to start. Not being fixed now. If another mod ever redirects that call, the same crash would return; the cheap protection is `require = 0` on that one hook.
