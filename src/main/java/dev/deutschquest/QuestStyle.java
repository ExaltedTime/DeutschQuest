package dev.deutschquest;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Gives every quest of the FTB book its own look: a plate behind the item (colour by kind of task), a button shape by kind,
 * a bigger hexagon for the first quest of a chain and a big golden gear for the last one. Pure text work, done when the book is written.
 */
final class QuestStyle {
    private static final Pattern ICON = Pattern.compile("icon: \"([^\"]+:[^\"]+)\"");
    private static final Pattern TYPE = Pattern.compile("type: \"(\\w+)\"");
    private static final String PLATES = "deutschquest:textures/quests/icons/plate_";

    private QuestStyle() {
    }

    /** The kind of the quest's first task that is not a plain checkmark ("item" if nothing else is there). */
    static String kind(String body) {
        int tasks = body.indexOf("tasks: [");
        String t = tasks < 0 ? body : body.substring(tasks);
        int rewards = t.indexOf("rewards: [");
        if (rewards >= 0) {
            t = t.substring(0, rewards);
        }
        Matcher m = TYPE.matcher(t);
        String found = null;
        while (m.find()) {
            String k = m.group(1);
            if (!k.equals("checkmark")) {
                found = k;
                break;
            }
            found = "checkmark";
        }
        if (found == null) {
            return "item";
        }
        switch (found) {
            case "structure": case "biome": case "dimension": case "kill": case "checkmark":
                return found;
            case "advancement":
                return "advance";
            default:
                return "item";
        }
    }

    static String shape(String kind) {
        switch (kind) {
            case "structure": return "octagon";
            case "biome": return "circle";
            case "dimension": return "diamond";
            case "kill": return "pentagon";
            case "advance": return "rsquare";
            case "checkmark": return "heart";
            default: return "square";
        }
    }

    private static boolean boss(String body) {
        return body.contains("ender_dragon") || body.contains("minecraft:wither\"") || body.contains("minecraft:warden") || body.contains("elder_guardian");
    }

    /**
     * Rewrites "icon: \"ns:item\"" into a layered custom icon and adds shape and size.
     * @param start the first quest of a chain that others build on
     * @param end the last quest of a long chain
     */
    static String apply(String body, boolean start, boolean end) {
        Matcher m = ICON.matcher(body);
        if (!m.find()) {
            return body;
        }
        String item = m.group(1);
        String kind = kind(body);
        boolean goal = end || boss(body);
        String plate = goal ? "goal" : start ? "start" : kind.equals("checkmark") ? "check" : kind;
        String shape = goal ? "gear" : start ? "hexagon" : shape(kind);
        String size = goal ? "1.5d" : start ? "1.25d" : kind.equals("item") ? "1.0d" : "1.1d";
        String icon = "icon: { id: \"ftbquests:custom_icon\", Count: 1b, tag: { Icon: \"" + PLATES + plate + ".png + item:" + item + "; padding=3\" } },"
                + " shape: \"" + shape + "\", size: " + size;
        return body.substring(0, m.start()) + icon + body.substring(m.end());
    }
}
