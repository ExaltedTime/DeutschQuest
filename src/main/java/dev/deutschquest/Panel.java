package dev.deutschquest;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * A menu of the camp: a title, some text, cards the player can pick (each with an item as its picture) and buttons at the bottom. It can always be closed with Esc, which
 * answers {@code -1}. The answer to a pick is the index: cards count first, then the buttons.
 */
public record Panel(Component title, Component subtitle, List<Component> body, List<Card> cards, List<Btn> buttons, MapView map) {
    /**
     * One place on a route map. {@code x} and {@code y} are positions from 0 to 1 inside the map; {@code state}: 0 not yet reachable, 1 open, 2 done, 3 lost gear to recover;
     * {@code card} is the card that a click on the node picks (-1: the node cannot be picked); {@code tint} is the colour of its ring (a realm).
     */
    public record MapNode(float x, float y, ItemStack icon, Component label, int state, int card, int tint) {}

    /** A map drawn above the cards: a title for each column, the places and the lines between them (pairs of node indices). */
    public record MapView(List<Component> columns, List<MapNode> nodes, List<int[]> edges, int rows) {}

    /** One pickable entry. {@code tag} is a short label at the right (a tier, a price), coloured by its own style. */
    public record Card(ItemStack icon, Component title, List<Component> lines, Component tag, boolean enabled) {}

    /** A button: style 0 plain, 1 main action (green), 2 dangerous (red), 3 opens the key field on this computer (single-player), then reports the pick. */
    public record Btn(Component label, int style) {}

    public static Builder of(Component title) {
        return new Builder(title);
    }

    /** All entries in answer order, as plain text (for clients without the screen: chat buttons). */
    public List<String> flatOptions() {
        List<String> out = new ArrayList<>();
        for (Card c : cards) {
            out.add(c.title().getString() + (c.tag().getString().isBlank() ? "" : " · " + c.tag().getString()));
        }
        for (Btn b : buttons) {
            out.add(b.label().getString());
        }
        return out;
    }

    public List<Component> flatLines() {
        List<Component> out = new ArrayList<>();
        out.add(title);
        if (!subtitle.getString().isBlank()) {
            out.add(subtitle);
        }
        out.addAll(body);
        for (Card c : cards) {
            out.addAll(c.lines());
        }
        return out;
    }

    public void encode(FriendlyByteBuf b) {
        b.writeComponent(title);
        b.writeComponent(subtitle);
        b.writeVarInt(body.size());
        body.forEach(b::writeComponent);
        b.writeVarInt(cards.size());
        for (Card c : cards) {
            b.writeItem(c.icon());
            b.writeComponent(c.title());
            b.writeVarInt(c.lines().size());
            c.lines().forEach(b::writeComponent);
            b.writeComponent(c.tag());
            b.writeBoolean(c.enabled());
        }
        b.writeVarInt(buttons.size());
        for (Btn x : buttons) {
            b.writeComponent(x.label());
            b.writeByte(x.style());
        }
        b.writeBoolean(map != null);
        if (map != null) {
            b.writeVarInt(map.rows());
            b.writeVarInt(map.columns().size());
            map.columns().forEach(b::writeComponent);
            b.writeVarInt(map.nodes().size());
            for (MapNode n : map.nodes()) {
                b.writeFloat(n.x());
                b.writeFloat(n.y());
                b.writeItem(n.icon());
                b.writeComponent(n.label());
                b.writeByte(n.state());
                b.writeVarInt(n.card() + 1);
                b.writeInt(n.tint());
            }
            b.writeVarInt(map.edges().size());
            for (int[] e : map.edges()) {
                b.writeVarInt(e[0]);
                b.writeVarInt(e[1]);
            }
        }
    }

    public static Panel decode(FriendlyByteBuf b) {
        Component title = b.readComponent();
        Component sub = b.readComponent();
        int n = Math.min(b.readVarInt(), 64);
        List<Component> body = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            body.add(b.readComponent());
        }
        int m = Math.min(b.readVarInt(), 64);
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            ItemStack icon = b.readItem();
            Component t = b.readComponent();
            int k = Math.min(b.readVarInt(), 32);
            List<Component> lines = new ArrayList<>();
            for (int j = 0; j < k; j++) {
                lines.add(b.readComponent());
            }
            cards.add(new Card(icon, t, lines, b.readComponent(), b.readBoolean()));
        }
        int q = Math.min(b.readVarInt(), 8);
        List<Btn> btns = new ArrayList<>();
        for (int i = 0; i < q; i++) {
            btns.add(new Btn(b.readComponent(), b.readByte()));
        }
        MapView map = null;
        if (b.readBoolean()) {
            int rows = Math.max(1, Math.min(b.readVarInt(), 12));
            int nc = Math.min(b.readVarInt(), 6);
            List<Component> cols = new ArrayList<>();
            for (int i = 0; i < nc; i++) {
                cols.add(b.readComponent());
            }
            int nn = Math.min(b.readVarInt(), 48);
            List<MapNode> nodes = new ArrayList<>();
            for (int i = 0; i < nn; i++) {
                nodes.add(new MapNode(b.readFloat(), b.readFloat(), b.readItem(), b.readComponent(), b.readByte(), b.readVarInt() - 1, b.readInt()));
            }
            int ne = Math.min(b.readVarInt(), 96);
            List<int[]> edges = new ArrayList<>();
            for (int i = 0; i < ne; i++) {
                int a = b.readVarInt();
                int c = b.readVarInt();
                if (a >= 0 && a < nn && c >= 0 && c < nn) {
                    edges.add(new int[] {a, c});
                }
            }
            map = new MapView(cols, nodes, edges, rows);
        }
        return new Panel(title, sub, body, cards, btns, map);
    }

    public static final class Builder {
        private final Component title;
        private Component subtitle = Component.empty();
        private final List<Component> body = new ArrayList<>();
        private final List<Card> cards = new ArrayList<>();
        private final List<Btn> buttons = new ArrayList<>();
        private MapView map;

        Builder(Component title) {
            this.title = title;
        }

        public Builder sub(Component c) {
            this.subtitle = c;
            return this;
        }

        public Builder text(Component c) {
            body.add(c);
            return this;
        }

        public Builder card(ItemStack icon, Component title, Component tag, boolean enabled, Component... lines) {
            cards.add(new Card(icon, title, List.of(lines), tag, enabled));
            return this;
        }

        public Builder card(ItemStack icon, Component title, Component tag, Component... lines) {
            return card(icon, title, tag, true, lines);
        }

        /** A route map above the cards (see {@link MapView}). */
        public Builder map(MapView map) {
            this.map = map;
            return this;
        }

        public Builder button(String label, int style) {
            buttons.add(new Btn(Component.literal(label), style));
            return this;
        }

        public Panel build() {
            return new Panel(title, subtitle, List.copyOf(body), List.copyOf(cards), List.copyOf(buttons), map);
        }
    }
}
