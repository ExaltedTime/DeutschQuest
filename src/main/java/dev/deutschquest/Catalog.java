package dev.deutschquest;

import java.util.ArrayList;
import java.util.List;

/** Everything that can be studied (vocabulary and grammar) in one place. */
public final class Catalog {
    private Catalog() {}

    public static Item get(String id) {
        Word w = Vocab.BY_ID.get(id);
        return w != null ? w : Grammar.BY_ID.get(id);
    }

    public static boolean exists(String id) {
        return Vocab.BY_ID.containsKey(id) || Grammar.BY_ID.containsKey(id);
    }

    public static List<Item> all() {
        List<Item> out = new ArrayList<>(Vocab.ALL.size() + Grammar.ALL.size());
        out.addAll(Vocab.ALL);
        out.addAll(Grammar.ALL);
        return out;
    }

    /** category null = everything, "grammatik" = all grammar, a topic key, or a vocabulary category. */
    public static boolean matches(Item it, String category) {
        if (category == null || category.isEmpty()) {
            return true;
        }
        if (it instanceof GrammarItem g) {
            return category.equals("grammatik") || g.topic().equals(category) || Foci.covers(category, g.topic());
        }
        return it instanceof Word w && w.category().equals(category);
    }

    public static boolean validCategory(String c) {
        return c == null || c.equals("grammatik") || Vocab.CATEGORIES.containsKey(c) || Grammar.TOPICS.containsKey(c) || Foci.isFocusCategory(c);
    }
}
