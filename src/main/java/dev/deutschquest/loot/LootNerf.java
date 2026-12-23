package dev.deutschquest.loot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.deutschquest.DeutschQuest;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Lowers the loot of chosen loot tables (vanilla or modded) by data: a global loot modifier that applies the rule files in
 * {@code data/<namespace>/loot_nerf/} (format in docs/LOOT.md). A table no rule names is returned untouched. Rules load with the data packs and again on
 * {@code /reload}; a file that is not sound is logged and ignored.
 */
public class LootNerf extends LootModifier {
    public static final Supplier<Codec<LootNerf>> CODEC = Suppliers.memoize(() -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, LootNerf::new)));
    static final String DIR = "loot_nerf";

    private static volatile List<LootRules.RuleSet> sets = List.of();

    public LootNerf(LootItemCondition[] conditions) {
        super(conditions);
    }

    /** The rules that apply to a table, in file order. */
    static List<LootRules.Rule> rulesFor(String tableId) {
        List<LootRules.Rule> out = null;
        for (LootRules.RuleSet s : sets) {
            for (LootRules.Rule r : s.rules()) {
                if (r.appliesTo(tableId)) {
                    if (out == null) {
                        out = new ArrayList<>();
                    }
                    out.add(r);
                }
            }
        }
        return out == null ? List.of() : out;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        try {
            List<LootRules.Rule> rules = rulesFor(context.getQueriedLootTableId().toString());
            if (rules.isEmpty()) {
                return loot;
            }
            ObjectArrayList<ItemStack> out = new ObjectArrayList<>();
            for (ItemStack stack : loot) {
                out.addAll(nerf(rules, stack, context));
            }
            return out;
        } catch (RuntimeException e) {
            DeutschQuest.LOGGER.error("[loot] could not apply the loot nerf to {}: {}", context.getQueriedLootTableId(), e.toString());
            return loot;
        }
    }

    private static List<ItemStack> nerf(List<LootRules.Rule> rules, ItemStack stack, LootContext context) {
        if (stack.isEmpty()) {
            return List.of(stack);
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null) {
            return List.of(stack);
        }
        String id = key.toString();
        Predicate<String> inTag = t -> {
            ResourceLocation rl = ResourceLocation.tryParse(t);
            return rl != null && stack.is(TagKey.create(Registries.ITEM, rl));
        };
        int count = stack.getCount();
        for (LootRules.Rule r : rules) {
            count = LootRules.apply(r, id, inTag, count, stack.getMaxStackSize(), () -> context.getRandom().nextDouble());
            if (count == 0) {
                return List.of();
            }
        }
        if (count != stack.getCount()) {
            ItemStack copy = stack.copy();
            copy.setCount(count);
            return List.of(copy);
        }
        return List.of(stack);
    }

    @Override
    public Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier> codec() {
        return CODEC.get();
    }

    /** Registered on the Forge bus; installs the reload listener that reads the rule files. */
    public static final class Reload {
        @SubscribeEvent
        public void onReload(AddReloadListenerEvent e) {
            e.addListener(new SimpleJsonResourceReloadListener(new Gson(), DIR) {
                @Override
                protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
                    sets = load(files);
                }
            });
        }
    }

    static List<LootRules.RuleSet> load(Map<ResourceLocation, JsonElement> files) {
        List<LootRules.RuleSet> out = new ArrayList<>();
        try {
            files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(en -> {
                LootRules.Parsed p = LootRules.parse(en.getKey().toString(), en.getValue());
                p.problems().forEach(m -> DeutschQuest.LOGGER.error("[loot] {}", m));
                out.add(p.set());
                DeutschQuest.LOGGER.info("[loot] {}: {} rule(s){}", en.getKey(), p.set().rules().size(), p.set().placeholder() ? " (placeholder amounts)" : "");
            });
        } catch (RuntimeException e) {
            DeutschQuest.LOGGER.error("[loot] could not read the loot nerf rules: {}", e.toString());
        }
        return List.copyOf(out);
    }
}
