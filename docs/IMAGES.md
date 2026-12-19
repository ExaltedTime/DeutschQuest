# Your own pictures for the loading and menu screens

Set `[rogue] imageFolder` in `config/deutschquest/settings.toml` (or in game with the Configured mod) to a folder. A relative path starts at the game folder. Put pictures in it. **The file names do not matter**: any picture can show up on any of the places below, and each place picks one at random. **Every visit picks again** (since 8.1.0): a place that was not shown for a moment (the title screen after you leave a world, a menu you open again, the next loading screen) shows a different picture from the one it showed last time, as long as the folder has more than one. Until then it picked once per game session and kept the same picture. At most a handful of pictures are kept in memory.

| Place | What it is |
| --- | --- |
| Loading overlay | The game's loading overlay: shown on a resource reload (F3+T, changing a resource pack) and for the last moment of the start-up. The picture fades out together with the overlay. It does **not** replace the long red Forge screen that is up while the mods load: that window belongs to Forge's early display, which starts before any mod and cannot be changed from a mod. |
| Main menu | The main menu of DeutschQuest (instead of the panorama). Only with `customTitleScreen = true`. |
| Other menus | The background of all other menus outside a world (world list, options, multiplayer ...). |
| World screens | The screens that load or leave a world ("Welt wird geladen", "Gelände wird geladen", saving). |

* Formats: png, jpg/jpeg, bmp. At most 64 MB and 8192 pixels on a side per file; bigger files are skipped with a line in the log (`[images]`).
* Each place picks one file when it is first needed and keeps it until the game restarts or the resources reload, so the places usually differ when the folder has several pictures; with one picture in the folder, every place shows it. A picture is held in memory once, however many places show it. Changes in the folder need a restart.
* **Any window size or shape:** `imageFit` decides. `COVER` (default) fills the screen and crops what does not fit, from the middle, so a wide picture on a tall window loses its sides; `CONTAIN` shows the whole picture with black bars; `STRETCH` fills the screen and distorts. The picture is laid on the game's GUI area, so the GUI scale does not matter. Pictures with the aspect ratio of the largest window you use crop the least.
* Not covered: the Forge early display while the mods load, and the in-world camp panels.
