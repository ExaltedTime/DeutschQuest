package dev.deutschquest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerPlayer;

/**
 * A learning profile that follows the player from world to world (same game folder). What has been learned lives in the world's save, so a new world
 * would start from nothing; this keeps a copy per player UUID in {@code config/deutschquest/profile/} and merges it back in on login.
 *
 * <p>Carried: the vocabulary and exercise cards (box, due time, right and wrong counts), the adaptive skill model, the modded names already asked about,
 * the story entries (Fundstücke) already shown, totals and best streak, and (only into a world where the player has not answered anything yet) the
 * study preferences. A story entry such as the one for the first artifact would otherwise come back in every new world, which is just repetition.
 * Not carried: scenarios, structures visited (each instance tells its own story), the stamp.
 *
 * <p>Merging is a union: a card present on both sides keeps the side with more answers, so two worlds played in turn do not overwrite each other.
 * Switch off with {@code crossWorldProfile: false}.
 */
public final class CrossWorld {
    static final int VERSION = 1;
    private static final long SAVE_EVERY_TICKS = 6000; // five minutes

    private CrossWorld() {}

    // ------------------------------------------------------------------ pure part (no game classes needed)

    /** What a player's data looks like as a profile. */
    static JsonObject export(PlayerData d) {
        JsonObject o = new JsonObject();
        o.addProperty("v", VERSION);
        JsonObject cards = new JsonObject();
        d.cards.forEach((id, c) -> {
            JsonArray a = new JsonArray();
            a.add(c.box);
            a.add(c.due);
            a.add(c.right);
            a.add(c.wrong);
            cards.add(id, a);
        });
        o.add("cards", cards);
        o.addProperty("learning", d.learning.toJson());
        o.addProperty("learningV", dev.deutschquest.learning.LearningData.VERSION);
        o.addProperty("evidence", evidence(d.learning));
        JsonArray seen = new JsonArray();
        d.seenMods.forEach(seen::add);
        o.add("seenMods", seen);
        JsonArray lore = new JsonArray();
        d.lore.forEach(lore::add);
        o.add("lore", lore);
        JsonArray loreQs = new JsonArray();
        d.loreQs.forEach(loreQs::add);
        o.add("loreQs", loreQs);
        o.addProperty("totalRight", d.totalRight);
        o.addProperty("totalWrong", d.totalWrong);
        o.addProperty("bestStreak", d.bestStreak);
        JsonObject prefs = new JsonObject();
        prefs.addProperty("levelMin", d.levelMin);
        prefs.addProperty("levelMax", d.levelMax);
        prefs.addProperty("grammarShare", d.grammarShare);
        prefs.addProperty("hardQuestions", d.hardQuestions);
        prefs.addProperty("punishLevel", d.punishLevel);
        prefs.addProperty("autoMinutes", d.autoMinutes);
        prefs.addProperty("dailyGoal", d.dailyGoal);
        o.add("prefs", prefs);
        return o;
    }

    static int evidence(dev.deutschquest.learning.LearningData l) {
        int n = 0;
        for (var s : l.skills().values()) {
            n += s.evidenceCount;
        }
        return n;
    }

    private static int answers(int[] c) {
        return c[2] + c[3];
    }

    /** The card to keep when two sides know the same one: more answers wins, then the higher box. */
    private static boolean firstWins(int[] a, int[] b) {
        if (answers(a) != answers(b)) {
            return answers(a) > answers(b);
        }
        return a[0] >= b[0];
    }

    private static int[] card(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        return new int[] {a.get(0).getAsInt(), 0, a.get(2).getAsInt(), a.get(3).getAsInt()};
    }

    /** Merges two profiles (for writing: what is in the file plus what this world knows). Unknown ids are kept, so an older game version loses nothing. */
    static JsonObject merge(JsonObject file, JsonObject mine) {
        if (file == null || !file.has("cards")) {
            return mine;
        }
        JsonObject out = mine.deepCopy();
        JsonObject cards = out.getAsJsonObject("cards");
        for (var e : file.getAsJsonObject("cards").entrySet()) {
            if (!cards.has(e.getKey()) || !firstWins(card(cards.get(e.getKey())), card(e.getValue()))) {
                cards.add(e.getKey(), e.getValue());
            }
        }
        if (file.has("evidence") && file.get("evidence").getAsInt() > mine.get("evidence").getAsInt()
                && file.has("learningV") && file.get("learningV").getAsInt() == mine.get("learningV").getAsInt()) {
            out.add("learning", file.get("learning"));
            out.add("evidence", file.get("evidence"));
        }
        for (String key : new String[] {"seenMods", "lore", "loreQs"}) {
            java.util.Set<String> union = new java.util.TreeSet<>();
            for (JsonObject src : new JsonObject[] {file, mine}) {
                if (src.has(key)) {
                    src.getAsJsonArray(key).forEach(x -> union.add(x.getAsString()));
                }
            }
            JsonArray arr = new JsonArray();
            union.forEach(arr::add);
            out.add(key, arr);
        }
        for (String k : new String[] {"totalRight", "totalWrong", "bestStreak"}) {
            if (file.has(k)) {
                out.addProperty(k, Math.max(file.get(k).getAsInt(), mine.get(k).getAsInt()));
            }
        }
        return out;
    }

