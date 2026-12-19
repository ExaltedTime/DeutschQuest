package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;

import dev.deutschquest.Lore;
import dev.deutschquest.Net;
import dev.deutschquest.Panel;
import dev.deutschquest.Quiz;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The camp's stations: what happens when a player uses the lectern, the smithing table and the others. */
public final class RogueUi {
    private RogueUi() {}

    /** Called for a right click on a block of the camp; true if the block is a station (the click is then ours). */
    public static boolean use(ServerPlayer p, net.minecraft.core.BlockPos pos) {
        RogueData d = RogueData.get(p.server);
        String st = Camp.stationAt(d, pos);
        if (st == null) {
            return false;
        }
        if (Net.hasDialog(p.getUUID())) {
            // a block can only be clicked with no screen open, so a menu still on record is one the client lost: forget it instead of ignoring every station for good
            Net.dropDialog(p.getUUID());
        }
        if (d.tier < Camp.minTier(st)) {
            p.sendSystemMessage(Component.literal("Das gibt es erst ab Lagerstufe " + Camp.minTier(st) + ". Bau das Lager am Lagerfeuer aus.").withStyle(ChatFormatting.YELLOW));
            return true;
        }
        switch (st) {
            case Camp.RESEARCH -> openResearch(p, d);
            case Camp.ARMORY -> Loadout.openArmory(p, d);
            case Camp.BOARD -> CampaignUi.openMap(p, d);
            case Camp.UPGRADE -> openUpgrade(p, d);
            case Camp.HALL -> Hall.open(p, d);
            case Camp.KENNEL -> Companions.open(p, d);
            case Facilities.SMITHY, Facilities.LAB, Facilities.LIBRARY, Facilities.DIMENSION, Facilities.INSTITUTE, Facilities.HOUSING -> Facilities.use(p, d, st);
            default -> {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ research

    public static void openResearch(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        int fresh = 0;
        for (String id : r.experienced.keySet()) {
            if (!r.known.contains(id)) {
                fresh++;
            }
        }
        boolean german = dev.deutschquest.Settings.germanResearch;
        Component fresh0 = fresh > 0 ? Ui.green(fresh + " neu") : Ui.gray("nichts neu");
        Panel.Builder pb = Panel.of(Component.literal("Forschung"))
                .sub(Ui.aqua("Wissen " + r.wissen + "  ·  " + r.known.size() + (r.known.size() == 1 ? " Verzauberung" : " Verzauberungen") + " erforscht"))
                .text(Ui.gray(german ? "Hier bereitest du dich vor und wertest aus, was du erlebt hast. Alles geschieht auf Deutsch, und unterwegs stört dich nichts davon. Die Aufträge selbst hängen am Kartentisch daneben."
                        : "Hier bereitest du dich vor und wertest aus, was du erlebt hast. Forschung kostet Erfahrung und Zeit; unterwegs stört dich nichts davon. Die Aufträge selbst hängen am Kartentisch daneben."))
                .card(Ui.icon(Items.FILLED_MAP), Ui.white("Einsatzaufklärung"), Ui.aqua("Akten"),
                        Ui.gray(german ? "Studiere die Akte zu einem Ziel auf Deutsch. Jede richtige Antwort verrät mehr über den Einsatz; ohne Deutsch gehst du eben mit weniger Wissen los."
                                : "Werte die Akte zu einem Ziel aus. Jede Stufe kostet Erfahrungslevel und verrät mehr über den Einsatz; ohne gehst du eben mit weniger Wissen los."))
                .card(Ui.icon(Items.WRITABLE_BOOK), Ui.white("Journal"), Ui.aqua("Lager"),
                        Ui.gray("Was dir fürs Ausbauen noch fehlt, wer im Lager lebt und was du über die Ziele weißt."))
                .card(Ui.icon(Items.ANVIL), Ui.white("Werkstätten"), Ui.aqua("Lager"),
                        Ui.gray("Schmiede, Alchemielabor und Bibliothek: Sie ziehen ein, wenn du die Menschen dafür gefunden hast."))
                .card(Ui.icon(Items.ENCHANTED_BOOK), Ui.white("Verzauberungen erforschen"), !r.researching.isEmpty() ? (d.of(p.getUUID()).researchReady <= p.server.overworld().getGameTime() ? Ui.green("fertig") : Ui.yellow("läuft")) : fresh0,
                        Ui.gray(german ? "Beschreibe auf Deutsch, was eine Verzauberung bewirkt, die du auf einer Expedition getragen hast."
                                : "Erforsche eine Verzauberung, die du von einer Expedition mitgebracht hast: mit einer Probe, Erfahrung, Zeit und bei seltenen auch Material."))
                .card(Ui.icon(Items.BOOKSHELF), Ui.white("Verzauberungskatalog"), Ui.aqua("Nachschlagen"),
                        Ui.gray("Alle Verzauberungen deiner Mods, nach Mod geordnet. Erforschtes steht mit Beschreibung da, der Rest bleibt verborgen."));
        if (german) {
            pb.card(Ui.icon(Items.ENDER_EYE), Ui.white("Sprachmodell (KI)"), "OFF".equals(dev.deutschquest.Settings.llmBackend) ? Ui.gray("aus") : Ui.green("an"),
                    Ui.gray("Die KI beurteilt deine Beschreibungen. Hier richtest du sie ein und testest sie."));
        }
        if (TestMode.on()) {
            pb.card(Ui.icon(Items.COMMAND_BLOCK), Ui.white("Testmodus"), Ui.green("an"), Ui.gray("Die Preise sind die echten, aber alles geht auch ohne Mittel und kostet dann nichts; nichts geht verloren, jeder Auftrag wählbar."));
        }
        final int testIndex = german ? 6 : 5;
        Net.panel(p, pb.button("Schließen", 0).build(), i -> {
            switch (i) {
                case 0 -> CampaignUi.openStudy(p, d, () -> openResearch(p, d));
                case 1 -> CampaignUi.openJournal(p, d);
                case 2 -> Facilities.openBuild(p, d);
                case 3 -> Enchants.open(p, d);
                case 4 -> EnchantBrowser.open(p, d);
                default -> {
                    if (german && i == 5) {
                        AiSetup.open(p, () -> openResearch(p, d));
                    } else if (i == testIndex && TestMode.on()) {
                        TestMode.open(p, d);
                    }
                }
            }
        });
    }

    private static void intelMenu(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        List<Missions.Offer> offers = Missions.offers(p.server, d);
        Panel.Builder b = Panel.of(Component.literal("Einsatzaufklärung"))
                .sub(Ui.aqua("Stufe 1: Kompass  ·  2: Vorratskiste am Rückholstein  ·  3: Ziel leuchtet, mehr Wissen"))
                .text(Ui.gray("Wähle eines der Ziele, die an der Einsatztafel hängen, lies seine Akte"+(dev.deutschquest.Settings.germanResearch ? " und beantworte die Frage dazu. Jede richtige Antwort erhöht die Aufklärung um eine Stufe." : ". Jede Stufe kostet Erfahrungslevel (2, 3, 4).")));
        for (Missions.Offer o : offers) {
            int lv = r.intel.getOrDefault(o.site(), 0);
            b.card(Missions.iconOf(o), Ui.white(o.title()), Component.literal(Ui.stars(lv, 3)).withStyle(lv >= 3 ? ChatFormatting.GREEN : ChatFormatting.AQUA), lv < 3,
                    Ui.gray(o.type().label + " · Stufe " + o.tier() + (lv >= 3 ? " · vollständig aufgeklärt" : "")));
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < offers.size()) {
                dossier(p, d, offers.get(i));
            } else if (i >= 0) {
                openResearch(p, d);
            }
        });
    }

    private static void dossier(ServerPlayer p, RogueData d, Missions.Offer o) {
        RogueData.Rec r = d.of(p.getUUID());
        int level = r.intel.getOrDefault(o.site(), 0);
        if (level >= 3) {
            Ui.result(p, Component.literal("Schon vollständig").withStyle(ChatFormatting.GREEN), List.of(Ui.white("Die Aufklärung zu „" + o.title() + "“ ist vollständig.")), () -> intelMenu(p, d));
            return;
        }
        final String site = o.site();
        if (!dev.deutschquest.Settings.germanResearch) {
            Research.buyIntel(p, o.title(), Research.intelLevels(level), () -> {
                if (r.intel.getOrDefault(site, 0) == level) {
                    r.intel.put(site, Math.min(3, level + 1));
                    d.setDirty();
                    p.sendSystemMessage(Component.literal("✔ Aufklärung zu „" + o.title() + "“: Stufe " + Math.min(3, level + 1) + " von 3.").withStyle(ChatFormatting.GREEN));
                }
                intelMenu(p, d);
            }, () -> intelMenu(p, d));
            return;
        }
        List<Lore.Entry> entries = Lore.BY_TRIGGER.getOrDefault("structure:" + Vanilla.dossier(o.site()), List.of());
        if (entries.isEmpty()) {
            intelMenu(p, d);
            return;
        }
        // level 0: the dossier of the structure itself; later levels: another file of the same mod
        Lore.Entry e = entries.get(0);
        if (level > 0) {
            List<Lore.Entry> more = new ArrayList<>();
            for (Lore.Entry x : Lore.BY_ID.values()) {
                if (x.mod().equals(o.mod()) && !x.key().equals(e.key())) {
                    more.add(x);
                }
            }
            if (!more.isEmpty()) {
                e = more.get(Math.floorMod((o.site().hashCode() + level * 7919), more.size()));
            }
        }
        Component intro = Component.literal("Akte · " + e.title()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("   (Ziel: " + o.title() + ")").withStyle(ChatFormatting.GRAY));
        boolean ok = Quiz.askResearch(p, e.item(), false, intro, v -> {
            int now = r.intel.getOrDefault(site, 0);
            if (v == dev.deutschquest.Answers.Verdict.CORRECT && now == level) {
                r.intel.put(site, Math.min(3, level + 1));
                r.wissen += 3;
                d.setDirty();
                p.sendSystemMessage(Component.literal("✔ Aufklärung zu „" + o.title() + "“: Stufe " + Math.min(3, level + 1) + " von 3 (+3 Wissen).").withStyle(ChatFormatting.GREEN));
            } else {
                p.sendSystemMessage(Component.literal("Die Akte bleibt unvollständig. Lies sie noch einmal und versuche es erneut.").withStyle(ChatFormatting.YELLOW));
            }
        });
        if (!ok) {
            p.sendSystemMessage(Component.literal("Eine andere Frage ist noch offen.").withStyle(ChatFormatting.YELLOW));
        }
    }

    // ------------------------------------------------------------------ board

    public static void openBoard(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        List<Missions.Offer> offers = Missions.offers(p.server, d);
        Panel.Builder b = Panel.of(Component.literal("Einsatztafel"))
                .sub(Ui.aqua("Lagerstufe " + d.tier + "  ·  Wissen " + r.wissen));
        if (offers.isEmpty()) {
            b.text(Ui.gray("Zurzeit hängt kein Auftrag aus."));
        } else {
            b.text(Ui.gray("Drei Aufträge hängen aus. Nach jeder Expedition kommen neue."));
        }
        for (Missions.Offer o : offers) {
            int lv = r.intel.getOrDefault(o.site(), 0);
            b.card(Missions.iconOf(o), Ui.white(o.title()), Component.literal("Stufe " + o.tier()).withStyle(Ui.tierColor(o.tier())),
                    Ui.yellow(o.type().label),
                    Ui.gray("Aufklärung " + Ui.stars(lv, 3) + (o.mod().isBlank() ? "" : "  ·  " + Missions.modName(o.mod()))));
        }
        if (TestMode.on()) {
            b.card(Ui.icon(Items.COMMAND_BLOCK), Ui.white("Alle Aufträge"), Ui.yellow("Testmodus"), Ui.gray("Jedes Ziel von Minecraft, nicht nur die drei, die aushängen."));
        }
        b.button("Schließen", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < offers.size()) {
                detail(p, d, offers.get(i), () -> openBoard(p, d));
            } else if (i == offers.size() && TestMode.on()) {
                openAllMissions(p, d);
            }
        });
    }

    /** Test mode: every mission target of the game in one list (33 structures), each with both kinds of job. */
    public static void openAllMissions(ServerPlayer p, RogueData d) {
        if (!TestMode.on()) {
            return;
        }
        List<Missions.Offer> all = Missions.vanillaSites();
        Panel.Builder b = Panel.of(Component.literal("Alle Aufträge"))
                .sub(Ui.yellow("Testmodus  ·  " + all.size() + " Ziele"))
                .text(Ui.gray("Von leicht (Stufe 1) bis schwer (Stufe 4). Nach der Wahl kannst du Beute oder Jagdziel nehmen. Unterwegs bringt dich der Rückruf (Echo-Splitter, Rechtsklick) sofort zurück."));
        for (Missions.Offer o : all) {
            Vanilla.Site v = Vanilla.byId(o.site());
            String where = v == null || v.realm() == Vanilla.Realm.OVERWORLD ? "" : v.realm() == Vanilla.Realm.NETHER ? "  ·  aus dem Nether" : "  ·  aus dem Ende";
            b.card(Ui.icon(Items.FILLED_MAP), Ui.white(o.title()), Component.literal("Stufe " + o.tier()).withStyle(Ui.tierColor(o.tier())), Ui.gray(o.site() + where));
        }
        b.button("Zurück", 0);
        Net.panel(p, b.build(), i -> {
            if (i >= 0 && i < all.size()) {
                detail(p, d, all.get(i), () -> openAllMissions(p, d));
            } else if (i >= 0) {
                openBoard(p, d);
            }
        });
    }

    private static void detail(ServerPlayer p, RogueData d, Missions.Offer o, Runnable back) {
        RogueData.Rec r = d.of(p.getUUID());
        int intel = r.intel.getOrDefault(o.site(), 0);
        int carried = r.loadout.size();
        int need = 1 + o.tier() / 2 + (o.tier() >= 4 ? 1 : 0);
        Panel.Builder b = Panel.of(Component.literal(o.title()))
                .sub(Component.literal((TestMode.on() ? "Stufe " : o.type().label + "  ·  Stufe ") + o.tier()).withStyle(Ui.tierColor(o.tier())));
        if (TestMode.on()) {
            b.text(Ui.white("Beute sichern: Öffne die Beutetruhe in der Mitte der Anlage (oder " + need + " Behälter darin). Jagdziel erlegen: Besiege das Ziel in der Mitte. Dann zurück zum Rückholstein."));
        } else {
            b.text(Ui.white(o.type() == Missions.Type.LOOT
                    ? "Finde die Anlage und öffne " + need + (need == 1 ? " Behälter" : " Behälter") + " darin. Kehre dann zum Rückholstein zurück."
                    : "Finde und besiege das Jagdziel in der Anlage. Kehre dann zum Rückholstein zurück."));
        }
        b.text(Ui.gray("Aufklärung " + Ui.stars(intel, 3) + (intel == 0 ? "  –  kein Kompass, du suchst die Anlage selbst." : intel == 1 ? "  –  Kompass zur Anlage." : intel == 2 ? "  –  Kompass und Vorratskiste am Rückholstein." : "  –  Kompass, Vorratskiste, das Ziel leuchtet.")));
        b.text(carried == 0
                ? Ui.red("Deine Ausrüstung ist leer: Du würdest ohne alles aufbrechen. Leg sie im Nebenraum der Lagerhalle bereit.")
                : Ui.green("Du nimmst " + carried + " Gegenstände aus dem Ausrüstungsraum mit."));
        if (d.tier >= 3 && r.wolves > 0) {
            b.text(Ui.green(Math.min(r.wolves, Companions.cap(d)) + (Math.min(r.wolves, Companions.cap(d)) == 1 ? " Wolf begleitet" : " Wölfe begleiten") + " dich."));
        }
        if (TestMode.on()) {
            b.text(Ui.yellow("Testmodus: Es geht nichts verloren, und der Rückruf (Echo-Splitter) bringt dich sofort zurück."));
        } else {
            b.text(Ui.red("Wer stirbt, verliert alles Mitgenommene und alles Gefundene. Beute ist erst am Rückholstein sicher."));
        }
        if (TestMode.on()) { // in a test world both kinds of job can be picked for any target
            b.button("Aufbrechen: Beute sichern", 1);
            b.button("Aufbrechen: Jagdziel erlegen", 1);
        } else {
            b.button(carried == 0 ? "Trotzdem aufbrechen" : "Aufbrechen", carried == 0 ? 2 : 1);
        }
        b.button("Zurück", 0);
        boolean pick = TestMode.on();
        Net.panel(p, b.build(), i -> {
            int go = pick ? 2 : 1;
            if (i >= 0 && i < go) {
                Missions.Offer chosen = pick ? new Missions.Offer(o.site(), o.title(), i == 0 ? Missions.Type.LOOT : Missions.Type.HUNT, o.tier(), o.mod()) : o;
                dev.deutschquest.Msg.actionbar(p, Component.literal("Die Expedition wird vorbereitet …").withStyle(ChatFormatting.AQUA));
                String err = Missions.start(p, chosen);
                if (err != null) {
                    Ui.result(p, Component.literal("Aufbruch nicht möglich").withStyle(ChatFormatting.RED), List.of(Ui.white(err)), back);
                }
            } else if (i == go) {
                back.run();
            }
        });
    }

    // ------------------------------------------------------------------ upgrades

    record Cost(Item item, int n) {}

    static List<Cost> costs(int toTier) {
        return switch (toTier) {
            case 2 -> List.of(); // tier 2 is asked for by Gate (materials by tag, contact, security, blueprint)
            case 3 -> List.of(); // tier 3 is asked for by Gate (materials, the Nether room, the survey core and two major operations)
            case 4 -> List.of(new Cost(Items.NETHERITE_INGOT, 2), new Cost(Items.DIAMOND, 16));
            case 5 -> List.of(new Cost(Items.NETHERITE_INGOT, 4), new Cost(Items.DIAMOND, 32), new Cost(Items.EMERALD, 64));
            default -> List.of();
        };
    }

    static int wissenCost(int toTier) {
        return 0; // the camp's tiers never ask for Wissen: German stays optional
    }

    /** One thing a camp tier brings: a picture, a name and what it does. */
    record Perk(Item icon, String title, String text) {}

    /** What reaching this tier brings, in words (shown before the upgrade and again after it). */
    static List<Perk> perks(int tier) {
        boolean sss = Upgrades.available();
        boolean tom = Hall.toms();
        List<Perk> out = new ArrayList<>();
        int r = Camp.plotRadius(tier);
        switch (tier) {
            case 2 -> {
                out.add(new Perk(Items.COBBLESTONE_WALL, "Stärkere Mauer", "Ein Steinsockel unter dem Zaun und höhere Pfosten: Die Mauer des Lagers wird sichtbar kräftiger."));
                out.add(new Perk(Items.IRON_CHESTPLATE, "Ausrüstung: 14 Plätze", "Fünf Plätze mehr im Ausrüstungsraum: Du nimmst mehr mit auf Expedition (vorher 9)."));
                out.add(new Perk(Items.BARREL, "Lagerhalle: bessere Fässer", sss ? "Die Fässer werden zu Sophisticated-Storage-Fässern. Am Lagerbuch kaufst du für Münzen Kupfer-Fässer und Stapel-Upgrades ×2; was in den Fässern liegt, bleibt."
                        : "Sophisticated Storage ist nicht installiert: Die Fässer bleiben, wie sie sind."));
                out.add(new Perk(Items.EMERALD, "Marktplatz für den Händler", "Der Marktplatz im Osten steht bereit. Der Händler zieht ein, sobald du ihn auf einer Expedition gefunden hast: Er kauft deine Beute und verkauft Vorräte, auch Gold, Goldäpfel und Heiltränke."));
                out.add(new Perk(Items.FILLED_MAP, "Neue Spuren", "Der Einsatzkartentisch zeigt Hinweise auf gefährlichere Ziele, mit besserer Beute."));
            }
            case 3 -> {
                out.add(new Perk(Items.BONE, "Zwinger und der erste Wolf", "Ein neuer Hof im Westen. Hast du den Tierpfleger gefunden, kaufst du am Knochenblock kaufst du einen Wolf, der auf jeder Expedition mitkommt und für dich kämpft."));
                out.add(new Perk(Items.STONE_BRICKS, "Steinmauer mit Ecktürmen", "Die Mauer steht auf Steinziegeln, und in den Ecken wachsen Türme."));
                out.add(new Perk(Items.IRON_CHESTPLATE, "Ausrüstung: 18 Plätze", "Vier Plätze mehr."));
                out.add(new Perk(Items.CRAFTING_TABLE, "Lagerhalle: Handwerksterminal", tom ? "Das Lagerterminal wird zum Handwerksterminal: Du baust direkt aus allem, was in den Fässern liegt. Im Lagerbuch gibt es Eisen-Fässer und Stapel-Upgrades ×4."
                        : "Tom's Simple Storage ist nicht installiert: nur die Fässer."));
                out.add(new Perk(Items.ENDER_PEARL, "Händler: mehr Waren", "Ender-Perlen, Diamanten und Smaragde kommen ins Angebot."));
                out.add(new Perk(Items.FILLED_MAP, "Aufträge bis Gefahrenstufe 4", "Die schwersten Ziele hängen aus."));
            }
            case 4 -> {
                out.add(new Perk(Items.BONE, "Zwinger: zweiter Wolf", "Ein zweiter Wolf kommt mit auf Expedition, und alle sind zäher."));
                out.add(new Perk(Items.CHISELED_STONE_BRICKS, "Mauer mit Zinnen", "Eine geschlossene Steinmauer mit Zinnen, höhere Türme und ein Torbogen über jedem Tor."));
                out.add(new Perk(Items.IRON_CHESTPLATE, "Ausrüstung: 27 Plätze", "Neun Plätze mehr."));
                out.add(new Perk(Items.COMPASS, "Lagerhalle: Funkterminal", tom ? "Im Lagerbuch kaufst du ein Funkterminal: Ein Terminal ansehen (bis 16 Blöcke) und benutzen. Dazu Gold-Fässer und Stapel-Upgrades ×8."
                        : "Tom's Simple Storage ist nicht installiert: nur die Fässer."));
                out.add(new Perk(Items.NETHERITE_SCRAP, "Händler: Netherit-Schrott", "Teuer, aber da."));
            }
            case 5 -> {
                out.add(new Perk(Items.DEEPSLATE_BRICKS, "Mauer aus dunklem Stein", "Die Mauer wird höher und dunkel, mit Seelenlaternen und den höchsten Türmen."));
                out.add(new Perk(Items.BONE, "Zwinger: dritter Wolf", "Ein dritter Wolf begleitet dich."));
                out.add(new Perk(Items.ENDER_EYE, "Lagerhalle: Fernterminal", tom ? "Im Lagerbuch kaufst du das Fernterminal, schon auf die Halle eingestellt, mit Reichweite über das ganze Lager. Dazu Diamant-Fässer und Stapel-Upgrades ×16."
                        : "Tom's Simple Storage ist nicht installiert: nur die Fässer."));
                out.add(new Perk(Items.IRON_CHESTPLATE, "Ausrüstung: 36 Plätze", "Neun Plätze mehr: die volle Ausrüstung."));
            }
            default -> { }
        }
        out.add(new Perk(Items.GRASS_BLOCK, "Bauland bis " + r + " Blöcke", "Außerhalb des Zauns darfst du bauen, wie du willst; das Lager selbst bleibt unverändert."));
        return out;
    }

    private static Panel.Builder perkCards(Panel.Builder b, List<Perk> perks) {
        for (Perk k : perks) {
            b.card(new ItemStack(k.icon()), Ui.white(k.title()), Ui.green("neu"), false, Ui.gray(k.text()));
        }
        return b;
    }

    public static void openUpgrade(ServerPlayer p, RogueData d) {
        RogueData.Rec r = d.of(p.getUUID());
        if (d.tier >= Camp.MAX_TIER) {
            Net.panel(p, Panel.of(Component.literal("Lagerfeuer")).sub(Ui.green("Das Lager ist voll ausgebaut (Stufe " + Camp.MAX_TIER + ")."))
                    .text(Ui.gray("Ausrüstung für 36 Plätze, drei Wölfe im Zwinger, Händler mit allen Waren und die Lagerhalle mit Fernterminal stehen bereit."))
                    .text(Ui.gray("Mehr geht nur noch im Lagerbuch: bessere Fässer und Stapel-Upgrades.")).button("Schließen", 1).build(), i -> { });
            return;
        }
        int to = d.tier + 1;
        boolean test = dev.deutschquest.Settings.testMode;
        if (to >= 4 && !test) { // the vanilla campaign ends at tier 3: tier 4 waits for new content
            boolean done = d.campaign.has(dev.deutschquest.campaign.LeadGraph.COMPLETE);
            Panel.Builder e = Panel.of(Component.literal("Lagerfeuer"))
                    .sub(done ? Ui.green("Die Vanilla-Kampagne ist abgeschlossen.") : Ui.aqua("Das Lager ist ausgebaut: Stufe 3 von 3."))
                    .text(Ui.white(done ? "Der Bericht ist geschrieben: In allen drei Dimensionen zeigen sich dieselben unmöglichen Eigenschaften. Die Schwelle zu Stufe 4 ist bereit, aber noch nicht begehbar."
                            : "Weiter geht es mit dem Abschluss der Kampagne: Besiege den Enderdrachen und sichere Belege aus der Oberwelt, dem Nether und dem Ende. Siehe das Journal am Lesepult."))
                    .text(Ui.gray("Expeditionen, Werkstätten und Forschung bleiben offen."));
            e.button("Schließen", 0);
            Net.panel(p, e.build(), i -> { });
            return;
        }
        List<Gate.Line> need = Gate.lines(p.server, d, to);
        boolean can = Gate.can(p.server, d, to); // the real state: what is shown is what is asked
        Panel.Builder b = Panel.of(Component.literal("Lagerfeuer · Ausbau auf Stufe " + to))
                .sub(can ? Ui.aqua("Alles ist da, du kannst ausbauen") : test ? Ui.yellow("Dir fehlt noch etwas, im Testmodus baust du trotzdem aus (nichts wird abgezogen)") : Ui.red("Dir fehlt noch etwas (siehe Voraussetzungen)"))
                .text(Ui.white("Zuerst, was Stufe " + to + " bringt (neu), dann, was dafür nötig ist (grün = erfüllt, rot = fehlt)."))
                .text(Ui.gray("Material wird den Fässern der Lagerhalle entnommen."));
        perkCards(b, perks(to));
        for (Gate.Line l : need) {
            b.card(l.icon(), Component.literal(l.title()).withStyle(ChatFormatting.WHITE),
                    Component.literal(Math.min(l.have(), l.need()) + " / " + l.need()).withStyle(l.ok() ? ChatFormatting.GREEN : ChatFormatting.RED), false,
                    Ui.gray(l.note().isEmpty() ? (l.ok() ? "erfüllt" : "fehlt noch " + (l.need() - l.have())) : l.note() + (l.ok() ? "" : " · fehlt noch " + (l.need() - l.have()))));
        }
        boolean affordable = can || test; // a test world may build without the means
        if (affordable) {
            b.button("Ausbauen", 1);
        }
        b.button("Schließen", 0);
        int button = perks(to).size() + need.size(); // the indexes run over the cards first (perks, requirements), then the buttons
        Net.panel(p, b.build(), i -> {
            if (i == button && affordable) {
                upgrade(p, d, to);
            }
        });
    }

    /** Pays for and builds the next tier (the caller has checked that it is affordable). */
    static void upgrade(ServerPlayer p, RogueData d, int to) {
        RogueData.Rec r = d.of(p.getUUID());
        boolean test = dev.deutschquest.Settings.testMode;
        if (d.tier != to - 1) {
            return;
        }
        if (!test && !Gate.pay(p.server, d, to)) {
            return;
        }
        d.tier = to;
        Campaign.tierUp(d, to);
        d.setDirty();
        ServerLevel camp = Camp.level(p.server);
        Camp.build(camp, d);
        Dims.border(camp, 0, 0, 2 * (Camp.plotRadius(d.tier) + 8));
        Dims.resend(p);
        Panel.Builder b = Panel.of(Component.literal("Lager ausgebaut: Stufe " + to).withStyle(ChatFormatting.GREEN))
                .sub(Ui.aqua("Neu in diesem Lager"))
                .text(Ui.white("Schau dich um: Die Häuser und Geräte tragen ihre Namen über der Tür."));
        perkCards(b, perks(to));
        if (to < Camp.MAX_TIER) {
            b.text(Ui.gray("Weiter ausbauen kannst du am Lagerfeuer."));
        }
        b.button("Weiter", 1);
        Net.panel(p, b.build(), i -> { });
    }
}
