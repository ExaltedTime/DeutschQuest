package dev.deutschquest;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.deutschquest.campaign.Barter;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * A piglin's barter can carry one extra offer from data/deutschquest/barter.json, some only after the campaign owns a flag. Vanilla bartering is left as it is.
 */
public class PiglinBarter extends LootModifier {
    public static final Supplier<Codec<PiglinBarter>> CODEC = Suppliers.memoize(() -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, PiglinBarter::new)));

    private static final ResourceLocation TABLE = new ResourceLocation("minecraft", "gameplay/piglin_bartering");
    private static Barter.Table table;

    public PiglinBarter(LootItemCondition[] conditions) {
        super(conditions);
    }

    private static synchronized Barter.Table table() {
        if (table == null) {
            try (var in = PiglinBarter.class.getResourceAsStream("/data/deutschquest/barter.json")) {
                table = Barter.parse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
            } catch (Exception e) {
                DeutschQuest.LOGGER.warn("Could not read barter.json: {}", e.toString());
                table = new Barter.Table(0, java.util.List.of());
            }
        }
        return table;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!TABLE.equals(context.getQueriedLootTableId()) || context.getLevel() == null) {
            return loot;
        }
        var server = context.getLevel().getServer();
        var campaign = server == null ? null : dev.deutschquest.rogue.Campaign.state(server);
        Barter.Entry e = Barter.roll(table(), new java.util.Random(context.getRandom().nextLong()), flag -> campaign != null && campaign.has(flag));
        if (e != null) {
            var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(e.item()));
            if (item != null) {
                loot.add(new ItemStack(item, Barter.amount(e, new java.util.Random(context.getRandom().nextLong()))));
            }
        }
        return loot;
    }

    @Override
    public Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
