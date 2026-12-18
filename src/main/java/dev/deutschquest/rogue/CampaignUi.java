package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import dev.deutschquest.Lore;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import dev.deutschquest.Quiz;
import dev.deutschquest.campaign.CampaignState;
import dev.deutschquest.campaign.Families;
import dev.deutschquest.campaign.Family;
import dev.deutschquest.campaign.Lead;
import dev.deutschquest.campaign.LeadGraph;
import dev.deutschquest.campaign.Recovery;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The planning room's screens: the map (leads, not coordinates), the dossier of a lead with the plan the player has pieced together, the journal (what is known and how
 * sure it is) and the German study that reveals more of a lead. None of it is needed to go: the extraction point and the compass are always there, and the study only
 * changes how much of the enemy, the ground and the loot is known beforehand.
 */
public final class CampaignUi {
    private CampaignUi() {}

    private static final int[] FIELDS = {Lead.STRUCTURE, Lead.THREATS, Lead.HAZARDS, Lead.LOOT, Lead.RISK};

    static Item iconOf(Family f) {
        return switch (f.id()) {
            case "village" -> Items.EMERALD;
            case "mine" -> Items.IRON_PICKAXE;
            case "witch" -> Items.CAULDRON;
            case "igloo" -> Items.SNOWBALL;
            case "outpost" -> Items.CROSSBOW;
            case "mansion" -> Items.DARK_OAK_LOG;
            case "border_patrol", "convoy" -> Items.SPYGLASS;
            case "occupied_village", "anomaly_village" -> Items.EMERALD;
            case "fort_outpost" -> Items.IRON_SWORD;
            case "archaeology", "excavation", "deep_trace", "ancient_city_hint" -> Items.BRUSH;
            case "explore_sea", "lost_fleet" -> Items.OAK_BOAT;
            case "sunken_archives" -> Items.NAUTILUS_SHELL;
            case "monument" -> Items.PRISMARINE_SHARD;
            case "explore_portal" -> Items.OBSIDIAN;
            case "explore_nether_crimson", "explore_nether_basalt", "explore_nether_soul" -> Items.NETHERRACK;
            case "fortress" -> Items.NETHER_BRICKS;
            case "bastion" -> Items.GILDED_BLACKSTONE;
            case "ancient_city", "anomaly_echo" -> Items.SCULK_SHRIEKER;
            case "anomaly_ort" -> Items.COMPASS;
            case "anomaly_widerspruch" -> Items.FILLED_MAP;
            case "stronghold" -> Items.ENDER_EYE;
            case "end_city" -> Items.PURPUR_BLOCK;
            case "dragon" -> Items.DRAGON_HEAD;
            case "wither", "wither_lab" -> Items.WITHER_SKELETON_SKULL;
            case "anomaly_stille" -> Items.LANTERN;
            default -> Items.FILLED_MAP;
        };
    }

    /** The structure whose story entry a family reads (a boss fight reads the one of its realm). */
    static String siteOf(Family f) {
        if (f.isBoss()) {
            return f.id().equals("dragon") ? "minecraft:end_city" : "minecraft:fortress";
        }
        return f.isExplore() ? f.pois().get(0).site() : f.sites().get(0);
    }

    static String titleOf(Lead l) {
        Family f = Families.get(l.family);
        if (l.isRecovery()) {
            return "Bergung: " + (f == null ? "Ausrüstung" : f.title());
        }
        return f == null ? l.family : f.title();
    }

    private static String stateWord(Lead l, int tier) {
        if (l.isRecovery()) {
            return "Bergung";
        }
        if (l.minTier > tier) {
            return "Hinweis";
        }
        return switch (l.status) {
            case UNCERTAIN -> "unsicher";
            case IDENTIFIED -> "erkannt";
            case AVAILABLE -> "bereit";
            case VISITED -> "besucht";
        };
    }

    // ------------------------------------------------------------------ the map

