package dev.deutschquest.client;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Net;
import dev.deutschquest.rogue.Enchants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Hides the name and the description of every enchantment the player has not researched: the line is shown in the enchanting-table glyph font and keeps changing
 * (obfuscated text). The enchantment itself works as always. Once the server has told the client which ones are known, those show normally with their German description.
 */
@Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, value = Dist.CLIENT)
public final class EnchantMask {
    private static final Style GLYPHS = Style.EMPTY.withFont(new ResourceLocation("minecraft", "alt")).withObfuscated(true).withColor(ChatFormatting.DARK_PURPLE);
    /** Null until the server has sent the list (then nothing is hidden: servers without the roguelite layer are left alone). */
    private static volatile Set<String> known;

    private EnchantMask() {}

    public static void init() {
        Net.clientKnown = k -> known = new HashSet<>(k.ids());
    }

    /** Whether the enchantment is shown in full: true when the server has not hidden anything, or has revealed this one. */
    public static boolean isKnown(String id) {
        Set<String> k = known;
        return k == null || k.contains(id);
    }

    public static void reset() {
        known = null;
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent e) {
        Set<String> k = known;
        if (k == null || e.getItemStack().isEmpty()) {
            return;
        }
        ItemStack s = e.getItemStack();
        Map<Enchantment, Integer> m = EnchantmentHelper.getEnchantments(s);
        if (m.isEmpty() && s.getItem() instanceof EnchantedBookItem) {
            m = EnchantmentHelper.deserializeEnchantments(EnchantedBookItem.getEnchantments(s));
        }
        if (m.isEmpty()) {
            return;
        }
        var lines = e.getToolTip();
        for (Map.Entry<Enchantment, Integer> en : m.entrySet()) {
            ResourceLocation id = BuiltInRegistries.ENCHANTMENT.getKey(en.getKey());
            if (id == null) {
                continue;
            }
            String name = en.getKey().getFullname(en.getValue()).getString();
            String descKey = "enchantment." + id.getNamespace() + "." + id.getPath() + ".desc";
            String desc = I18n.exists(descKey) ? I18n.get(descKey) : null;
            boolean isKnown = k.contains(id.toString());
            for (int i = 0; i < lines.size(); i++) {
                String t = lines.get(i).getString();
                if (t.equals(name)) {
                    if (isKnown) {
                        Enchants.Info info = Enchants.table().get(id.toString());
                        if (info != null && i + 1 <= lines.size() && !hasDesc(lines, i + 1, info.description())) {
                            lines.add(i + 1, Component.literal("  " + info.description()).withStyle(ChatFormatting.DARK_GRAY));
                        }
                    } else {
                        lines.set(i, glyphs(name));
                    }
                } else if (!isKnown && desc != null && t.strip().equals(desc.strip())) {
                    lines.set(i, glyphs(t));
                }
            }
        }
    }

    private static boolean hasDesc(java.util.List<Component> lines, int at, String d) {
        return at < lines.size() && lines.get(at).getString().strip().equals(d);
    }

    private static MutableComponent glyphs(String like) {
        return Component.literal(like.replaceAll("[^ ]", "x")).withStyle(GLYPHS);
    }
}
