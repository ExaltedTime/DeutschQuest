package dev.deutschquest;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

/** Test aid (-Ddq.test=true): checks that every id used by the bundled quests exists in this game. */
final class QuestCheck {
    private QuestCheck() {}

    static void run(MinecraftServer server) {
        int bad = 0;
        int checked = 0;
        try (var in = QuestCheck.class.getResourceAsStream("/ftbquests/parts.json")) {
            JsonObject parts = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Pattern pat = Pattern.compile("(item|entity|biome|structure|dimension|advancement): \"([a-z0-9_.-]+:[a-z0-9_./-]+)\"|id: \"([a-z0-9_.-]+:[a-z0-9_./-]+)\", Count");
            for (JsonElement g : parts.getAsJsonArray("groups")) {
                JsonObject go = g.getAsJsonObject();
                String mod = go.get("mod").getAsString();
                if (!(mod.equals("minecraft") || mod.equals("deutschquest") || Platform.isModLoaded(mod))) {
                    continue;
                }
                for (JsonElement q : go.getAsJsonArray("quests")) {
                    Matcher m = pat.matcher(q.getAsString());
                    while (m.find()) {
                        String kind = m.group(1) != null ? m.group(1) : "item";
                        ResourceLocation id = new ResourceLocation(m.group(2) != null ? m.group(2) : m.group(3));
                        checked++;
                        boolean ok = switch (kind) {
                            case "item" -> BuiltInRegistries.ITEM.containsKey(id);
                            case "entity" -> BuiltInRegistries.ENTITY_TYPE.containsKey(id);
                            case "biome" -> server.registryAccess().registryOrThrow(Registries.BIOME).containsKey(id);
                            case "structure" -> server.registryAccess().registryOrThrow(Registries.STRUCTURE).containsKey(id);
                            case "dimension" -> server.levelKeys().stream().anyMatch(k -> k.location().equals(id));
                            default -> server.getAdvancements().getAdvancement(id) != null;
                        };
                        if (!ok) {
                            bad++;
                            DeutschQuest.LOGGER.warn("[questcheck] unknown {} {} (group {})", kind, id, mod);
                        }
                    }
                }
            }
        } catch (Exception e) {
            DeutschQuest.LOGGER.warn("[questcheck] failed: {}", e.toString());
        }
        DeutschQuest.LOGGER.info("[questcheck] {} ids checked, {} unknown", checked, bad);
    }
}