    /** Merges a profile into a world's data. Returns how many cards were new to the world. */
    static int apply(PlayerData d, JsonObject p, Predicate<String> known) {
        boolean fresh = d.cards.isEmpty() && d.totalRight == 0 && d.totalWrong == 0;
        int added = 0;
        if (p.has("cards")) {
            for (var e : p.getAsJsonObject("cards").entrySet()) {
                if (!known.test(e.getKey())) {
                    continue;
                }
                JsonArray a = e.getValue().getAsJsonArray();
                PlayerData.Card theirs = new PlayerData.Card();
                theirs.box = Math.max(1, Math.min(PlayerData.MAX_BOX, a.get(0).getAsInt()));
                theirs.due = a.get(1).getAsLong();
                theirs.right = a.get(2).getAsInt();
                theirs.wrong = a.get(3).getAsInt();
                PlayerData.Card mine = d.cards.get(e.getKey());
                if (mine == null) {
                    d.cards.put(e.getKey(), theirs);
                    added++;
                } else if (firstWins(new int[] {theirs.box, 0, theirs.right, theirs.wrong}, new int[] {mine.box, 0, mine.right, mine.wrong})
                        && (theirs.right + theirs.wrong) > (mine.right + mine.wrong)) {
                    mine.box = theirs.box;
                    mine.due = theirs.due;
                    mine.right = theirs.right;
                    mine.wrong = theirs.wrong;
                }
            }
        }
        if (p.has("learning") && p.has("learningV") && p.get("learningV").getAsInt() == dev.deutschquest.learning.LearningData.VERSION
                && p.has("evidence") && p.get("evidence").getAsInt() > evidence(d.learning)) {
            d.learning = dev.deutschquest.learning.LearningData.fromJson(p.get("learning").getAsString());
        }
        if (p.has("seenMods")) {
            p.getAsJsonArray("seenMods").forEach(x -> d.seenMods.add(x.getAsString()));
        }
        if (p.has("lore")) {
            p.getAsJsonArray("lore").forEach(x -> d.lore.add(x.getAsString()));
        }
        if (p.has("loreQs")) {
            p.getAsJsonArray("loreQs").forEach(x -> d.loreQs.add(x.getAsString()));
        }
        d.totalRight = Math.max(d.totalRight, p.has("totalRight") ? p.get("totalRight").getAsInt() : 0);
        d.totalWrong = Math.max(d.totalWrong, p.has("totalWrong") ? p.get("totalWrong").getAsInt() : 0);
        d.bestStreak = Math.max(d.bestStreak, p.has("bestStreak") ? p.get("bestStreak").getAsInt() : 0);
        if (fresh && p.has("prefs")) {
            JsonObject f = p.getAsJsonObject("prefs");
            d.levelMin = f.get("levelMin").getAsInt();
            d.levelMax = f.get("levelMax").getAsInt();
            d.grammarShare = f.get("grammarShare").getAsInt();
            d.hardQuestions = f.get("hardQuestions").getAsBoolean();
            d.punishLevel = f.get("punishLevel").getAsInt();
            d.autoMinutes = f.get("autoMinutes").getAsInt();
            d.dailyGoal = f.get("dailyGoal").getAsInt();
        }
        return added;
    }

    // ------------------------------------------------------------------ files and hooks

    public static Path file(UUID id) {
        return Platform.configDir().resolve("deutschquest").resolve("profile").resolve(id + ".json");
    }

    private static JsonObject read(Path f) {
        try {
            if (Files.exists(f)) {
                JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
                return o.has("v") && o.get("v").getAsInt() == VERSION ? o : null;
            }
        } catch (IOException | RuntimeException e) {
            DeutschQuest.LOGGER.warn("Could not read the learning profile {}: {}", f.getFileName(), e.toString());
        }
        return null;
    }

    /** On login: merge the profile into this world's data. */
    public static void onLogin(ServerPlayer p) {
        if (!Settings.crossWorldProfile) {
            return;
        }
        JsonObject prof = read(file(p.getUUID()));
        if (prof == null) {
            return;
        }
        try {
            PlayerData data = DeutschQuest.data(p);
            int storiesBefore = data.lore.size();
            int added = apply(data, prof, Catalog::exists);
            int stories = data.lore.size() - storiesBefore;
            if (added > 0 || stories > 0) {
                DeutschQuest.LOGGER.info("Learning profile of {}: {} cards and {} story entries carried over from other worlds", p.getGameProfile().getName(), added, stories);
                p.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "Ihr Lernstand aus anderen Welten wurde übernommen (" + added + " Karten, " + stories + " Fundstücke). / Your progress from other worlds was carried over ("
                                + added + " cards, " + stories + " finds).")
                        .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            }
        } catch (RuntimeException e) {
            DeutschQuest.LOGGER.warn("Could not apply the learning profile: {}", e.toString());
        }
    }

    /** Writes the player's data into the profile (merged with what is already in the file). */
    public static void save(ServerPlayer p) {
        if (!Settings.crossWorldProfile) {
            return;
        }
        Path f = file(p.getUUID());
        try {
            JsonObject out = merge(read(f), export(DeutschQuest.data(p)));
            Files.createDirectories(f.getParent());
            Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
            Files.writeString(tmp, out.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            DeutschQuest.LOGGER.warn("Could not write the learning profile: {}", e.toString());
        }
    }

    /** Called from the server tick (every tick); saves every online player now and then. */
    public static void tick(net.minecraft.server.MinecraftServer server, long tickCounter) {
        if (tickCounter % SAVE_EVERY_TICKS != 0) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            save(p);
        }
    }

    /** The player deleted their learning data: the profile goes too (the next save writes a fresh one from the world). */
    static void forget(UUID id) {
        try {
            Files.deleteIfExists(file(id));
        } catch (IOException | RuntimeException e) {
            DeutschQuest.LOGGER.warn("Could not delete the learning profile: {}", e.toString());
        }
    }
}
