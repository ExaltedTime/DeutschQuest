# Development

## Prerequisites

* JDK 17 or newer (the Gradle toolchain is Java 17; Gradle can fetch it).
* Network access for the first build (ForgeGradle downloads Minecraft, Forge and mappings; the compile-only integration jars come from Modrinth).
* Optional: Python 3 (data generators; `nbtlib` for structures), Node.js 20+ (test bots).

## Build

```bash
./gradlew build            # jar in build/libs/
./gradlew compileJava      # fast check
```

* `build/libs/deutschquest-<version>.jar` is the **reobfuscated** jar (SRG names) that you ship. `…-unobfuscated.jar` uses Mojang names and is only useful for inspection.
* Build setup: ForgeGradle **7** (`net.minecraftforge.gradle` `[7.0,8)`) with the `net.minecraftforge.renamer` plugin, Forge `1.20.1-47.4.29`, `mapping_channel=official` (Mojang names, so code in this repo
  uses `ServerPlayer`, `Component`, `ResourceLocation`, …). Gradle wrapper 9.8.2. These versions are set in `gradle.properties`.
* `build.gradle` raises `-Xmaxerrs` to 1000 (the default 100 hides the second page of errors).
* `fetchCompileLibs` downloads Waystones, Balm and Jade into `compile-libs/` (SHA-512 checked) before `compileJava`; they are `compileOnly` and never shipped.
  If a URL ever disappears, update the `compileLibs` map in `build.gradle`.
* Warnings about `ResourceLocation(String…)` being deprecated for removal come from Forge 47.4.29 and are harmless on 1.20.1.

`processResources` expands `${mod_id}`, `${mod_version}` and friends in `META-INF/mods.toml`; set them in `gradle.properties`.

## The dev environment and third-party mods

`./gradlew runClient` / `runServer` start the mod in ForgeGradle's dev environment, which runs with **Mojang names**. Published Forge mods are compiled to **SRG names**, so in the dev
environment most of them fail (for example FTB Library: "Mixin apply failed … could not find any targets matching m_135828_"). Therefore:

* The dev run is fine for the mod on its own.
* **Anything involving other mods must be tested on a real Forge install** (below), with the reobfuscated jar.

## Running a real test server

```bash
mkdir fgserver && cd fgserver
curl -O https://maven.minecraftforge.net/net/minecraftforge/forge/1.20.1-47.4.29/forge-1.20.1-47.4.29-installer.jar
java -jar forge-1.20.1-47.4.29-installer.jar --installServer
echo "eula=true" > eula.txt
mkdir mods && cp /path/to/build/libs/deutschquest-*.jar mods/
```

`server.properties`: `online-mode=false`, `server-port=25570` (what the bots expect). `ops.json`: add the player `Tester` with level 4 (the op bot).
Add `-Ddq.test=true` on its own line of `user_jvm_args.txt` (not on a `#` comment line). Send console commands through a FIFO:

```bash
mkfifo cmd.fifo
(tail -f cmd.fifo | bash run.sh --nogui > server.log 2>&1 &)
echo "forceload add 0 0" > cmd.fifo
```

Stop with `echo stop > cmd.fifo`. **Two servers on one world lock each other** (`session.lock`); kill the old Java process before starting a new one.

Drop other mods into `mods/` as needed (FTB Quests needs FTB Library, FTB Teams and Architectury; Waystones needs Balm). Libraries, mods and versions used so far:

| Mod | Version tested |
|---|---|
| Forge | 47.4.29 |
| FTB Quests / Library / Teams | 2001.4.22 / 2001.2.13 / 2001.3.2 (from maven.ftb.dev) |
| Architectury API | 9.2.14 |
| Waystones / Balm | 14.1.21 / 7.3.44 |
| Jade | 11.13.3 |

**Vanilla clients cannot join** a server that has Waystones, Balm, Jade or FTB loaded (they require Forge on the client), so the bots only work against DeutschQuest alone; use the simulated-player hooks for
the Waystones flow (see [TESTING.md](TESTING.md)).

## Regenerating data

