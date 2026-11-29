package dev.deutschquest;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

/**
 * Vanilla structure chests sometimes hold a German "Fundstück" book about that structure (data/deutschquest/deutschquest/structure_books.json:
 * loot table path prefix -> title and pages). Reading the book is a normal written book; the matching story entry fires when you enter the structure.
 */
public class StructureBooks extends LootModifier {
    public static final Supplier<Codec<StructureBooks>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, StructureBooks::new)));

    private static Map<String, JsonObject> books;

    public StructureBooks(LootItemCondition[] conditions) {
        super(conditions);
    }

    private static synchronized Map<String, JsonObject> books() {
        if (books == null) {
            books = new LinkedHashMap<>();
            try (var in = StructureBooks.class.getResourceAsStream("/data/deutschquest/deutschquest/structure_books.json")) {
                JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                o.entrySet().forEach(e -> books.put(e.getKey(), e.getValue().getAsJsonObject()));
            } catch (Exception e) {
                DeutschQuest.LOGGER.warn("Could not read structure_books.json: {}", e.toString());
            }
        }
        return books;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!Settings.structureBooks || context.getQueriedLootTableId() == null) {
            return loot;
        }
        String path = context.getQueriedLootTableId().getPath();
        for (Map.Entry<String, JsonObject> e : books().entrySet()) {
            if (path.startsWith(e.getKey())) {
                if (context.getRandom().nextDouble() < Settings.structureBookChance) {
                    loot.add(book(e.getValue()));
                }
                break;
            }
        }
        return loot;
    }

    static ItemStack book(JsonObject b) {
        ItemStack s = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = s.getOrCreateTag();
        tag.putString("title", b.get("title").getAsString());
        tag.putString("author", b.get("author").getAsString());
        tag.putBoolean("resolved", true);
        ListTag pages = new ListTag();
        JsonArray arr = b.getAsJsonArray("pages");
        for (JsonElement p : arr) {
            pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(p.getAsString()))));
        }
        tag.put("pages", pages);
        return s;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
