package dev.deutschquest.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import dev.deutschquest.DeutschQuest;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/**
 * Enchanted books that look like what they hold (client side only; nothing changes in the game). The cover, the ribbon and the clasp are tinted from the first
 * enchantment of the book, a glyph on the cover says what it is for, and the tooltip names the target and the mod. The model is
 * {@code minecraft:item/enchanted_book} with overrides (see tools/gen_book_layers.py). Enchantments that the camp's research has not revealed yet show no glyph
 * and no extra line (the research would otherwise be given away).
 */
public final class EnchantedBooks {
    private static final Map<String, Integer> KINDS = new ConcurrentHashMap<>();

    private EnchantedBooks() {}

    /** The first enchantment of a book, or null. */
    private static ResourceLocation first(ItemStack s) {
        ListTag l = EnchantedBookItem.getEnchantments(s);
        for (int i = 0; i < l.size(); i++) {
            ResourceLocation id = EnchantmentHelper.getEnchantmentId(l.getCompound(i));
            if (id != null) {
                return id;
            }
        }
        return null;
    }

    static int kindOf(Enchantment e, String id) {
        return KINDS.computeIfAbsent(id, k -> BookStyle.kind(
                e.canEnchant(new ItemStack(Items.DIAMOND_SWORD)), e.canEnchant(new ItemStack(Items.DIAMOND_PICKAXE)), e.canEnchant(new ItemStack(Items.DIAMOND_HELMET)),
                e.canEnchant(new ItemStack(Items.DIAMOND_BOOTS)), e.canEnchant(new ItemStack(Items.BOW)), e.canEnchant(new ItemStack(Items.FISHING_ROD)),
                e.canEnchant(new ItemStack(Items.TRIDENT)), e.canEnchant(new ItemStack(Items.CROSSBOW)), e.canEnchant(new ItemStack(Items.DIAMOND_AXE))));
    }

    private static int rarity(Enchantment e) {
        return switch (e.getRarity()) {
            case COMMON -> 0;
            case UNCOMMON -> 1;
            case RARE -> 2;
            case VERY_RARE -> 3;
        };
    }

    /** The kind (glyph layer) of a book: 0 for none, else 1 to 8. */
    static float kindFor(ItemStack s) {
        return kindProperty(s);
    }

    /** The model predicate {@code deutschquest:kind}: which glyph layer the book gets. */
    private static float kindProperty(ItemStack s) {
        ResourceLocation id = first(s);
        Enchantment e = id == null ? null : BuiltInRegistries.ENCHANTMENT.get(id);
        if (e == null || !EnchantMask.isKnown(id.toString())) {
            return 0;
        }
        return kindOf(e, id.toString());
    }

    private static int tint(ItemStack s, int index) {
        ResourceLocation id = first(s);
        Enchantment e = id == null ? null : BuiltInRegistries.ENCHANTMENT.get(id);
        return switch (index) {
            case 0 -> e == null ? BookStyle.plainCover() : BookStyle.cover(id.toString(), rarity(e), e.isCurse());
            case 1 -> e == null ? BookStyle.plainRibbon() : BookStyle.ribbon(id.toString());
            case 2 -> BookStyle.clasp(id == null ? "minecraft" : id.getNamespace());
            default -> 0xFFFFFF;
        };
    }

    static String modName(String namespace) {
        if ("minecraft".equals(namespace)) {
            return "Minecraft";
        }
        return ModList.get().getModContainerById(namespace).map(c -> c.getModInfo().getDisplayName()).orElse(namespace);
    }

    @Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void colors(RegisterColorHandlersEvent.Item e) {
            e.register((stack, i) -> tint(stack, i), Items.ENCHANTED_BOOK);
        }

        @SubscribeEvent
        public static void registerBookProperty(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) {
            e.enqueueWork(() -> ItemProperties.register(Items.ENCHANTED_BOOK, new ResourceLocation(DeutschQuest.MOD_ID, "kind"), (stack, level, entity, seed) -> kindProperty(stack)));
        }
    }

    @Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        /** One grey line at the end of the tooltip per revealed enchantment: what it is for, and which mod it comes from. */
        @SubscribeEvent
        public static void enchantedBookTooltip(ItemTooltipEvent e) {
            ItemStack s = e.getItemStack();
            if (!s.is(Items.ENCHANTED_BOOK)) {
                return;
            }
            ListTag l = EnchantedBookItem.getEnchantments(s);
            for (int i = 0; i < l.size(); i++) {
                ResourceLocation id = EnchantmentHelper.getEnchantmentId(l.getCompound(i));
                Enchantment en = id == null ? null : BuiltInRegistries.ENCHANTMENT.get(id);
                if (en == null || !EnchantMask.isKnown(id.toString())) {
                    continue;
                }
                String kind = BookStyle.kindName(kindOf(en, id.toString()));
                String line = (kind.isEmpty() ? "" : "Für: " + kind + "  ·  ") + "Mod: " + modName(id.getNamespace());
                e.getToolTip().add(Component.literal(line).withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }
}
