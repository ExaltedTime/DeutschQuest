package dev.deutschquest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Packets between the server and the DeutschQuest client screens. With the mod on the client (always the case in
 * single-player) a menu opens a screen; without it the menu stays in chat.
 */
public final class Net {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation("deutschquest", "main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(v -> true) // the client part is optional
            .serverAcceptedVersions(v -> true)
            .simpleChannel();

    /** One chapter of the bestiary: how many creatures the player has seen out of how many exist. */
    public record NbSection(String id, String name, int found, int total) {}

    /** One creature entry in the bestiary. */
    public record NbEntry(String title, String level, String text, String answer, String rule, String entity) {}

    /** Server -> client: the bestiary (the chapter list, and the entries of the chapter {@code selected}). */
    public record NotebookData(String selected, String stats, List<NbSection> sections, List<NbEntry> entries) {}

    /** Client -> server: open the notebook at this chapter (empty = cover). */
    public record NotebookReq(String mod) {}

    /** Server -> client: the player's coins (shown in the top right corner); -1 hides them. */
    public record Coins(int value) {}
    /** Client -> server: the number of the picked option of an open menu (1-based; anything that is not a number cancels it). */
    public record Answer(String text) {}
    /** Client -> server: 1 = a menu was closed, 2 = open the notebook (the K key). */
    public record Action(int action) {}
    /** Open menus: the player's pick is handed to the handler. */
    private static final Map<UUID, IntConsumer> DIALOGS = new HashMap<>();
    private static final Map<UUID, IntConsumer> CHAT_DIALOGS = new HashMap<>();
    /** Players whose client answered the handshake with our channel (screen-capable). */
    private static final java.util.Set<UUID> SCREEN = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Server -> client: the jobs of the expedition the player is on, for the overlay (an empty list hides it). state: 0 open, 1 done, 2 failed, 3 the way home is open. */
    public record Hud(String title, List<HudLine> lines) {}
    public record HudLine(String text, int state, int progress, int count, boolean optional) {}
    public static java.util.function.Consumer<Hud> clientHud = h -> {};

    public static java.util.function.IntConsumer clientCoins = c -> {};
    public static java.util.function.Consumer<NotebookData> clientNotebook = m -> {};
    /** Server -> client: the enchantments this player has researched (everything else is shown in glyphs). */
    public record Known(List<String> ids) {}
    public static java.util.function.Consumer<Known> clientKnown = m -> {};
    public static java.util.function.Consumer<Panel> clientPanel = m -> {};
    /** Server -> client, just before a camp chest window opens: how to draw it (usable slots, title, subtitle, accent colour). */
    /** The loading screen: what is going on and how far along it is (0 to 100); a negative percentage closes it. */
    public record Loading(String text, int percent) {}

    /** The first-arrival film: the client plays it and answers with "1" when it is over (or skipped). */
    public record Intro(int version) {}
    public static java.util.function.Consumer<Intro> clientIntro = m -> {};
    public static java.util.function.Consumer<Loading> clientLoading = m -> {};

    public record ChestStyle(int usable, Component title, Component sub, int accent) {}
    public static java.util.function.Consumer<ChestStyle> clientChest = m -> {};
    /** Test aid: answers dialogs without a client. */
    public interface TestDriver {
        int choose(List<Component> lines, List<String> options);
    }

    public static volatile TestDriver testDriver;

    private Net() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, Coins.class, (m, b) -> b.writeVarInt(m.value() + 1), b -> new Coins(b.readVarInt() - 1),
                (m, ctx) -> handle(ctx, () -> clientCoins.accept(m.value())), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, Answer.class, (m, b) -> b.writeUtf(m.text(), 512), b -> new Answer(b.readUtf(512)),
                (m, ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    ctx.get().enqueueWork(() -> onAnswer(player, m.text()));
                    ctx.get().setPacketHandled(true);
                }, java.util.Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, Action.class, (m, b) -> b.writeByte(m.action()), b -> new Action(b.readByte()),
                (m, ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    ctx.get().enqueueWork(() -> onAction(player, m.action()));
                    ctx.get().setPacketHandled(true);
                }, java.util.Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, NotebookReq.class, (m, b) -> b.writeUtf(m.mod(), 80), b -> new NotebookReq(b.readUtf(80)), (m, ctx) -> {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (player != null) {
                    Bestiary.send(player, m.mod());
                }
            });
            ctx.get().setPacketHandled(true);
        }, java.util.Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, NotebookData.class, NotebookCodec::encode, NotebookCodec::decode, (m, ctx) -> handle(ctx, () -> clientNotebook.accept(m)), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, Known.class, (m, b) -> {
            b.writeVarInt(m.ids().size());
            m.ids().forEach(x -> b.writeUtf(x, 120));
        }, b -> {
            int n = Math.min(b.readVarInt(), 4096);
            List<String> ids = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) {
                ids.add(b.readUtf(120));
            }
            return new Known(ids);
        }, (m, ctx) -> handle(ctx, () -> clientKnown.accept(m)), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, ChestStyle.class, (m, b) -> {
            b.writeVarInt(m.usable());
            b.writeComponent(m.title());
            b.writeComponent(m.sub());
            b.writeInt(m.accent());
        }, b -> new ChestStyle(b.readVarInt(), b.readComponent(), b.readComponent(), b.readInt()), (m, ctx) -> handle(ctx, () -> clientChest.accept(m)),
                java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, Panel.class, Panel::encode, Panel::decode, (m, ctx) -> handle(ctx, () -> clientPanel.accept(m)), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, Intro.class, (m, b) -> b.writeVarInt(m.version()), b -> new Intro(b.readVarInt()), (m, ctx) -> handle(ctx, () -> clientIntro.accept(m)),
                java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, Hud.class, (m, b) -> {
            b.writeUtf(m.title(), 80);
            b.writeVarInt(Math.min(16, m.lines().size()));
            for (int i = 0; i < Math.min(16, m.lines().size()); i++) {
                HudLine l = m.lines().get(i);
                b.writeUtf(l.text(), 160);
                b.writeByte(l.state());
                b.writeVarInt(l.progress());
                b.writeVarInt(l.count());
                b.writeBoolean(l.optional());
            }
        }, b -> {
            String title = b.readUtf(80);
            int n = Math.min(16, b.readVarInt());
            List<HudLine> lines = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) {
                lines.add(new HudLine(b.readUtf(160), b.readByte(), b.readVarInt(), b.readVarInt(), b.readBoolean()));
            }
            return new Hud(title, lines);
        }, (m, ctx) -> handle(ctx, () -> clientHud.accept(m)), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, Loading.class, (m, b) -> {
            b.writeUtf(m.text(), 120);
            b.writeVarInt(m.percent() + 1);
        }, b -> new Loading(b.readUtf(120), b.readVarInt() - 1), (m, ctx) -> handle(ctx, () -> clientLoading.accept(m)),
                java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    /**
     * Shows a camp menu; the handler gets the index of what was picked (cards first, then buttons) or -1 if the player closed it with Esc. Another open menu is replaced.
     * Without the client screen the same entries come as chat buttons.
     */
    public static boolean panel(ServerPlayer p, Panel panel, IntConsumer handler) {
        if (testDriver != null) {
            handler.accept(testDriver.choose(panel.flatLines(), panel.flatOptions()));
            return true;
        }
        if (!supportsScreen(p)) {
            return dialog(p, panel.flatLines(), panel.flatOptions(), handler);
        }
        DIALOGS.put(p.getUUID(), handler);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), panel);
        return true;
    }

    /** Plays the first-arrival film on the player's client; {@code after} runs when it is over. Without the client part (or in a test) it runs at once. */
    public static void intro(ServerPlayer p, Runnable after) {
        if (testDriver != null || !supportsScreen(p)) {
            after.run();
            return;
        }
        DIALOGS.put(p.getUUID(), i -> after.run());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Intro(1));
    }

    /** A menu with one "Weiter" button; Esc counts as Weiter. {@code after} runs once. */
    public static boolean panelResult(ServerPlayer p, Panel panel, Runnable after) {
        return panel(p, panel, i -> after.run());
    }

    /** Tells the client how to draw the chest window that opens next. */
    public static void sendChestStyle(ServerPlayer p, ChestStyle style) {
        if (supportsScreen(p)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), style);
        }
    }

    /** Tells the client which enchantments are researched. */
    public static void sendKnown(ServerPlayer p, List<String> ids) {
        if (supportsScreen(p)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Known(ids));
        }
    }

    private static void handle(Supplier<NetworkEvent.Context> ctx, Runnable r) {
        ctx.get().enqueueWork(r);
        ctx.get().setPacketHandled(true);
    }

    private static void onAnswer(ServerPlayer player, String text) {
        if (player == null) {
            return;
        }
        SCREEN.add(player.getUUID()); // only a client with the screen can send this
        IntConsumer dlg = DIALOGS.remove(player.getUUID());
        if (dlg != null) {
            int idx = -1;
            try {
                idx = Integer.parseInt(text.trim()) - 1;
            } catch (NumberFormatException ignored) {
                // cancelled or not a number
            }
            dlg.accept(idx);
        }
    }

    private static void onAction(ServerPlayer player, int action) {
        if (player == null) {
            return;
        }
        if (action == 3) { // the journal key: in the camp or on an expedition
            if (dev.deutschquest.rogue.Camp.inCamp(player.level()) || dev.deutschquest.rogue.Missions.inRun(player.getUUID())) {
                dev.deutschquest.rogue.CampaignUi.openJournal(player, dev.deutschquest.rogue.RogueData.get(player.server));
            } else {
                player.sendSystemMessage(Component.literal("Das Journal gibt es im Lager und auf Expeditionen.").withStyle(ChatFormatting.GRAY));
            }
            return;
        }
        IntConsumer dlg = DIALOGS.remove(player.getUUID());
        if (dlg != null) {
            dlg.accept(-1);
            return;
        }
        if (action == 2) {
            Bestiary.send(player, "");
        }
    }

    /** True when the player's connection has our channel (the mod is installed on that client). */
    public static boolean supportsScreen(ServerPlayer p) {
        return p.connection != null && p.connection.connection != null && p.connection.connection.channel() != null
                && CHANNEL.isRemotePresent(p.connection.connection);
    }

    /** Shows a menu as numbered chat buttons (for a client without the mod); the handler gets the 0-based index, or -1 if cancelled. */
    private static boolean dialog(ServerPlayer p, List<Component> lines, List<String> options, IntConsumer handler) {
        if (testDriver != null) {
            handler.accept(testDriver.choose(lines, options));
            return true;
        }
        CHAT_DIALOGS.put(p.getUUID(), handler);
        lines.forEach(p::sendSystemMessage);
        for (int i = 0; i < options.size(); i++) {
            p.sendSystemMessage(Msg.button((i + 1) + "  " + options.get(i), "/deutsch wahl " + (i + 1), "Klicken / click", ChatFormatting.AQUA));
        }
        return true;
    }

    public static boolean hasDialog(UUID id) {
        return DIALOGS.containsKey(id);
    }

    /** Forgets a pending menu without answering it (the client no longer shows it). */
    public static void dropDialog(UUID id) {
        DIALOGS.remove(id);
    }

    /** /deutsch wahl N : the player picked an option of a chat menu. */
    public static void chatChoice(ServerPlayer p, int index) {
        IntConsumer h = CHAT_DIALOGS.remove(p.getUUID());
        if (h == null) {
            p.sendSystemMessage(Msg.bi("Gerade gibt es nichts zu wählen.", "Nothing to choose right now.", ChatFormatting.YELLOW));
            return;
        }
        h.accept(index);
    }

    public static void forget(UUID id) {
        DIALOGS.remove(id);
        CHAT_DIALOGS.remove(id);
        SCREEN.remove(id);
    }

    /** Shows (or updates) the loading screen on the player's client; without the client part nothing happens. */
    public static void loading(ServerPlayer p, String text, int percent) {
        if (supportsScreen(p)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Loading(text, percent));
        }
    }

    /** Sends the expedition's jobs to the overlay; without the client part nothing happens. */
    public static void hud(ServerPlayer p, String title, List<HudLine> lines) {
        if (supportsScreen(p)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Hud(title, lines));
        }
    }

    public static void sendCoins(ServerPlayer p, int coins) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Coins(coins));
    }
}
