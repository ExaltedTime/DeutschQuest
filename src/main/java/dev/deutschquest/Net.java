package dev.deutschquest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Packets between the server and the DeutschQuest client screen. With the mod on the client (always the case in
 * single-player) a question opens a screen that pauses the game; without it the question stays in chat.
 */
public final class Net {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation("deutschquest", "main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(v -> true) // the client part is optional
            .serverAcceptedVersions(v -> true)
            .simpleChannel();

    /** Server -> client: open or update a question screen. */
    public record Question(List<Component> lines, List<String> options, boolean canHint) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(lines.size());
            lines.forEach(b::writeComponent);
            b.writeVarInt(options.size());
            options.forEach(o -> b.writeUtf(o, 512));
            b.writeBoolean(canHint);
        }

        static Question decode(FriendlyByteBuf b) {
            int n = b.readVarInt();
            List<Component> l = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) {
                l.add(b.readComponent());
            }
            int m = b.readVarInt();
            List<String> o = new java.util.ArrayList<>();
            for (int i = 0; i < m; i++) {
                o.add(b.readUtf(512));
            }
            return new Question(l, o, b.readBoolean());
        }
    }

    /** One mod chapter of the notebook: how many story entries the player has found out of how many exist. */
    public record NbSection(String id, String name, int found, int total) {}

    /** One story entry in the notebook. */
    public record NbEntry(String title, String level, String text, String answer, String rule) {}

    /** Server -> client: the notebook (the chapter list, and the entries of the chapter {@code selected}; empty = the cover page). */
    public record NotebookData(String selected, String stats, List<NbSection> sections, List<NbEntry> entries) {}

    /** Client -> server: open the notebook at this chapter (empty = cover). */
    public record NotebookReq(String mod) {}

    /** Server -> client: open the multi-line writing screen. */
    public record Write(String title, List<Component> lines, int minWords, int maxWords, String initial, boolean voice) {}
    /** Server -> client: read this German text aloud with the computer's own voice (rate -10..10). */
    public record Speak(String text, int rate) {}
    /** Client -> server: one chunk of a recorded clip (WAV, 16 kHz mono), only while a writing screen is open and the player allowed voice upload. */
    public record Voice(int seq, int total, byte[] data) {}
    /** Server -> client: the transcript of the clip (text) or a short explanation why there is none. */
    public record Transcript(String text, String message) {}
    /** Client -> server: the written text (action 0) or "later" (action 1). */
    public record Submit(int action, String text) {}

    public record Hint(Component text) {}
    /** Server -> client: the player's coins (shown in the top right corner); -1 hides them. */
    public record Coins(int value) {}
    /** Client -> server: the typed or chosen answer. */
    public record Answer(String text) {}
    /** Client -> server: 0 = hint, 2 = open the menu, anything else cancels a dialog (there is no skip). */
    public record Action(int action) {}

    /** Open choice dialogs (not graded questions): the player's pick is handed to the handler. */
    private static final Map<UUID, IntConsumer> DIALOGS = new HashMap<>();
    private static final Map<UUID, IntConsumer> CHAT_DIALOGS = new HashMap<>();
    /** Players whose client answered the handshake with our channel (screen-capable). */
    private static final java.util.Set<UUID> SCREEN = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Set by the client code to open the screen. */
    /** An option that starts with this text is shown greyed out and cannot be picked (used by the sentence builder, which keeps every word in place). */
    public static final String USED_PREFIX = "✔ ";

    public static java.util.function.Consumer<Question> clientQuestion = q -> {};
    public static java.util.function.Consumer<Hint> clientHint = h -> {};
    public static java.util.function.IntConsumer clientCoins = c -> {};
    public static java.util.function.Consumer<Write> clientWrite = w -> {};
    public static java.util.function.Consumer<Speak> clientSpeak = m -> {};
    public static java.util.function.Consumer<Transcript> clientTranscript = m -> {};
    public static java.util.function.Consumer<NotebookData> clientNotebook = m -> {};
    /** Server -> client: the enchantments this player has researched (everything else is shown in glyphs). */
    public record Known(List<String> ids) {}
    public static java.util.function.Consumer<Known> clientKnown = m -> {};
    public static java.util.function.Consumer<Panel> clientPanel = m -> {};
    /** Server -> client, just before a camp chest window opens: how to draw it (usable slots, title, subtitle, accent colour). */
    public record ChestStyle(int usable, Component title, Component sub, int accent) {}
    public static java.util.function.Consumer<ChestStyle> clientChest = m -> {};
    private static final Map<UUID, java.util.function.Consumer<String>> TEXT_DIALOGS = new HashMap<>();
    private static final Map<UUID, java.util.function.BiConsumer<Integer, String>> WRITERS = new HashMap<>();

    /** Test aid: answers dialogs without a client. */
    public interface TestDriver {
        int choose(List<Component> lines, List<String> options);

        String text(List<Component> lines);

        String write(List<Component> lines, int min, int max);
    }

    public static volatile TestDriver testDriver;

    private Net() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, Question.class, Question::encode, Question::decode,
                (m, ctx) -> handle(ctx, () -> clientQuestion.accept(m)), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, Write.class, (m, b) -> {
            b.writeUtf(m.title(), 200);
            b.writeVarInt(m.lines().size());
            m.lines().forEach(b::writeComponent);
            b.writeVarInt(m.minWords());
            b.writeVarInt(m.maxWords());
            b.writeUtf(m.initial(), 4000);
            b.writeBoolean(m.voice());
        }, b -> {
            String t = b.readUtf(200);
            int n = b.readVarInt();
            List<Component> l = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) {
                l.add(b.readComponent());
            }
            return new Write(t, l, b.readVarInt(), b.readVarInt(), b.readUtf(4000), b.readBoolean());
        }, (m, ctx) -> handle(ctx, () -> clientWrite.accept(m)), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, Submit.class, (m, b) -> {
            b.writeByte(m.action());
            b.writeUtf(m.text(), 4000);
        }, b -> new Submit(b.readByte(), b.readUtf(4000)), (m, ctx) -> {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().enqueueWork(() -> onSubmit(player, m.action(), m.text()));
            ctx.get().setPacketHandled(true);
        }, java.util.Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, Coins.class, (m, b) -> b.writeVarInt(m.value() + 1), b -> new Coins(b.readVarInt() - 1),
                (m, ctx) -> handle(ctx, () -> clientCoins.accept(m.value())), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, Hint.class, (m, b) -> b.writeComponent(m.text()), b -> new Hint(b.readComponent()),
                (m, ctx) -> handle(ctx, () -> clientHint.accept(m)), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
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
        CHANNEL.registerMessage(id++, Speak.class, (m, b) -> {
            b.writeUtf(m.text(), 2000);
            b.writeVarInt(m.rate());
        }, b -> new Speak(b.readUtf(2000), b.readVarInt()), (m, ctx) -> handle(ctx, () -> clientSpeak.accept(m)), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, Voice.class, (m, b) -> {
            b.writeVarInt(m.seq());
            b.writeVarInt(m.total());
            b.writeByteArray(m.data());
        }, b -> new Voice(b.readVarInt(), b.readVarInt(), b.readByteArray(dev.deutschquest.voice.ChunkAssembler.CHUNK)), (m, ctx) -> {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().enqueueWork(() -> VoiceService.onChunk(player, m.seq(), m.total(), m.data()));
            ctx.get().setPacketHandled(true);
        }, java.util.Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, Transcript.class, (m, b) -> {
            b.writeUtf(m.text(), 2000);
            b.writeUtf(m.message(), 400);
        }, b -> new Transcript(b.readUtf(2000), b.readUtf(400)), (m, ctx) -> handle(ctx, () -> clientTranscript.accept(m)), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, NotebookReq.class, (m, b) -> b.writeUtf(m.mod(), 80), b -> new NotebookReq(b.readUtf(80)), (m, ctx) -> {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (player != null) {
                    Journal.sendNotebook(player, m.mod());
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
    }

    /**
     * Shows a camp menu; the handler gets the index of what was picked (cards first, then buttons) or -1 if the player closed it with Esc. Another open menu is replaced.
     * Without the client screen the same entries come as chat buttons.
     */
    public static boolean panel(ServerPlayer p, Panel panel, IntConsumer handler) {
        if (Quiz.hasPending(p.getUUID())) {
            return false;
        }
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

    /** Asks the player's client to read a text aloud. In tests the text is only logged. */
    public static void speak(ServerPlayer p, String text, int rate) {
        if (testDriver != null) {
            DeutschQuest.LOGGER.info("[test] speak: {}", text);
            return;
        }
        if (supportsScreen(p)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Speak(text, rate));
        }
    }

    public static void sendTranscript(ServerPlayer p, String text, String message) {
        if (supportsScreen(p)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Transcript(text, message));
        }
    }

    /** True while this player has a writing screen open (the only time a recording is accepted). */
    public static boolean isWriting(UUID id) {
        return WRITERS.containsKey(id);
    }

    private static void handle(Supplier<NetworkEvent.Context> ctx, Runnable r) {
        ctx.get().enqueueWork(r);
        ctx.get().setPacketHandled(true);
    }

    private static void onSubmit(ServerPlayer player, int action, String text) {
        if (player == null) {
            return;
        }
        java.util.function.BiConsumer<Integer, String> w = WRITERS.remove(player.getUUID());
        if (w != null) {
            w.accept(action, text);
        }
    }

    /** Opens the writing screen; the handler gets (0, text) on submit or (1, text) for "later". False if the client has no screen. */
    public static boolean write(ServerPlayer p, String title, List<Component> lines, int minWords, int maxWords, String initial, java.util.function.BiConsumer<Integer, String> handler) {
        if (testDriver != null) {
            handler.accept(0, testDriver.write(lines, minWords, maxWords));
            return true;
        }
        if (!supportsScreen(p) || Quiz.hasPending(p.getUUID())) {
            return false;
        }
        WRITERS.put(p.getUUID(), handler);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Write(title, lines, minWords, maxWords, initial, VoiceService.allowed(p)));
        return true;
    }

    /** A typed-answer dialog (a number, a word): the handler gets the raw text, or null if cancelled. */
    public static boolean textDialog(ServerPlayer p, List<Component> lines, java.util.function.Consumer<String> handler) {
        if (testDriver != null) {
            handler.accept(testDriver.text(lines));
            return true;
        }
        if (!supportsScreen(p) || Quiz.hasPending(p.getUUID())) {
            return false;
        }
        TEXT_DIALOGS.put(p.getUUID(), handler);
        sendQuestion(p, lines, List.of(), false);
        return true;
    }

    private static void onAnswer(ServerPlayer player, String text) {
        if (player == null) {
            return;
        }
        RESENT.remove(player.getUUID());
        java.util.function.Consumer<String> td = TEXT_DIALOGS.remove(player.getUUID());
        if (td != null) {
            td.accept(text);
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
            return;
        }
        Quiz.answer(player, text);
    }

    private static void onAction(ServerPlayer player, int action) {
        if (player == null) {
            return;
        }
        if (action == 3) { // the client lost the question screen (something else closed it): show the same question again
            resend(player);
            return;
        }
        RESENT.remove(player.getUUID());
        java.util.function.Consumer<String> td = TEXT_DIALOGS.remove(player.getUUID());
        if (td != null) {
            td.accept(null);
            return;
        }
        IntConsumer dlg = DIALOGS.remove(player.getUUID());
        if (dlg != null) {
            dlg.accept(-1);
            return;
        }
        if (action == 2) {
            Stempel.use(player);
            return;
        }
        if (action == 0) {
            Quiz.hint(player);
        } // there is no skip: any other action is ignored
    }

    /** True when the player's connection has our channel (the mod is installed on that client). */
    public static boolean supportsScreen(ServerPlayer p) {
        return p.connection != null && p.connection.connection != null && p.connection.connection.channel() != null
                && CHANNEL.isRemotePresent(p.connection.connection);
    }

    /** Shows a pausing dialog with buttons; handler gets the 0-based index, or -1 if cancelled. */
    public static boolean dialog(ServerPlayer p, List<Component> lines, List<String> options, IntConsumer handler) {
        if (Quiz.hasPending(p.getUUID())) {
            return false;
        }
        if (testDriver != null) {
            handler.accept(testDriver.choose(lines, options));
            return true;
        }
        if (!supportsScreen(p)) { // chat fallback: numbered buttons that run /deutsch wahl N
            CHAT_DIALOGS.put(p.getUUID(), handler);
            lines.forEach(p::sendSystemMessage);
            for (int i = 0; i < options.size(); i++) {
                p.sendSystemMessage(Msg.button((i + 1) + "  " + options.get(i), "/deutsch wahl " + (i + 1), "Klicken / click", ChatFormatting.AQUA));
            }
            return true;
        }
        DIALOGS.put(p.getUUID(), handler);
        sendQuestion(p, lines, options, false);
        return true;
    }

    private static final java.util.Set<UUID> RESULTS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** True while this player looks at an answer screen (it counts as an open question: nothing else may start meanwhile). */
    public static boolean resultOpen(UUID id) {
        return RESULTS.contains(id);
    }

    /**
     * Shows a centred answer screen with one "Weiter" button; {@code after} runs when the player has read it and pressed the button.
     * Returns false (nothing shown, {@code after} not run) when the player has no screen, another dialog is open, or a test driver is active.
     */
    public static boolean result(ServerPlayer p, List<Component> lines, Runnable after) {
        return result(p, lines, null, null, after);
    }

    /**
     * As {@link #result(ServerPlayer, List, Runnable)}, with a second button (label, action) next to "Weiter" when {@code extraLabel} is not null; the action runs after {@code after}.
     */
    public static boolean result(ServerPlayer p, List<Component> lines, String extraLabel, Runnable extra, Runnable after) {
        UUID id = p.getUUID();
        if (testDriver != null || !supportsScreen(p) || DIALOGS.containsKey(id) || RESULTS.contains(id)) {
            return false;
        }
        RESULTS.add(id);
        boolean two = extraLabel != null && extra != null;
        DIALOGS.put(id, idx -> {
            RESULTS.remove(id);
            after.run();
            if (two && idx == 1) {
                extra.run();
            }
        });
        sendQuestion(p, lines, two ? List.of("Weiter", extraLabel) : List.of("Weiter"), false);
        return true;
    }

    public static boolean hasDialog(UUID id) {
        return DIALOGS.containsKey(id);
    }

    /** Forgets a pending menu or question without answering it (the client no longer shows it); answer screens and written questions are left alone. */
    public static void dropDialog(UUID id) {
        if (!RESULTS.contains(id) && !Quiz.hasPending(id)) {
            DIALOGS.remove(id);
        }
    }

    /** /deutsch wahl N : the player picked an option of a chat dialog. */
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
        LAST.remove(id);
        RESENT.remove(id);
        RESULTS.remove(id);
        CHAT_DIALOGS.remove(id);
        SCREEN.remove(id);
        TEXT_DIALOGS.remove(id);
        WRITERS.remove(id);
    }

    /** The last question screen sent to each player, so it can be shown again if the client loses it. */
    private static final Map<UUID, Question> LAST = new java.util.concurrent.ConcurrentHashMap<>();
    /** {time of the last resend, resends since the last answer}: a screen that keeps being closed must not be reopened forever. */
    private static final Map<UUID, long[]> RESENT = new java.util.concurrent.ConcurrentHashMap<>();

    public static void sendQuestion(ServerPlayer p, List<Component> lines, List<String> options, boolean canHint) {
        Question q = new Question(lines, options, canHint);
        LAST.put(p.getUUID(), q);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), q);
    }

    /**
     * The client reports that its question screen was closed without an answer (another mod or a container closing packet, e.g. from the Waystones menu, can do that).
     * If the server is still waiting for that answer the same screen is sent again, at most once every 1.5 seconds and six times in a row.
     */
    static void resend(ServerPlayer p) {
        UUID id = p.getUUID();
        Question q = LAST.get(id);
        if (q == null || !(Quiz.hasPending(id) || DIALOGS.containsKey(id) || TEXT_DIALOGS.containsKey(id))) {
            return;
        }
        long now = System.currentTimeMillis();
        long[] r = RESENT.computeIfAbsent(id, k -> new long[] {0L, 0L});
        if (now - r[0] < 1500L || r[1] >= 6) {
            return;
        }
        r[0] = now;
        r[1]++;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), q);
    }

    public static void sendCoins(ServerPlayer p, int coins) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Coins(coins));
    }

    public static void sendHint(ServerPlayer p, Component hint) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Hint(hint));
    }
}