| Generator | Writes | Run |
|---|---|---|
| `tools/quests/vanilla.py` + `quest_common.py` + `ftbgen2.py` + `chapters.py` + `build_progress.py` (+ `progress/*.txt`, `registry.json`) | `src/main/resources/ftbquests/parts.json` | `python3 tools/quests/ftbgen2.py` |
| `tools/quests/genbg.py` + `genbg_themes.py` | `assets/deutschquest/textures/quests/bg_*.png` | `python3 tools/quests/genbg.py` |
| `tools/content/names_de.py` | German structure and biome names (read by `build_progress.py` and the lore generator) | – |
| `tools/content/compat_hand2.py` | hand-written compat names for 8 mods | `python3 tools/content/compat_hand2.py <dir of lang_<ns>.json>` |
| `tools/lore/gen_modded_structures.py` | block of structure story entries in `lore/<modid>.tsv` | `python3 tools/lore/gen_modded_structures.py` |
| `tools/quests/vstruct.py` + `genstruct.py` + `structure_stories_extra.tsv` | `lore/deutschquest.tsv` (three own ruins + 24 vanilla structures, 62 entries), `structure_books.json` | `python3 tools/quests/genstruct.py` |
| `tools/structures/sg.py` + `build.py` | the three original `structures/*.nbt` | `pip install nbtlib && python3 tools/structures/build.py` |
| `tools/structures/variants.py` | `structures/<name>_1..5.nbt` and `worldgen/template_pool/*.json` | `cd tools/structures && python3 variants.py` |
| `tools/content/draft_structure_stories.py` | a *draft* of extra story entries from a Groq model (needs review; the shipped ones were written by hand) | `GROQ_API_KEY=… python3 tools/content/draft_structure_stories.py out.tsv targets.json` |

Both quest generators were verified to reproduce the committed files byte for byte.

**Important:** `QuestInstaller` skips rewriting if its stamp (`VERSION` + installed mods) is unchanged. When you change `parts.json`, **bump `QuestInstaller.VERSION`**, otherwise existing installs keep the old quests.

Other data (vocabulary, grammar, practice, story entries, contracts) is hand-maintained TSV; see [CONTENT.md](CONTENT.md). Malformed lines in story entries and external packs are logged at startup and skipped.

## Common tasks

**Mixins.** The jar carries one mixin config (`deutschquest.mixins.json`, in the manifest as `MixinConfigs`): `ChunkGeneratorMixin` and two accessors in `dev.deutschquest.mixin`. The build uses the Mixin annotation processor (`annotationProcessor 'org.spongepowered:mixin:0.8.7:processor'`) and Renamer's `enableMixinRefmaps` plus `mappings renamer.mixin.generatedMappings`, so the refmap in the finished jar maps the official names used in the source to the SRG names of the game (check with `unzip -p build/libs/deutschquest-<version>.jar deutschquest.refmap.json`). The development run configuration passes `--mixin.config`. Mixin classes must not be called from other code except the accessor interfaces. A mixin that fails to apply stops the game at start-up (`defaultRequire` 1), which is wanted: a silent failure would leave the structure guard half working.

**Add a setting.** Add a `public static` field to `Settings`, parse it in `Settings.load`, add it to the default JSON text, document it in `docs/CONFIGURATION.md`.

**Add a per-player field.** Add it to `PlayerData`, write it in `toNbt`, read it in `fromNbt` **with a default for old saves**.

**Add a question trigger.** Call `Quiz.ask(player, item, typed, introComponent, verdict -> …)` from an event. Check first that the player is not creative/spectating, and has no
question open (see `Moments.unavailable`). Call `Punish.onWrong(player, data, label)` on a wrong verdict if the trigger should punish.

**Add a story entry.** Add a line to `lore/<mod>.tsv` (and the mod id to `lore/index.txt`). The trigger ids are checked at server start.

**Add a quest.** Vanilla: add a tuple to `tools/quests/vanilla.py`; mod: add a line to `contracts/<mod>.tsv`; regenerate, bump `QuestInstaller.VERSION`, rebuild.

**Add a Forge event handler.** Put a `@SubscribeEvent` method in one of the handler classes registered in the `DeutschQuest` constructor (`Events`, `Moments`, `Fishing`). Interact events fire for both hands and on both sides.

## Release checklist

1. Update `mod_version` in `gradle.properties` and `CHANGELOG.md`.
2. If quest data changed, bump `QuestInstaller.VERSION`.
3. `./gradlew build`; start a real Forge server with the new jar (alone, then with FTB Quests and Waystones); run the bot scripts.
4. Check the server log for `ERROR` lines mentioning `deutschquest` and for `Lore`/`Packs` validation warnings.
5. Zip `build/libs/deutschquest-<version>.jar`.

## Conventions

* German UI strings go through `Msg.bi(german, english, colour)`: German text with the English as hover text.
* Mojang names everywhere; keep loader-specific lookups in `Platform`.
* Never reference client classes from common code; never reference an optional mod from common code except behind `Platform.isModLoaded`.
* No `System.out`; use `DeutschQuest.LOGGER`.
