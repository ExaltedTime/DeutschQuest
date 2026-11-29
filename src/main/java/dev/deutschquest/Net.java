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

    public record Hint(Component text) {}
    /** Client -> server: the typed or chosen answer. */
    public record Answer(String text) {}
    /** Client -> server: 0 = hint, 1 = skip, anything else cancels a dialog. */
    public record Action(int action) {}

    /** Open choice dialogs (not graded questions): the player's pick is handed to the handler. */
    private static final Map<UUID, IntConsumer> DIALOGS = new HashMap<>();
    private static final Map<UUID, IntConsumer> CHAT_DIALOGS = new HashMap<>();
    /** Players whose client answered the handshake with our channel (screen-capable). */
    private static final java.util.Set<UUID> SCREEN = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Set by the client code to open the screen. */
    public static java.util.function.Consumer<Question> clientQuestion = q -> {};
    public static java.util.function.Consumer<Hint> clientHint = h -> {};

    private Net() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, Question.class, Question::encode, Question::decode,
                (m, ctx) -> handle(ctx, () -> clientQuestion.accept(m)), java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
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
            return;
        }
        Quiz.answer(player, text);
    }

    private static void onAction(ServerPlayer player, int action) {
        if (player == null) {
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
        } else {
            Quiz.skip(player);
        }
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

    public static boolean hasDialog(UUID id) {
        return DIALOGS.containsKey(id);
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
        CHAT_DIALOGS.remove(id);
        SCREEN.remove(id);
    }

    public static void sendQuestion(ServerPlayer p, List<Component> lines, List<String> options, boolean canHint) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Question(lines, options, canHint));
    }

    public static void sendHint(ServerPlayer p, Component hint) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Hint(hint));
    }
}
