# Your own pictures for the loading and menu screens (the mod "Folder Images")

Since 8.2.0 this is a **separate mod**, `folderimages-1.0.0.jar` (source in the folder `folderimages/` of the repository, its own Gradle build, package `dev.folderimages`). Put the jar in `mods/` next to DeutschQuest.
It is client-only (a server does not need it, and a server that has it does not make clients install it). DeutschQuest works without it; then the loading screen and the title screen simply have no picture. Any other mod's screens get the pictures too.

Set `imageFolder` in `config/folderimages-client.toml` (or in game with the Configured mod) to a folder. A relative path starts at the game folder. Put pictures in it. **The file names do not matter**: any picture can show up on any of the places below, and each place picks one at random.
**Every visit picks again**: a place that was not shown for a moment (the title screen after you leave a world, a menu you open again, the next loading screen) shows a different picture from the one it showed last time, as long as the folder has more than one. At most six pictures are kept in memory.

> **Coming from 8.1.0 or older:** the settings `[rogue] imageFolder` and `imageFit` in `config/deutschquest/settings.toml` are no longer read. Set the folder again in `config/folderimages-client.toml`.

| Place | What it is |
| --- | --- |
| Loading overlay | The game's loading overlay: shown on a resource reload (F3+T, changing a resource pack) and for the last moment of the start-up. The picture fades out together with the overlay. It does **not** replace the long red Forge screen that is up while the mods load: that window belongs to Forge's early display, which starts before any mod and cannot be changed from a mod. |
| Main menu | The main menu of DeutschQuest (instead of the panorama; only with `customTitleScreen = true` in DeutschQuest's settings). DeutschQuest tells Folder Images to leave its own screen alone and draws the picture itself. |
| Other menus | The background of all other menus outside a world (world list, options, multiplayer ...). |
| World screens | The screens that load or leave a world ("Welt wird geladen", "Gelände wird geladen", saving). |
| DeutschQuest's loading screen | The screen at login and at the start and end of an expedition (since 8.1.0) shows a picture behind its veil, when Folder Images is installed. |

* Formats: png, jpg/jpeg, bmp. At most 64 MB and 8192 pixels on a side per file; bigger files are skipped with a line in the log (`[images]`).
* A picture is held in memory once, however many places show it. Changes in the folder need a restart.
* **Any window size or shape:** `imageFit` decides. `COVER` (default) fills the screen and crops what does not fit, from the middle; `CONTAIN` shows the whole picture with black bars; `STRETCH` fills the screen and distorts. The picture is laid on the game's GUI area, so the GUI scale does not matter.
* Not covered: the Forge early display while the mods load, and the in-world camp panels.
* For other mods: `dev.folderimages.Images.draw(GuiGraphics, "loading"|"title"|"menu"|"world", alpha)`, `skip(Class<? extends Screen>)`, `skipped(Screen)`. DeutschQuest reaches it by reflection (`client/Pictures`), so it needs no dependency.
