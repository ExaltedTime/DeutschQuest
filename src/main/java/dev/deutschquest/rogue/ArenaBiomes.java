package dev.deutschquest.rogue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.deutschquest.DeutschQuest;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Which biomes an expedition's structure may be set down in. The structure itself already names its own biomes; this file only narrows that choice, and never widens it.
 * {@code config/deutschquest/arena-biomes.json} (written on first start, read again whenever it changes, so an edit applies to the next expedition):
 * <pre>
 * { "rules": { "minecraft:village_plains": { "allow": ["minecraft:plains"], "deny": ["#minecraft:is_forest"] },
 *              "minecraft:*": { "deny": ["minecraft:snowy_plains"] } } }
 * </pre>
 * A key is a structure id, {@code namespace:*} for every structure of a mod, or {@code *}. {@code allow} (if present) lists the only biomes that may be used; {@code deny} lists
 * biomes that may not. Entries are biome ids or biome tags (with a leading {@code #}). Several matching keys all apply. If the rules would leave no biome at all, they are
 * ignored for that expedition (and the log says so), so a bad file can never make an expedition impossible.
 */
final class ArenaBiomes {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private record Rule(List<String> allow, List<String> deny) {}

    private static final Map<String, Rule> RULES = new HashMap<>();
    private static long loaded = Long.MIN_VALUE;

    private ArenaBiomes() {}

    static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("deutschquest").resolve("arena-biomes.json");
    }

    /** Reads the file (writing the empty example first if there is none) when it is new or has changed. */
    private static synchronized void load() {
        Path f = file();
        try {
            if (!Files.exists(f)) {
                Files.createDirectories(f.getParent());
                JsonObject o = new JsonObject();
                o.addProperty("_comment", "Narrows the biomes an expedition's structure is set down in (never widens them). Key: a structure id, 'namespace:*' or '*'. Each rule: allow = only these, deny = never these; biome ids or tags with a leading #. Example: \"minecraft:village_plains\": {\"deny\": [\"#minecraft:is_forest\"]}. Changes apply to the next expedition.");
                o.add("rules", new JsonObject());
                Files.writeString(f, GSON.toJson(o));
            }
            long stamp = Files.getLastModifiedTime(f).toMillis();
            if (stamp == loaded) {
                return;
            }
            RULES.clear();
            JsonObject rules = GSON.fromJson(Files.readString(f), JsonObject.class).getAsJsonObject("rules");
            if (rules != null) {
                for (var en : rules.entrySet()) {
                    JsonObject r = en.getValue().getAsJsonObject();
                    RULES.put(en.getKey(), new Rule(list(r.get("allow")), list(r.get("deny"))));
                }
            }
            loaded = stamp;
            DeutschQuest.LOGGER.info("[rogue] arena-biomes.json read: {} rules", RULES.size());
        } catch (IOException | RuntimeException e) {
            RULES.clear();
            loaded = Long.MIN_VALUE;
            DeutschQuest.LOGGER.warn("[rogue] arena-biomes.json could not be used ({}); the structures' own biomes are used", e.toString());
        }
    }

    private static List<String> list(JsonElement e) {
        List<String> out = new ArrayList<>();
        if (e instanceof JsonArray a) {
            a.forEach(x -> out.add(x.getAsString()));
        }
        return out;
    }

    private static boolean matches(String entry, Holder<Biome> b) {
        if (entry.startsWith("#")) {
            return b.is(TagKey.create(Registries.BIOME, new ResourceLocation(entry.substring(1))));
        }
        return b.unwrapKey().map(k -> k.location().toString().equals(entry)).orElse(false);
    }

    /** True if the biome may be used for this structure under the rules in the file. */
    static boolean allows(String structureId, Holder<Biome> b) {
        load();
        if (RULES.isEmpty()) {
            return true;
        }
        String ns = structureId.contains(":") ? structureId.substring(0, structureId.indexOf(':')) + ":*" : "*";
        for (String key : new String[] {structureId, ns, "*"}) {
            Rule r = RULES.get(key);
            if (r == null) {
                continue;
            }
            if (!r.allow().isEmpty() && r.allow().stream().noneMatch(e -> matches(e, b))) {
                return false;
            }
            if (r.deny().stream().anyMatch(e -> matches(e, b))) {
                return false;
            }
        }
        return true;
    }
}
