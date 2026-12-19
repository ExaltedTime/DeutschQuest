# Folder Images

A small client-side Forge 1.20.1 mod. Point it at a folder of pictures (png, jpg, bmp) and it shows them on:

* the start-up overlay (not the Forge screen while mods load, which no mod can replace),
* the main menu (other mods' main menus can call `Images.draw` themselves, see below),
* the other menus outside a world,
* the screens that load or leave a world.

The file names do not matter: any picture can show in any place. **Every visit picks again** (never the same picture twice in a row if the folder has more than one).
Pictures of any size and shape fit the screen with the chosen fit: `COVER` (fill, crop the overflow), `CONTAIN` (whole picture, black bars) or `STRETCH`.

## Settings

`config/folderimages-client.toml` (also editable in game with the Configured mod):

| Key | Meaning |
|---|---|
| `imageFolder` | The folder. A relative path starts at the game folder. Empty = off. |
| `imageFit` | `COVER`, `CONTAIN` or `STRETCH`. |

## For other mods

`dev.folderimages.Images` is the whole API: `draw(GuiGraphics, String slot, float alpha)` draws the picture of a place (`LOADING`, `TITLE`, `MENU`, `WORLD`) over the screen and returns false if there is none;
`skip(Class)` tells Folder Images not to draw a menu picture behind your own screen class. DeutschQuest uses both through reflection, so it needs no hard dependency.

## Build

```bash
./gradlew -p folderimages build      # from the repository root; the jar is folderimages/build/libs/folderimages-<version>.jar
```