    public static void openMap(ServerPlayer p, RogueData d) {
        Campaign.ensure(p.server);
        CampaignState s = d.campaign;
        List<Lead> entries = new ArrayList<>(s.recoveryLeads());
        List<Lead> avail = s.available(d.tier);
        avail.sort(Comparator.comparingInt((Lead l) -> l.minTier).thenComparing(l -> l.id));
        entries.addAll(avail.subList(0, Math.min(8, avail.size())));
        int shownHints = 0;
        List<Lead> hints = new ArrayList<>();
        for (Lead h : s.hints(d.tier)) {
            if (shownHints++ < 3) {
                hints.add(h);
            }
        }
        Panel.Builder b = Panel.of(Component.literal("Einsatzkarte"))
                .sub(Ui.aqua("Lagerstufe " + d.tier + "  ·  " + avail.size() + (avail.size() == 1 ? " Spur" : " Spuren")))
                .text(Ui.gray("Keine Aufträge, sondern Spuren: Jede ist ein Grund, irgendwohin zu gehen. Sie bleiben, bis du sie verfolgt hast. Wer sich vorher am Lesepult kundig macht, erfährt mehr über Gegner und Gelände."));
        if (entries.isEmpty()) {
            b.text(Ui.gray("Gerade ist keine Spur bekannt."));
        }
        for (Lead l : entries) {
            Family f = Families.get(l.family);
            if (f == null) {
                continue;
            }
            Component tag = l.isRecovery() ? Ui.yellow("Bergung") : Component.literal(Ui.stars(Integer.bitCount(l.mask), 5)).withStyle(Integer.bitCount(l.mask) >= 5 ? ChatFormatting.GREEN : ChatFormatting.AQUA);
            List<Component> lines = new ArrayList<>();
            if (l.isRecovery()) {
                Recovery rec = s.recoveries.get(l.recovery);
                lines.add(Ui.gray(rec == null ? "" : rec.outstanding.size() + " Stücke verloren" + (rec.failures > 0 ? "  ·  " + rec.failures + " Fehlschläge" : "")));
            } else {
                lines.add(Ui.gray(f.isExplore() ? "Erkundung  ·  Stufe " + f.danger() : f.variant(l.variant).title() + "  ·  Stufe " + f.danger()));
            }
            b.card(Ui.icon(l.isRecovery() ? Items.CHEST : iconOf(f)), Ui.white(titleOf(l)), tag, lines.toArray(new Component[0]));
        }
        for (Lead h : hints) {
            Family f = Families.get(h.family);
            if (f != null) {
                List<String> unmet = s.unmet(h);
                String why = unmet.isEmpty() ? "Dafür ist das Lager noch nicht bereit." : "Braucht noch: " + String.join(", ", unmet.stream().map(CampaignUi::needName).toList()) + ".";
                b.card(Ui.icon(iconOf(f)), Ui.gray(f.title()), Ui.gray("Hinweis"), false, Ui.gray(why));
            }
        }
        int cards = entries.size() + hints.size();
        if (TestMode.on()) {
            b.card(Ui.icon(Items.COMMAND_BLOCK), Ui.white("Alle Ziele"), Ui.yellow("Testmodus"), Ui.gray("Jede Anlage von Minecraft einzeln, mit Beute oder Jagdziel."));
            cards++;
        }
        b.button("Journal", 2);
        b.button("Schließen", 0);
        final int count = entries.size();
        final int hintCount = hints.size();
        final int total = cards;
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < count) {
                detail(p, d, entries.get(i));
            } else if (i >= count && i < count + hintCount) {
                p.sendSystemMessage(Component.literal("Das ist erst ein Hinweis. Baue das Lager am Lagerfeuer aus, dann wird daraus eine Spur.").withStyle(ChatFormatting.YELLOW));
            } else if (TestMode.on() && i == total - 1) {
                RogueUi.openAllMissions(p, d);
            } else if (i == total) {
                openJournal(p, d);
            }
        });
    }

    // ------------------------------------------------------------------ one lead

    static void detail(ServerPlayer p, RogueData d, Lead l) {
        Family f = Families.get(l.family);
        if (f == null) {
            return;
        }
        CampaignState s = d.campaign;
        RogueData.Rec r = d.of(p.getUUID());
        Recovery rec = l.isRecovery() ? s.recoveries.get(l.recovery) : null;
        Family.Variant v = f.variant(l.variant);
        Panel.Builder b = Panel.of(Component.literal(titleOf(l)))
                .sub(Component.literal((l.isRecovery() ? "Bergung" : f.isExplore() ? "Erkundung" : v.title()) + "  ·  Stufe " + f.danger()).withStyle(Ui.tierColor(Math.max(1, Math.min(4, f.danger())))));
        if (rec != null) {
            b.text(Ui.white("Beim letzten Mal hast du alles verloren, was du dabeihattest: " + rec.outstanding.size() + " Stücke liegen noch dort, in Kisten oder bei den Wächtern. Nur was du zum Rückholstein trägst, kommt heim."));
            if (rec.failures > 0) {
                b.text(Ui.red(rec.failures + (rec.failures == 1 ? " Versuch ist" : " Versuche sind") + " gescheitert. Die Wächter werden mit jedem Fehlschlag stärker."));
            } else {
                b.text(Ui.gray("Die Wächter sind etwas stärker als beim ersten Mal. Das Gelände sieht anders aus."));
            }
        } else {
            b.text(Ui.white(f.story()));
            if (!v.story().isEmpty()) {
                b.text(Ui.white("Plan: " + v.story()));
            }
            if (!l.sources.isEmpty()) {
                List<String> how = new ArrayList<>();
                for (String id : l.sources) {
                    CampaignState.Clue c = s.clues.get(id);
                    if (c != null) {
                        how.add(c.text());
                    }
                }
                if (!how.isEmpty()) {
                    b.text(Ui.gray("Woher du das weißt: " + how.get(0)));
                }
            }
        }
        // what research has revealed so far
        if (rec == null) {
            b.text(Ui.aqua("Aufklärung " + Ui.stars(Integer.bitCount(l.mask), 5)));
            if ((l.mask & Lead.STRUCTURE) != 0) {
                Family fam = f;
                String where = fam.isBoss() ? "eine eigene Kampfarena" : fam.isExplore() ? String.join(", ", fam.pois().stream().map(x -> Vanilla.title(x.site())).distinct().limit(4).toList()) : String.join(", ", fam.sites().stream().map(Vanilla::title).distinct().limit(4).toList());
                b.text(Ui.gray("Mögliche Ziele: " + where));
            }
            if ((l.mask & Lead.THREATS) != 0) {
                b.text(Ui.gray("Gegner: " + threatsOf(f)));
            }
            if ((l.mask & Lead.HAZARDS) != 0) {
                b.text(Ui.gray(f.isExplore() ? "Gelände: weites, offenes Land mit mehreren Orten, dazwischen Wildnis." : "Gelände: die Anlage liegt etwa in der Mitte des abgesperrten Gebiets."));
            }
            if ((l.mask & Lead.LOOT) != 0) {
                b.text(Ui.gray("Beute: " + lootOf(f)));
            }
            if ((l.mask & Lead.RISK) != 0) {
                b.text(Ui.gray("Gefahr: " + riskOf(f)));
            }
            if (l.mask == 0) {
                b.text(Ui.gray("Noch nichts über Gegner, Gelände und Beute bekannt. Die Akte am Lesepult hilft, ist aber nicht nötig."));
            }
        }
        int carried = r.loadout.size();
        b.text(carried == 0 ? Ui.red("Deine Ausrüstung ist leer: Du würdest ohne alles aufbrechen. Leg sie im Nebenraum der Lagerhalle bereit.") : Ui.green("Du nimmst " + carried + " Gegenstände aus dem Ausrüstungsraum mit."));
        if (d.tier >= 3 && r.wolves > 0) {
            b.text(Ui.green(Math.min(r.wolves, Companions.cap(d)) + (Math.min(r.wolves, Companions.cap(d)) == 1 ? " Wolf begleitet" : " Wölfe begleiten") + " dich."));
        }
        b.text(TestMode.on() ? Ui.yellow("Testmodus: Es geht nichts verloren, und der Rückruf (Echo-Splitter) bringt dich sofort zurück.")
                : Ui.red("Wer stirbt, verliert alles Mitgenommene und Gefundene. Es bleibt als Bergungsauftrag erhalten, aber die Wächter werden stärker."));
        b.button(carried == 0 ? "Trotzdem aufbrechen" : "Aufbrechen", carried == 0 ? 2 : 1);
        boolean study = rec == null && Integer.bitCount(l.mask) < FIELDS.length;
        if (study) {
            b.button(dev.deutschquest.Settings.germanResearch ? "Akte studieren (Deutsch)" : "Akte auswerten (" + Research.intelLevels(Integer.bitCount(l.mask)) + " Level)", 3);
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i == 0) {
                dev.deutschquest.Msg.actionbar(p, Component.literal("Die Expedition wird vorbereitet …").withStyle(ChatFormatting.AQUA));
                String err = Campaign.startLead(p, l.id);
                if (err != null) {
                    Ui.result(p, Component.literal("Aufbruch nicht möglich").withStyle(ChatFormatting.RED), List.of(Ui.white(err)), () -> openMap(p, d));
                }
            } else if (study && i == 1) {
                study(p, d, l);
            } else {
                openMap(p, d);
            }
        });
    }

    private static String threatsOf(Family f) {
        String site = siteOf(f);
        List<String> out = new ArrayList<>();
        for (Threats.Guard g : Threats.plan(site).guards()) {
            net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(g.type());
            if (id != null && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                out.add(net.minecraft.network.chat.Component.translatable(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(id).getDescriptionId()).getString());
            }
        }
        return out.isEmpty() ? "nichts Bestimmtes" : String.join(", ", out.stream().distinct().toList());
    }

    private static String lootOf(Family f) {
        var prof = dev.deutschquest.campaign.Rewards.all().get(f.reward());
        if (prof == null) {
            return "unbekannt";
        }
        List<String> names = new ArrayList<>();
        for (var e : prof.common()) {
            net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(e.item());
            if (id != null && net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)) {
                names.add(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)).getHoverName().getString());
            }
            if (names.size() >= 4) {
                break;
            }
        }
        return String.join(", ", names);
    }

    private static String riskOf(Family f) {
        String site = siteOf(f);
        int n = 0;
        for (Threats.Guard g : Threats.plan(site).guards()) {
            n += Math.max(0, g.count());
        }
        return n <= 5 ? "gering" : n <= 10 ? "mittel" : "hoch";
    }

    // ------------------------------------------------------------------ German study

    /**
     * Reading the file of a lead and answering the question about it reveals one more field of the plan (who waits there, what the ground is like, what can be found, how
     * dangerous it is). A wrong answer changes nothing and may be tried again. It never changes the fight, only what is known beforehand.
     */
    static void study(ServerPlayer p, RogueData d, Lead l) {
        Family f = Families.get(l.family);
        int known = Integer.bitCount(l.mask);
        if (f == null || known >= FIELDS.length) {
            openMap(p, d);
            return;
        }
        String site = siteOf(f);
        if (!dev.deutschquest.Settings.germanResearch) {
            Research.buyIntel(p, titleOf(l), Research.intelLevels(known), () -> {
                if (Integer.bitCount(l.mask) == known) {
                    l.mask |= FIELDS[known];
                    d.setDirty();
                    p.sendSystemMessage(Component.literal("✔ Die Akte verrät mehr: Aufklärung " + (known + 1) + " von " + FIELDS.length + ".").withStyle(ChatFormatting.GREEN));
                }
                detail(p, d, l);
            }, () -> detail(p, d, l));
            return;
        }
        List<Lore.Entry> entries = Lore.BY_TRIGGER.getOrDefault("structure:" + Vanilla.dossier(site), List.of());
        if (entries.isEmpty()) {
            Ui.result(p, Component.literal("Keine Akte").withStyle(ChatFormatting.YELLOW), List.of(Ui.white("Zu dieser Spur gibt es keine Akte zum Lesen.")), () -> detail(p, d, l));
            return;
        }
        Lore.Entry e = entries.get(0);
        if (known > 0) { // later fields: another file of the same mod, so the question is not the same again
            List<Lore.Entry> more = new ArrayList<>();
            for (Lore.Entry x : Lore.BY_ID.values()) {
                if (x.mod().equals(e.mod()) && !x.key().equals(e.key())) {
                    more.add(x);
                }
            }
            if (!more.isEmpty()) {
                e = more.get(Math.floorMod(site.hashCode() + known * 7919, more.size()));
            }
        }
        Component intro = Component.literal("Akte · " + e.title()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("   (Spur: " + titleOf(l) + ")").withStyle(ChatFormatting.GRAY));
        boolean ok = Quiz.askResearch(p, e.item(), false, intro, v -> {
            if (v == dev.deutschquest.Answers.Verdict.CORRECT && Integer.bitCount(l.mask) == known) {
                l.mask |= FIELDS[known];
                d.of(p.getUUID()).wissen += 3;
                d.setDirty();
                p.sendSystemMessage(Component.literal("✔ Die Akte verrät mehr: Aufklärung " + (known + 1) + " von " + FIELDS.length + " (+3 Wissen).").withStyle(ChatFormatting.GREEN));
            } else {
                p.sendSystemMessage(Component.literal("Die Akte bleibt unvollständig. Lies sie noch einmal und versuche es erneut. Gehen kannst du trotzdem.").withStyle(ChatFormatting.YELLOW));
            }
        });
        if (!ok) {
            p.sendSystemMessage(Component.literal("Eine andere Frage ist noch offen.").withStyle(ChatFormatting.YELLOW));
        }
    }

    /** The research lectern's list of leads to study. */
    public static void openStudy(ServerPlayer p, RogueData d, Runnable back) {
        Campaign.ensure(p.server);
        List<Lead> list = new ArrayList<>();
        for (Lead l : d.campaign.available(d.tier)) {
            if (list.size() < 8) {
                list.add(l);
            }
        }
        Panel.Builder b = Panel.of(Component.literal("Akten zu den Spuren"))
                .sub(Ui.aqua("Jede richtige Antwort verrät ein Feld mehr: Ziel, Gegner, Gelände, Beute, Gefahr"))
                .text(Ui.gray("Das ist freiwillig. Ohne Akte gehst du blind los: Du weißt dann nicht, was dich erwartet. Zum Ziel findest du auch so."));
        for (Lead l : list) {
            Family f = Families.get(l.family);
            b.card(Ui.icon(f == null ? Items.FILLED_MAP : iconOf(f)), Ui.white(titleOf(l)), Component.literal(Ui.stars(Integer.bitCount(l.mask), 5)).withStyle(ChatFormatting.AQUA), Integer.bitCount(l.mask) < FIELDS.length,
                    Ui.gray(Integer.bitCount(l.mask) >= FIELDS.length ? "vollständig aufgeklärt" : "noch " + (FIELDS.length - Integer.bitCount(l.mask)) + " Felder offen"));
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < list.size()) {
                study(p, d, list.get(i));
            } else if (i >= 0) {
                back.run();
            }
        });
    }

    // ------------------------------------------------------------------ the journal

    static String needName(String flag) {
        return switch (flag) {
            case LeadGraph.NETHER_ROOM -> "die Nether-Kammer";
            case LeadGraph.END_ROOM -> "die Ende-Kammer";
            case LeadGraph.DRAGON -> "der Sieg über den Enderdrachen";
            case "ritual_wither" -> "ein dokumentiertes Ritual";
            case "wither_site" -> "der Ort des Rituals";
            default -> flag;
        };
    }

    private static String sure(int rel) {
        return rel >= 3 ? "bestätigt" : rel == 2 ? "vermutlich" : "unbestätigt";
    }

    public static void openJournal(ServerPlayer p, RogueData d) {
        CampaignState s = d.campaign;
        Panel.Builder b = Panel.of(Component.literal("Journal")).sub(Ui.aqua(s.history.size() + (s.history.size() == 1 ? " Expedition" : " Expeditionen") + "  ·  " + s.clues.size() + (s.clues.size() == 1 ? " Hinweis" : " Hinweise")));
        if (d.tier <= 1) {
            b.text(Ui.white("Für den Ausbau auf Stufe 2:"));
            b.text(flag(s.has(LeadGraph.CONTACT), "Kontakt zu Überlebenden"));
            b.text(flag(s.has(LeadGraph.SECURITY), "Plünderer zurückgeschlagen"));
            b.text(flag(s.has(LeadGraph.BLUEPRINT), "Siedlungsbauplan gefunden"));
        } else if (d.tier == 2) {
            b.text(Ui.white("Für den Ausbau auf Stufe 3:"));
            b.text(flag(s.has(LeadGraph.PORTAL_COMPONENT), "Portalbauteil gesichert"));
            b.text(flag(s.has(LeadGraph.NETHER_ROOM), "Nether-Kammer gebaut (Werkstätten > Dimensionsstation)"));
            b.text(flag(s.has(LeadGraph.NETHER_EXTRACTION), "Erste Nether-Expedition"));
            b.text(flag(s.has(LeadGraph.SURVEY), "Vermessungskern"));
            b.text(flag(LeadGraph.majors(s) >= 2, "Zwei verschiedene große Operationen (" + Math.min(2, LeadGraph.majors(s)) + " von 2)"));
        } else {
            b.text(Ui.white(s.has(LeadGraph.COMPLETE) ? "Die Vanilla-Kampagne ist abgeschlossen." : "Bis zur Schwelle von Stufe 4:"));
            b.text(flag(s.has(LeadGraph.PORTAL_ACCESS), "Zugang zum Portalraum einer Festung"));
            b.text(flag(s.has(LeadGraph.END_ROOM), "Ende-Kammer gebaut"));
            b.text(flag(s.has(LeadGraph.DRAGON), "Enderdrache besiegt"));
            b.text(flag(s.has(LeadGraph.P_OVERWORLD), "Muster der Oberwelt"));
            b.text(flag(s.has(LeadGraph.P_NETHER), "Muster des Nethers"));
            b.text(flag(s.has(LeadGraph.P_END), "Muster des Endes"));
            if (s.has(LeadGraph.COMPLETE)) {
                b.text(Ui.gray("Bericht: In allen drei Dimensionen zeigen sich dieselben unmöglichen Eigenschaften, obwohl ihre Herkunft verschieden ist. Eine Erklärung gibt es nicht."));
            }
        }
        if (!s.residents.isEmpty()) {
            b.text(Ui.green("Im Lager leben: " + String.join(", ", s.residents.stream().map(Campaign::roleName).toList())));
        } else {
            b.text(Ui.gray("Im Lager lebt noch niemand außer dir. Händler und Tierpfleger musst du erst finden."));
        }
        List<CampaignState.Clue> clues = new ArrayList<>(s.clues.values());
        int from = Math.max(0, clues.size() - 6);
        for (CampaignState.Clue c : clues.subList(from, clues.size())) {
            b.text(Component.literal(sure(c.reliability()) + ": ").withStyle(ChatFormatting.AQUA).append(Component.literal(c.text()).withStyle(ChatFormatting.GRAY)));
        }
        if (clues.isEmpty()) {
            b.text(Ui.gray("Noch keine Hinweise. Sie entstehen auf Expeditionen."));
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> openMap(p, d));
    }

    private static Component flag(boolean done, String text) {
        return Component.literal((done ? "✔ " : "○ ") + text).withStyle(done ? ChatFormatting.GREEN : ChatFormatting.GRAY);
    }
}
