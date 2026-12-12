package dev.deutschquest;

import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

/** Small helpers for building chat text. Messages are German with an English hover. */
public final class Msg {
    private Msg() {}

    /** German text; hovering shows the English. */
    public static MutableComponent bi(String de, String en) {
        return Component.literal(de).withStyle(s -> s.withHoverEvent(
                new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(en).withStyle(ChatFormatting.GRAY))));
    }

    public static MutableComponent bi(String de, String en, ChatFormatting color) {
        return bi(de, en).withStyle(color);
    }

    /** Clickable chat button that runs a command. */
    public static MutableComponent button(String label, String command, String hover, ChatFormatting color) {
        return Component.literal("[" + label + "]").withStyle(s -> s
                .withColor(color)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover))));
    }

    public static ChatFormatting genderColor(String article) {
        return switch (article) {
            case "der" -> ChatFormatting.BLUE;
            case "die" -> ChatFormatting.RED;
            case "das" -> ChatFormatting.GREEN;
            default -> ChatFormatting.WHITE;
        };
    }

    /** "der Apfel" with the article colored by gender (blue/red/green). */
    public static MutableComponent word(Word w) {
        if (!w.isNoun()) {
            return Component.literal(w.de()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        }
        return Component.literal(w.article() + " ").withStyle(genderColor(w.article()), ChatFormatting.BOLD)
                .append(Component.literal(w.de()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
    }

    public static MutableComponent line(String s, ChatFormatting f) {
        return Component.literal(s).withStyle(f);
    }

    public static String bar(int done, int total, int width) {
        if (total <= 0) {
            return "";
        }
        int filled = Math.min(width, Math.round(width * (float) Math.min(done, total) / total));
        return "█".repeat(filled) + "░".repeat(width - filled);
    }

    public static String mmss(long seconds) {
        seconds = Math.max(0, seconds);
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    public static String ago(long millis) {
        long s = Math.max(0, millis / 1000);
        if (s < 90) {
            return s + " s";
        }
        long m = s / 60;
        if (m < 90) {
            return m + " min";
        }
        long h = m / 60;
        if (h < 48) {
            return h + " h";
        }
        return (h / 24) + " d";
    }

    public static void title(ServerPlayer p, Component title, Component subtitle) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    /** Action-bar line; stays silent on an expedition (nothing may interrupt a mission). */
    public static void actionbar(ServerPlayer p, Component t) {
        if (dev.deutschquest.rogue.Dims.isRun(p.level().dimension())) {
            return;
        }
        p.displayClientMessage(t, true);
    }

    /** Action-bar line that is shown everywhere, including expeditions (for the roguelite's own hints). */
    public static void actionbarAlways(ServerPlayer p, Component t) {
        p.displayClientMessage(t, true);
    }

    public static void sound(ServerPlayer p, SoundEvent s, float pitch) {
        p.playSound(s, 0.8f, pitch);
    }

    /** Some vanilla sounds (note blocks, UI clicks) are registry entries in 1.20.1. */
    public static void sound(ServerPlayer p, Holder<SoundEvent> s, float pitch) {
        p.playSound(s.value(), 0.8f, pitch);
    }
}
