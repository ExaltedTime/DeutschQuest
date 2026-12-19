# Development

## Prerequisites

* JDK 21 (the Gradle toolchain; Gradle can fetch it).
* Network access for the first build (ForgeGradle downloads Minecraft, Forge and mappings; the compile-only integration jars come from Modrinth).
* Optional: Python 3 (data generators).

## Build

```bash
./gradlew build            # jar in build/libs/
./gradlew compileJava      # fast check
./gradlew -p folderimages build   # the separate mod Folder Images (folderimages/build/libs/)
```

* `build/libs/deutschquest-<version>.jar` is the **reobfuscated** jar (SRG names) that you ship. `…-unobfuscated.jar` uses Mojang names and is only useful for inspection.
* Build setup: ForgeGradle **7** (`net.minecraftforge.gradle` `[7.0,8)`) with the `net.minecraftforge.renamer` plugin, Forge `1.20.1-47.4.29`, `mapping_channel=official` (Mojang names, so code in this repo
  uses `ServerPlayer`, `Component`, `ResourceLocation`, …). Gradle wrapper 9.8.2. These versions are set in `gradle.properties`.
* `build.gradle` raises `-Xmaxerrs` to 1000 (the default 100 hides the second page of errors).
* `fetchCompileLibs` downloads Waystones and Balm into `compile-libs/` (SHA-512 checked) before `compileJava`; they are `compileOnly` and never shipped.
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

`server.properties`: `online-mode=false`, `server-port=25570` . Add yourself to `ops.json` with level 4 to use the test commands.
Add `-Ddq.test=true` on its own line of `user_jvm_args.txt` (not on a `#` comment line). Send console commands through a FIFO:

```bash
mkfifo cmd.fifo
(tail -f cmd.fifo | bash run.sh --nogui > server.log 2>&1 &)
echo "forceload add 0 0" > cmd.fifo
```

Stop with `echo stop > cmd.fifo`. **Two servers on one world lock each other** (`session.lock`); kill the old Java process before starting a new one.

Drop other mods into `mods/` as needed (Waystones needs Balm). Libraries, mods and versions used so far:

| Mod | Version tested |
|---|---|
| Forge | 47.4.29 |
| Waystones / Balm | 14.1.21 / 7.3.44 |

**Vanilla clients cannot join** a server that has Waystones or Balm loaded (they require Forge on the client); use a Forge client, or the in-game self-test (see [TESTING.md](TESTING.md)).

## Regenerating data

| Generator | Writes | Run |
|---|---|---|
| `tools/gen_book_layers.py` | the layer textures of the catalogue book | `python3 tools/gen_book_layers.py` |
| `tools/content/beast_facts.py` | `bestiary_facts.tsv` | `python3 tools/content/beast_facts.py` |

Everything else (missions, threats, `enchants.tsv`, the barter table) is hand-maintained; see [ROGUELITE.md](ROGUELITE.md) and [CAMPAIGN.md](CAMPAIGN.md).
Malformed lines are logged at startup.

## Common tasks

**Mixins.** The jar carries one mixin config (`deutschquest.mixins.json`, in the manifest as `MixinConfigs`): `ChunkGeneratorMixin` and two accessors in `dev.deutschquest.mixin`. The build uses the Mixin annotation processor (`annotationProcessor 'org.spongepowered:mixin:0.8.7:processor'`) and Renamer's `enableMixinRefmaps` plus `mappings renamer.mixin.generatedMappings`, so the refmap in the finished jar maps the official names used in the source to the SRG names of the game (check with `unzip -p build/libs/deutschquest-<version>.jar deutschquest.refmap.json`). The development run configuration passes `--mixin.config`. Mixin classes must not be called from other code except the accessor interfaces. A mixin that fails to apply stops the game at start-up (`defaultRequire` 1), which is wanted: a silent failure would leave the structure guard half working.

**Add a setting.** Add a `public static` field to `Settings`, parse it in `Settings.load`, add it to the default JSON text, document it in `docs/CONFIGURATION.md`.

**Add a per-player field.** Add it to `PlayerData`, write it in `toNbt`, read it in `fromNbt` **with a default for old saves**.

**Add a Forge event handler.** Put a `@SubscribeEvent` method in one of the handler classes registered in the `DeutschQuest` constructor (`Events`, `RogueEvents`, `Abilities`). Interact events fire for both hands and on both sides.

## Release checklist

1. Update `mod_version` in `gradle.properties` and `CHANGELOG.md`.
2. `./gradlew test build`; start a real Forge client or server with the new jar and run the in-game self-test (`[rogue-test] N passed, 0 failed`).
3. Check the log for `ERROR` lines mentioning `deutschquest` and for data validation warnings.
4. Zip `build/libs/deutschquest-<version>.jar`.

## Conventions

* German UI strings go through `Msg.bi(german, english, colour)`: German text with the English as hover text.
* Mojang names everywhere; keep loader-specific lookups in `Platform`.
* Never reference client classes from common code; never reference an optional mod from common code except behind `Platform.isModLoaded`.
* No `System.out`; use `DeutschQuest.LOGGER`.
