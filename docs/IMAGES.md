# Your own pictures for the loading and menu screens

Set `[rogue] imageFolder` in `config/deutschquest/settings.toml` (or in game with the Configured mod) to a folder. A relative path starts at the game folder. Put pictures in it, named by where they should appear:

| File name starts with | Where it appears |
| --- | --- |
| `loading` | The game's loading overlay: shown on a resource reload (F3+T, changing a resource pack) and for the last moment of the start-up. The picture fades out together with the overlay. It does **not** replace the long red Forge screen that is up while the mods load: that window belongs to Forge's early display, which starts before any mod and cannot be changed from a mod. |
| `title` | The main menu of DeutschQuest (instead of the panorama). Only with `customTitleScreen = true`. |
| `menu` | The background of all other menus outside a world (world list, options, multiplayer ...). |
| `world` | The screens that load or leave a world ("Welt wird geladen", "Gelände wird geladen", saving). Without a `world` file the `menu` picture is used there. |

* Formats: png, jpg/jpeg, bmp. At most 64 MB and 8192 pixels on a side per file; bigger files are skipped with a line in the log (`[images]`).
* Several files per name (`loading_1.png`, `loading_2.jpg`, `loading-night.png`): one is picked at random per slot and start. Changes in the folder need a restart.
* **Any window size or shape:** `imageFit` decides. `COVER` (default) fills the screen and crops what does not fit, from the middle, so a wide picture on a tall window loses its sides; `CONTAIN` shows the whole picture with black bars; `STRETCH` fills the screen and distorts. The picture is laid on the game's GUI area, so the GUI scale does not matter. Pictures with the aspect ratio of the largest window you use crop the least.
* Not covered: the Forge early display while the mods load (see the `loading` row), and the in-world camp panels.
