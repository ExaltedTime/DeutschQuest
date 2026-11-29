package dev.deutschquest;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

/** One written book per mod with every story entry (Fundstück) you have found, so you can read them again. Rebuilt on each find. */
public final class Journal {
    private static final String KEY = "dq_journal";
    private static final int PAGE_CHARS = 210;
    private static final int MAX_PAGES = 98;

    private Journal() {}

    public static void update(ServerPlayer p, PlayerData d, String mod, String modName) {
        List<Lore.Entry> found = new ArrayList<>();
        for (Lore.Entry e : Lore.BY_ID.values()) {
            if (e.mod().equals(mod) && d.lore.contains(e.key())) {
                found.add(e);
            }
        }
        if (found.isEmpty()) {
            return;
        }
        List<String> pages = new ArrayList<>();
        pages.add("§l" + modName + "§r\n§8Fundstücke\n\n" + found.size() + " von " + Lore.countFor(mod) + " Einträgen gefunden.\n\n§7Gesammelt beim Spielen.");
        for (Lore.Entry e : found) {
            List<String> chunks = split(e.item().context(), PAGE_CHARS);
            for (int i = 0; i < chunks.size(); i++) {
                String head = i == 0 ? "§l" + e.title() + "§r\n\n" : "";
                pages.add(head + chunks.get(i));
            }
            pages.add("§8" + e.title() + "§r\n\n§nRichtig war:§r\n" + e.item().firstAnswer() + "\n\n§7" + e.item().ruleDe());
        }
        while (pages.size() > MAX_PAGES) {
            pages.remove(1); // drop the oldest entry pages, keep the cover
        }
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag nbt = book.getOrCreateTag();
        String title = "Fundstücke · " + modName;
        nbt.putString("title", title.length() > 32 ? title.substring(0, 32) : title);
        nbt.putString("author", "DeutschQuest");
        nbt.putString(KEY, mod);
        ListTag list = new ListTag();
        for (String page : pages) {
            list.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(page))));
        }
        nbt.put("pages", list);
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Items.WRITTEN_BOOK) && s.hasTag() && mod.equals(s.getTag().getString(KEY))) {
                p.getInventory().setItem(i, book);
                return;
            }
        }
        Quiz.give(p, book);
        p.sendSystemMessage(Msg.bi("Neues Tagebuch: " + title, "New journal: " + title, net.minecraft.ChatFormatting.GOLD));
    }

    private static List<String> split(String text, int max) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ")) {
            if (cur.length() + word.length() + 1 > max && cur.length() > 0) {
                out.add(cur.toString().trim());
                cur.setLength(0);
            }
            cur.append(word).append(' ');
        }
        if (cur.length() > 0) {
            out.add(cur.toString().trim());
        }
        return out;
    }
}
