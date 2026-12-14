package dev.deutschquest.rogue;

import java.util.List;

import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Small helpers for the camp's menus, so they look alike. */
final class Ui {
    private Ui() {}

    static Component gold(String s) {
        return Component.literal(s).withStyle(ChatFormatting.GOLD);
    }

    static Component aqua(String s) {
        return Component.literal(s).withStyle(ChatFormatting.AQUA);
    }

    static Component gray(String s) {
        return Component.literal(s).withStyle(ChatFormatting.GRAY);
    }

    static Component white(String s) {
        return Component.literal(s).withStyle(ChatFormatting.WHITE);
    }

    static Component green(String s) {
        return Component.literal(s).withStyle(ChatFormatting.GREEN);
    }

    static Component red(String s) {
        return Component.literal(s).withStyle(ChatFormatting.RED);
    }

    static Component yellow(String s) {
        return Component.literal(s).withStyle(ChatFormatting.YELLOW);
    }

    /** The coin picture of the camp's money. */
    public static ItemStack coin() {
        Item c = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("deutschquest", "coin"));
        return new ItemStack(c == null ? Items.GOLD_NUGGET : c);
    }

    static ItemStack icon(Item i) {
        return new ItemStack(i);
    }

    static ChatFormatting tierColor(int tier) {
        return switch (tier) {
            case 1 -> ChatFormatting.GREEN;
            case 2 -> ChatFormatting.YELLOW;
            case 3 -> ChatFormatting.GOLD;
            default -> ChatFormatting.RED;
        };
    }

    static String stars(int n, int of) {
        return "★".repeat(Math.max(0, n)) + "☆".repeat(Math.max(0, of - n));
    }

    /** A result menu: coloured title, some lines, one "Weiter" button (Esc does the same). */
    static void result(ServerPlayer p, Component title, List<Component> lines, Runnable after) {
        Panel.Builder b = Panel.of(title);
        for (Component c : lines) {
            b.text(c);
        }
        b.button("Weiter", 1);
        Net.panelResult(p, b.build(), after);
    }

    /** A result menu with the items it is about as picture cards (grouped by item, at most 10 rows), a text line and a "Weiter" button. */
    static void summary(ServerPlayer p, Component title, Component sub, List<Component> lines, List<ItemStack> stacks, Component tag, Runnable after) {
        Panel.Builder b = Panel.of(title).sub(sub);
        for (Component c : lines) {
            b.text(c);
        }
        java.util.Map<Item, Integer> sum = new java.util.LinkedHashMap<>();
        for (ItemStack s : stacks) {
            sum.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        int rows = 0;
        int more = 0;
        for (var e : sum.entrySet()) {
            if (rows >= 10) {
                more += e.getValue();
                continue;
            }
            rows++;
            b.card(new ItemStack(e.getKey()), Component.translatable(e.getKey().getDescriptionId()).withStyle(ChatFormatting.WHITE),
                    Component.literal("× " + e.getValue()).withStyle(tag.getStyle()), false);
        }
        if (more > 0) {
            b.text(Ui.gray("… und weitere Gegenstände"));
        }
        b.button("Weiter", 1);
        Net.panelResult(p, b.build(), after);
    }

    static ItemStack stack(Item i, int n) {
        return new ItemStack(i == null ? Items.BARRIER : i, n);
    }
}
