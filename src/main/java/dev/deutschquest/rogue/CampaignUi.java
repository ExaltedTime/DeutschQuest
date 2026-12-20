package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import dev.deutschquest.Net;
import dev.deutschquest.Panel;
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
 * sure it is) and the evaluation of a file, which reveals more of a lead. None of it is needed to go: the extraction point and the compass are always there, and the evaluation only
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
                .text(Ui.gray("Keine Aufträge, sondern Spuren: Jede bleibt, bis du ihr gefolgt bist. Am Lesepult erfährst du vorher mehr über Gegner und Gelände."));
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
        if (!entries.isEmpty() || !hints.isEmpty() || !s.history.isEmpty()) {
            b.map(routeMap(s, entries, hints));
            b.text(Ui.gray("Gestrichelte Linien führen von einer Spur zu dem, was sie verrät. Ring: grün Oberwelt, rot Nether, violett Ende. Ein Haken heißt erledigt."));
        }
        b.button("Journal", 0);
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

    private static int realmTint(Family f) {
        return switch (f.realm()) {
            case "nether" -> 0xFFE86040;
            case "end" -> 0xFFB070E0;
            default -> 0xFF6CC070;
        };
    }

    /**
     * The route map of the planning room: one place for each lead you can follow (clickable), each hint at something the camp is not ready for (veiled), and each kind of
     * expedition you have done (ticked), in a column for the camp tier it belongs to, joined by a line wherever finishing one can reveal the other.
     */
    static Panel.MapView routeMap(CampaignState s, List<Lead> entries, List<Lead> hints) {
        List<Component> labels = new ArrayList<>();
        List<Family> fams = new ArrayList<>();
        List<Item> icons = new ArrayList<>();
        List<Integer> state = new ArrayList<>();
        List<Integer> card = new ArrayList<>();
        List<Integer> col = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < entries.size(); i++) {
            Lead l = entries.get(i);
            Family f = Families.get(l.family);
            if (f == null || !seen.add(l.family)) {
                continue;
            }
            fams.add(f);
            labels.add(Component.literal(titleOf(l)));
            icons.add(l.isRecovery() ? Items.CHEST : iconOf(f));
            state.add(l.isRecovery() ? 3 : 1);
            card.add(i);
            col.add(Math.max(0, Math.min(2, Math.max(l.minTier, f.minTier()) - 1)));
        }
        for (int j = 0; j < hints.size(); j++) {
            Lead h = hints.get(j);
            Family f = Families.get(h.family);
            if (f == null || !seen.add(h.family)) {
                continue;
            }
            fams.add(f);
            labels.add(Component.literal(f.title()));
            icons.add(iconOf(f));
            state.add(0);
            card.add(entries.size() + j);
            col.add(Math.max(0, Math.min(2, Math.max(h.minTier, f.minTier()) - 1)));
        }
        int done = 0;
        for (int k = s.history.size() - 1; k >= 0 && done < 8; k--) {
            CampaignState.History h = s.history.get(k);
            Family f = Families.get(h.family());
            if (f == null || !seen.add(h.family())) {
                continue;
            }
            done++;
            fams.add(f);
            labels.add(Component.literal(f.title()));
            icons.add(iconOf(f));
            state.add(2);
            card.add(-1);
            col.add(Math.max(0, Math.min(2, f.minTier() - 1)));
        }
        int[] perCol = new int[3];
        int rows = 1;
        List<int[]> slot = new ArrayList<>();
        for (int c : col) {
            slot.add(new int[] {c, perCol[c]++});
            rows = Math.max(rows, perCol[c]);
        }
        List<Panel.MapNode> nodes = new ArrayList<>();
        for (int i = 0; i < fams.size(); i++) {
            int[] sl = slot.get(i);
            float x = (sl[0] + 0.5f) / 3f + (sl[1] % 2 == 0 ? -0.06f : 0.06f);
            float y = (sl[1] + 0.5f) / rows;
            nodes.add(new Panel.MapNode(x, y, new ItemStack(icons.get(i)), labels.get(i), state.get(i), card.get(i), realmTint(fams.get(i))));
        }
        List<int[]> edges = new ArrayList<>();
        for (int a = 0; a < fams.size(); a++) {
            for (Family.Unlock u : fams.get(a).unlocks()) {
                for (int b = 0; b < fams.size(); b++) {
                    if (a != b && fams.get(b).id().equals(u.family())) {
                        edges.add(new int[] {a, b});
                    }
                }
            }
        }
        return new Panel.MapView(List.of(Component.literal("Stufe 1  ·  Lager"), Component.literal("Stufe 2  ·  Siedlung"), Component.literal("Stufe 3  ·  Operationen")), nodes, edges, rows);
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
        boolean canEvaluate = rec == null && Integer.bitCount(l.mask) < FIELDS.length;
        if (canEvaluate) {
            b.button("Akte auswerten (" + Research.intelLevels(Integer.bitCount(l.mask)) + " Level)", 3);
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i == 0) {
                dev.deutschquest.Msg.actionbar(p, Component.literal("Die Expedition wird vorbereitet …").withStyle(ChatFormatting.AQUA));
                String err = Campaign.startLead(p, l.id);
                if (err != null) {
                    Ui.result(p, Component.literal("Aufbruch nicht möglich").withStyle(ChatFormatting.RED), List.of(Ui.white(err)), () -> openMap(p, d));
                }
            } else if (canEvaluate && i == 1) {
                evaluate(p, d, l);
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

    // ------------------------------------------------------------------ evaluating a file

    /**
     * Reading the file of a lead (it costs experience levels) reveals one more field of the plan (who waits there, what the ground is like, what can be found, how
     * dangerous it is). It never changes the fight, only what is known beforehand.
     */
    static void evaluate(ServerPlayer p, RogueData d, Lead l) {
        Family f = Families.get(l.family);
        int known = Integer.bitCount(l.mask);
        if (f == null || known >= FIELDS.length) {
            openMap(p, d);
            return;
        }
        String site = siteOf(f);
        Research.buyIntel(p, titleOf(l), Research.intelLevels(known), () -> {
            if (Integer.bitCount(l.mask) == known) {
                l.mask |= FIELDS[known];
                d.setDirty();
                p.sendSystemMessage(Component.literal("✔ Die Akte verrät mehr: Aufklärung " + (known + 1) + " von " + FIELDS.length + ".").withStyle(ChatFormatting.GREEN));
            }
            detail(p, d, l);
        }, () -> detail(p, d, l));
    }

    /** The research lectern's list of leads whose file can be evaluated. */
    public static void openFiles(ServerPlayer p, RogueData d, Runnable back) {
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
                evaluate(p, d, list.get(i));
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

    /**
     * The journal: what you are doing now (on an expedition: the jobs and how far each is), what the camp still needs for its next tier, what you last went out with,
     * and three books behind it: every expedition so far, the clues you carry home, the camp and who lives in it. It opens from the map, with the J key, and works on an
     * expedition too.
     */
    public static void openJournal(ServerPlayer p, RogueData d) {
        CampaignState s = d.campaign;
        RogueData.Rec r = d.of(p.getUUID());
        Missions.Run run = Missions.RUNS.get(p.getUUID());
        int wins = 0;
        for (CampaignState.History h : s.history) {
            wins += h.outcome().equals("SUCCESS") ? 1 : 0;
        }
        Panel.Builder b = Panel.of(Component.literal("Journal")).sub(Ui.aqua(s.history.size() + (s.history.size() == 1 ? " Expedition" : " Expeditionen") + " (" + wins + " gelungen)  ·  " + s.clues.size() + (s.clues.size() == 1 ? " Hinweis" : " Hinweise")));
        if (run != null) {
            b.text(Ui.yellow("Gerade unterwegs: " + run.offer.title()));
            if (run.lead != null && !run.objectives.isEmpty()) {
                for (Objectives.Obj o : run.objectives) {
                    String prog = o.done ? "" : o.count > 1 && o.progress > 0 ? "  (" + o.progress + " von " + o.count + ")" : "";
                    b.text(flag(o.done, (o.optional ? "Nebenher: " : "") + Objectives.label(o) + prog));
                }
            } else {
                b.text(Ui.gray(run.done ? "Der Auftrag ist erfüllt: zurück zum Rückholstein." : "Erfülle den Auftrag und kehre zum Rückholstein zurück."));
            }
        } else {
            b.text(Ui.white("Gerade im Lager. Am Kartentisch wartest du auf die nächste Spur."));
        }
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
        if (!r.lastLoadout.isEmpty()) {
            List<String> names = new ArrayList<>();
            for (net.minecraft.nbt.Tag t : r.lastLoadout) {
                ItemStack st = ItemStack.of((net.minecraft.nbt.CompoundTag) t);
                if (!st.isEmpty() && names.size() < 6) {
                    names.add((st.getCount() > 1 ? st.getCount() + " × " : "") + st.getHoverName().getString());
                }
            }
            b.text(Ui.gray("Zuletzt mitgenommen: " + String.join(", ", names) + (r.lastLoadout.size() > names.size() ? " …" : "")));
        }
        b.card(Ui.icon(Items.WRITABLE_BOOK), Ui.white("Einsatzbuch"), Ui.aqua(String.valueOf(s.history.size())), Ui.gray("Jede Expedition bisher: wohin, und wie sie ausging."));
        b.card(Ui.icon(Items.PAPER), Ui.white("Hinweise"), Ui.aqua(String.valueOf(s.clues.size())), Ui.gray("Was du von Expeditionen mitgebracht hast, und wie sicher es ist."));
        b.card(Ui.icon(Items.CAMPFIRE), Ui.white("Lager"), Ui.aqua("Stufe " + d.tier), Ui.gray("Wer im Lager lebt, und was gebaut ist."));
        if (run == null) {
            b.button("Karte", 0);
        }
        b.button("Schließen", 0);
        boolean map = run == null;
        Net.panel(p, b.build(), i -> {
            switch (i) {
                case 0 -> openHistory(p, d);
                case 1 -> openClues(p, d);
                case 2 -> openCampPage(p, d);
                case 3 -> {
                    if (map) {
                        openMap(p, d);
                    }
                }
                default -> { }
            }
        });
    }

    private static void openHistory(ServerPlayer p, RogueData d) {
        CampaignState s = d.campaign;
        Panel.Builder b = Panel.of(Component.literal("Einsatzbuch")).sub(Ui.aqua(s.history.size() + (s.history.size() == 1 ? " Eintrag" : " Einträge")));
        if (s.history.isEmpty()) {
            b.text(Ui.gray("Noch keine Expedition. Am Kartentisch findest du die erste Spur."));
        }
        int shown = 0;
        for (int k = s.history.size() - 1; k >= 0 && shown < 40; k--, shown++) {
            CampaignState.History h = s.history.get(k);
            Family f = Families.get(h.family());
            String title = f == null ? h.family() : f.title();
            String variant = f == null || f.isExplore() ? "" : f.variant(h.variant()).title();
            Component tag = switch (h.outcome()) {
                case "SUCCESS" -> Ui.green("gelungen");
                case "DEATH" -> Ui.red("gescheitert");
                default -> Ui.yellow("abgebrochen");
            };
            b.card(Ui.icon(f == null ? Items.FILLED_MAP : iconOf(f)), Ui.white(title), tag, false, Ui.gray((variant.isEmpty() ? "" : variant + "  ·  ") + "Expedition Nr. " + h.run()));
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> openJournal(p, d));
    }

    private static void openClues(ServerPlayer p, RogueData d) {
        CampaignState s = d.campaign;
        Panel.Builder b = Panel.of(Component.literal("Hinweise")).sub(Ui.aqua(s.clues.size() + (s.clues.size() == 1 ? " Hinweis" : " Hinweise")));
        if (s.clues.isEmpty()) {
            b.text(Ui.gray("Noch keine Hinweise. Sie entstehen auf Expeditionen und führen zu neuen Spuren."));
        }
        List<CampaignState.Clue> clues = new ArrayList<>(s.clues.values());
        for (int k = clues.size() - 1, shown = 0; k >= 0 && shown < 40; k--, shown++) {
            CampaignState.Clue c = clues.get(k);
            Family f = Families.get(c.family());
            Component tag = c.reliability() >= 3 ? Ui.green(sure(c.reliability())) : c.reliability() == 2 ? Ui.aqua(sure(c.reliability())) : Ui.gray(sure(c.reliability()));
            b.card(Ui.icon(f == null ? Items.PAPER : iconOf(f)), Ui.white(f == null ? "Hinweis" : f.title()), tag, false, Ui.gray(c.text()));
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> openJournal(p, d));
    }

    private static void openCampPage(ServerPlayer p, RogueData d) {
        CampaignState s = d.campaign;
        Panel.Builder b = Panel.of(Component.literal("Lager")).sub(Ui.aqua("Stufe " + d.tier));
        if (s.residents.isEmpty()) {
            b.text(Ui.gray("Im Lager lebt noch niemand außer dir. Händler und Tierpfleger musst du erst auf einer Expedition finden."));
        } else {
            b.text(Ui.green("Im Lager leben: " + String.join(", ", s.residents.stream().map(Campaign::roleName).toList())));
        }
        boolean any = false;
        for (String f : Facilities.ALL) {
            int lv = s.level(f);
            if (lv > 0) {
                any = true;
                b.text(Ui.white("✔ " + Facilities.title(f) + (lv > 1 ? " (Stufe " + lv + ")" : "")));
            }
        }
        if (!any) {
            b.text(Ui.gray("Noch keine Werkstätten gebaut. Sie entstehen am Pult der Forschung unter „Werkstätten“, sobald die Spuren dafür gefunden sind."));
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> openJournal(p, d));
    }

    private static Component flag(boolean done, String text) {
        return Component.literal((done ? "✔ " : "○ ") + text).withStyle(done ? ChatFormatting.GREEN : ChatFormatting.GRAY);
    }
}
