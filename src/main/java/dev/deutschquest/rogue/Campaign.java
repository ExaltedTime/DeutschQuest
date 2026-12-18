package dev.deutschquest.rogue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.campaign.CampaignState;
import dev.deutschquest.campaign.Families;
import dev.deutschquest.campaign.Family;
import dev.deutschquest.campaign.Lead;
import dev.deutschquest.campaign.LeadGraph;
import dev.deutschquest.campaign.Recovery;
import dev.deutschquest.campaign.Rewards;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

/**
 * The campaign in the running game: it starts an expedition from a lead, hands out what a finished one earns, records what became of the lead, and turns a death into a
 * record of lost equipment. The rules that need no game are in {@link dev.deutschquest.campaign}.
 */
public final class Campaign {
    private Campaign() {}

    public static CampaignState state(MinecraftServer server) {
        return RogueData.get(server).campaign;
    }

    /** Begins the campaign if it has not begun, and makes sure there is always something to do. Called when a world loads and before any map is shown. */
    public static void ensure(MinecraftServer server) {
        RogueData d = RogueData.get(server);
        CampaignState s = d.campaign;
        Random rnd = new Random(server.overworld().getSeed() ^ 0x1234ABCDL ^ s.counter);
        if (!s.started) {
            LeadGraph.begin(s, rnd);
            d.setDirty();
        } else if (!LeadGraph.ensureProgress(s, d.tier, rnd).isEmpty()) {
            d.setDirty();
        }
    }

    // ------------------------------------------------------------------ starting

    /** Starts the expedition of a lead. Returns an error text in German, or null on success. */
    public static String startLead(ServerPlayer p, String leadId) {
        RogueData d = RogueData.get(p.server);
        CampaignState s = d.campaign;
        Lead lead = s.leads.get(leadId);
        if (lead == null || lead.status == Lead.Status.VISITED) {
            return "Diese Spur gibt es nicht mehr.";
        }
        Family f = Families.get(lead.family);
        if (f == null) {
            return "Zu dieser Spur fehlt die Beschreibung (siehe Protokoll).";
        }
        if (!lead.isRecovery() && lead.minTier > d.tier) {
            return "Dafür ist das Lager noch nicht bereit.";
        }
        Recovery rec = lead.isRecovery() ? s.recoveries.get(lead.recovery) : null;
        if (lead.isRecovery() && rec == null) {
            return "Diese Bergung ist nicht mehr nötig.";
        }
        return Missions.startLead(p, lead, f, rec);
    }

    // ------------------------------------------------------------------ rewards and helpers

    static ItemStack stackOf(Rewards.Drop d) {
        ResourceLocation id = ResourceLocation.tryParse(d.item());
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return ItemStack.EMPTY;
        }
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(id), Math.max(1, d.count()));
        if (!d.enchant().isEmpty()) {
            String[] p = d.enchant().split(":");
            if (p.length == 3) {
                Enchantment e = BuiltInRegistries.ENCHANTMENT.get(new ResourceLocation(p[0], p[1]));
                int lvl = Integer.parseInt(p[2]);
                if (e != null) {
                    if (s.is(Items.ENCHANTED_BOOK)) {
                        EnchantedBookItem.addEnchantment(s, new EnchantmentInstance(e, lvl));
                    } else {
                        s.enchant(e, lvl);
                    }
                }
            }
        }
        return s;
    }

    private static final List<String> ROLES = List.of("trader", "handler", "smith", "alchemist", "scholar");
    private static final int[] ROLE_WEIGHT = {3, 3, 2, 1, 1};

    /** Who a rescued inhabitant is (a trader, an animal handler, a smith ...): the ones the camp does not have yet, by weight; a miner is a smith, a brewer an alchemist. */
    static String roleFor(MinecraftServer server, Missions.Run st, String key, Random rnd) {
        CampaignState s = state(server);
        String forced = switch (key) {
            case "worker" -> "smith";
            case "brewer" -> "alchemist";
            case "patient", "researcher" -> "scholar";
            case "messenger" -> "trader";
            default -> "";
        };
        if (!forced.isEmpty()) {
            return s.residents.contains(forced) ? "none" : forced;
        }
        int total = 0;
        for (int i = 0; i < ROLES.size(); i++) {
            if (!s.residents.contains(ROLES.get(i))) {
                total += ROLE_WEIGHT[i];
            }
        }
        if (total == 0) {
            return "none";
        }
        int roll = rnd.nextInt(total);
        for (int i = 0; i < ROLES.size(); i++) {
            if (s.residents.contains(ROLES.get(i))) {
                continue;
            }
            roll -= ROLE_WEIGHT[i];
            if (roll < 0) {
                return ROLES.get(i);
            }
        }
        return "none";
    }

    public static String roleName(String role) {
        return switch (role) {
            case "trader" -> "Händler";
            case "handler" -> "Tierpfleger";
            case "smith" -> "Schmied";
            case "alchemist" -> "Alchemist";
            case "scholar" -> "Gelehrter";
            default -> "Bewohner";
        };
    }

    /** A reserve wave of an outpost, at most once and only sometimes: it comes when the player does the first loud thing. */
    static void maybeWave(ServerPlayer p, Missions.Run st, String message) {
        if (st.waveUsed || st.lead == null || !st.family.equals("outpost")) {
            return;
        }
        ServerLevel arena = p.server.getLevel(st.key);
        if (arena == null) {
            return;
        }
        st.waveUsed = true;
        if (arena.random.nextInt(100) < 60) {
            wave(p, arena, st, 2 + arena.random.nextInt(3), message);
        }
    }

    static void wave(ServerPlayer p, ServerLevel arena, Missions.Run st, int n, String message) {
        String site = st.sites.isEmpty() ? "" : st.sites.get(0).id();
        String type = "minecraft:pillager";
        for (Threats.Guard g : Threats.plan(site).guards()) {
            if (!g.type().contains("silverfish")) {
                type = g.type();
                break;
            }
        }
        int made = 0;
        for (int i = 0; i < n * 3 && made < n; i++) {
            double a = arena.random.nextDouble() * Math.PI * 2;
            double r = 14 + arena.random.nextDouble() * 6;
            BlockPos g = Ground.floor(arena, p.blockPosition().getX() + (int) (Math.cos(a) * r), p.blockPosition().getZ() + (int) (Math.sin(a) * r), p.blockPosition().getY());
            if (g == null) {
                continue;
            }
            Mob m = Threats.create(arena, new Threats.Guard(type, 1, st.healthScale, st.damageScale, List.of()), g, false);
            if (m != null) {
                arena.addFreshEntity(m);
                made++;
            }
        }
        if (made > 0) {
            p.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED));
        }
    }

    // ------------------------------------------------------------------ the end of an expedition

    /** What an expedition brought home, for the panel and for the hall. */
    static final class Haul {
        final List<ItemStack> items = new ArrayList<>();
        final List<Component> lines = new ArrayList<>();
        int wissen;
    }

    /** A successful extraction: rewards, flags, new leads, residents, clues. All of it is decided here, on the server. */
    static Haul success(ServerPlayer p, Missions.Run st) {
        MinecraftServer server = p.server;
        RogueData d = RogueData.get(server);
        CampaignState s = d.campaign;
        Haul h = new Haul();
        Lead lead = st.lead;
        Family f = Families.get(lead.family);
        Random rnd = new Random(lead.seed * 31 + lead.attempts);
        // the loot of the lead's profile; optional jobs that were done add a little more, once per lead (a repeated run cannot farm them)
        for (Rewards.Drop drop : Rewards.roll(f.reward(), rnd)) {
            ItemStack stack = stackOf(drop);
            if (!stack.isEmpty()) {
                h.items.add(stack);
            }
        }
        for (Objectives.Obj o : st.objectives) {
            if (!o.optional || !o.done || !s.encounters.add(lead.id + "/" + o.type + ":" + o.key)) {
                continue;
            }
            h.lines.add(Ui.green("Freiwillig erledigt: " + Objectives.label(o)));
            List<Rewards.Drop> extra = Rewards.roll(f.reward(), rnd);
            for (int i = 0; i < Math.min(2, extra.size()); i++) {
                ItemStack stack = stackOf(extra.get(i));
                if (!stack.isEmpty()) {
                    h.items.add(stack);
                }
            }
        }
        // inhabitants who came with the player
        ServerLevel arena = server.getLevel(st.key);
        for (Objectives.Obj o : st.objectives) {
            if (!o.type.equals("rescue") || !o.done) {
                continue;
            }
            for (UUID id : o.ids) {
                Entity e = arena == null ? null : arena.getEntity(id);
                if (e != null && e.isAlive()) {
                    String role = e.getPersistentData().getString("dq_role");
                    if (!role.isEmpty() && !role.equals("none") && s.residents.add(role)) {
                        h.lines.add(Ui.aqua(roleName(role) + " zieht ins Lager."));
                    } else if (role.equals("none") || role.isEmpty()) {
                        h.lines.add(Ui.aqua("Ein Bewohner ist gerettet."));
                    }
                }
            }
        }
        // what was learned on the way
        for (String key : st.found) {
            String clueId = s.newId("C");
            s.clues.put(clueId, new CampaignState.Clue(clueId, lead.family, Objectives.finding(key), List.of("found_" + key), 2, "observation"));
            s.facts.add("found_" + key);
        }
        if (!st.found.isEmpty()) {
            h.lines.add(Ui.white(st.found.size() + (st.found.size() == 1 ? " Hinweis" : " Hinweise") + " im Tagebuch."));
        }
        LeadGraph.Result res = LeadGraph.finish(s, lead, LeadGraph.Outcome.SUCCESS, d.tier, d.runCounter, rnd);
        for (String flag : res.flags) {
            h.lines.add(Ui.green(switch (flag) {
                case LeadGraph.CONTACT -> "Kontakt geknüpft.";
                case LeadGraph.SECURITY -> "Plünderer zurückgeschlagen: Das Lager gilt als gesichert.";
                case LeadGraph.BLUEPRINT -> "Siedlungsbauplan gefunden.";
                case LeadGraph.PORTAL_COMPONENT -> "Portalbauteil gesichert: Damit lässt sich im Lager eine Nether-Kammer bauen.";
                case LeadGraph.NETHER_EXTRACTION -> "Erste Nether-Expedition abgeschlossen.";
                case LeadGraph.SURVEY -> "Vermessungskern gesichert.";
                case LeadGraph.MAJOR2 -> "Zwei große Operationen abgeschlossen.";
                case LeadGraph.PORTAL_ACCESS -> "Der Weg zum Portalraum der Festung ist bekannt.";
                case LeadGraph.DRAGON -> "Der Enderdrache ist besiegt.";
                case LeadGraph.P_OVERWORLD -> "Muster der Oberwelt belegt.";
                case LeadGraph.P_NETHER -> "Muster des Nethers belegt.";
                case LeadGraph.P_END -> "Muster des Endes belegt.";
                case LeadGraph.COMPLETE -> "Das Vermessungsdossier ist vollständig: Dieselben unmöglichen Eigenschaften zeigen sich in allen drei Dimensionen.";
                case "ritual_wither" -> "Ein verbotenes Ritual ist dokumentiert.";
                case "wither_site" -> "Der Ort des Rituals ist bekannt.";
                case "wither_defeated" -> "Der Wither ist besiegt.";
                default -> flag.startsWith("major:") ? "Große Operation abgeschlossen." : flag;
            }));
        }
        if (res.blueprint) {
            ItemStack bp = new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(DeutschQuest.MOD_ID, "blueprint")));
            bp.setHoverName(Component.literal("Siedlungsbauplan").withStyle(ChatFormatting.GOLD));
            bp.getOrCreateTag().putString("dq_plan", "settlement");
            h.items.add(bp);
        }
        String fallen = Objectives.officerFell(s, st);
        if (fallen != null) {
            h.lines.add(Ui.white(fallen + " ist gefallen. Die Besatzer haben einen neuen Offizier."));
        }
        ItemStack facilityPlan = Facilities.planAfter(d, lead.family);
        if (facilityPlan != null) {
            h.items.add(facilityPlan);
            h.lines.add(Ui.aqua("Ein Bauplan ist dabei: " + facilityPlan.getHoverName().getString().replace("Bauplan: ", "") + "."));
        }
        for (CampaignState.Clue c : res.clues) {
            h.lines.add(Ui.yellow(c.text()));
        }
        for (Lead nl : res.leads) {
            Family nf = Families.get(nl.family);
            if (nf != null) {
                h.lines.add(Ui.aqua((nl.minTier > d.tier ? "Hinweis: " : "Neue Spur: ") + nf.title()));
            }
        }
        h.wissen = 5 + Facilities.wissenBonus(d);
        d.of(p.getUUID()).wissen += h.wissen;
        d.setDirty();
        return h;
    }

    /** The camp grew a tier: the leads of the new tier appear (a few ways in, and whatever the new gate still needs). */
    static void tierUp(RogueData d, int tier) {
        CampaignState s = d.campaign;
        Random rnd = new Random(d.runCounter * 31L + tier);
        List<String> start = tier == 2 ? List.of("border_patrol", "archaeology", "explore_sea", "explore_portal") : tier == 3 ? List.of("archaeology", "convoy") : List.of();
        for (String id : start) {
            Family f = Families.get(id);
            boolean open = false;
            for (Lead l : s.leads.values()) {
                open |= l.family.equals(id) && l.status != Lead.Status.VISITED;
            }
            if (f != null && !open && f.minTier() <= tier) {
                LeadGraph.create(s, f, Lead.Status.AVAILABLE, "", rnd);
            }
        }
        LeadGraph.ensureProgress(s, tier, rnd);
        d.setDirty();
    }

    /** The player gave up (or the arena was lost): the lead stays, with a new seed. */
    static void abort(ServerPlayer p, Missions.Run st) {
        RogueData d = RogueData.get(p.server);
        Objectives.officerGotAway(d.campaign, st);
        LeadGraph.finish(d.campaign, st.lead, LeadGraph.Outcome.ABORT, d.tier, d.runCounter, new Random(st.seed ^ 77));
        d.setDirty();
    }

    /** The player died: everything carried goes into escrow and a recovery lead appears. {@code stacks} is what was carried (marked items of the mission are not in it). */
    static Recovery died(ServerPlayer p, Missions.Run st, List<ItemStack> stacks) {
        RogueData d = RogueData.get(p.server);
        CampaignState s = d.campaign;
        Recovery rec;
        List<CompoundTag> saved = new ArrayList<>();
        for (ItemStack it : stacks) {
            if (!it.isEmpty() && !(it.hasTag() && it.getTag().contains(Recoveries.TAG))) {
                saved.add(it.save(new CompoundTag()));
            }
        }
        if (st.recovery != null) { // a failed recovery: what is still owed stays, new losses are added, the failure counts
            rec = st.recovery;
            rec.failures++;
            rec.activeRun = "";
            Recoveries.merge(rec, saved);
        } else {
            rec = Recovery.make(s.newId("R"), st.family, Math.max(1, st.danger), d.tier, saved);
            s.recoveries.put(rec.id, rec);
            Lead rl = new Lead();
            rl.id = s.newId("L");
            rl.family = st.family;
            rl.recovery = rec.id;
            rl.seed = new Random(st.seed ^ 99).nextLong();
            rl.status = Lead.Status.AVAILABLE;
            s.add(rl);
        }
        Objectives.officerGotAway(s, st);
        if (!st.lead.isRecovery()) { // a failed recovery run keeps its lead; the loss only grows
            LeadGraph.finish(s, st.lead, LeadGraph.Outcome.DEATH, d.tier, d.runCounter, new Random(st.seed ^ 55));
        }
        d.setDirty();
        return rec;
    }

    // ------------------------------------------------------------------ the briefing

    /** What the player is told when an expedition begins: the jobs always, and as much about the enemies and the place as research has revealed. */
    static void brief(ServerPlayer p, Missions.Run st) {
        Family f = Families.get(st.family);
        if (f == null || st.variant == null) {
            return;
        }
        int mask = st.lead == null ? 0 : st.lead.mask;
        dev.deutschquest.Panel.Builder b = dev.deutschquest.Panel.of(Component.literal(f.title()))
                .sub(Component.literal((st.recovery != null ? "Bergung  ·  " : st.variant.title() + "  ·  ") + "Stufe " + st.danger).withStyle(Ui.tierColor(Math.max(1, Math.min(4, st.danger)))));
        if (st.recovery != null) {
            b.text(Ui.white("Du suchst die verlorene Ausrüstung: " + st.recovery.outstanding.size() + " Stücke liegen verstreut in Kisten oder bei den Wächtern. Jeder Rückholstein bringt nur heim, was du wirklich trägst."));
            if (st.recovery.failures > 0) {
                b.text(Ui.red("Schon " + st.recovery.failures + (st.recovery.failures == 1 ? " Versuch ist" : " Versuche sind") + " gescheitert: Die Wächter sind stärker geworden."));
            }
        } else {
            b.text(Ui.white(st.variant.story().isEmpty() ? f.story() : st.variant.story()));
        }
        for (Component line : Objectives.status(p, st)) {
            b.text(line);
        }
        if (Objectives.officerEscaped && st.objectives.stream().anyMatch(o -> o.type.equals("hunt") && o.key.equals("officer"))) {
            b.text(Ui.red(Objectives.officerName + " ist dir schon einmal entkommen. Er kennt dich."));
        }
        boolean any = false;
        Missions.Place main = st.sites.isEmpty() ? null : st.sites.get(0);
        if (main != null && (mask & Lead.STRUCTURE) != 0) {
            b.text(Ui.aqua("Ziel: " + st.sites.stream().map(x -> Vanilla.title(x.id())).distinct().collect(java.util.stream.Collectors.joining(", "))));
            any = true;
        }
        if ((mask & Lead.THREATS) != 0 && f.isBoss()) {
            b.text(Component.literal("Hier lauert: ").withStyle(ChatFormatting.YELLOW).append(Component.literal(f.id().equals("dragon") ? "der Enderdrache, dazu zehn Obsidiansäulen mit Heilkristallen" : "der Wither").withStyle(ChatFormatting.WHITE)));
            any = true;
        } else if ((mask & Lead.THREATS) != 0 && main != null) {
            net.minecraft.network.chat.MutableComponent danger = Component.literal("Hier lauern: ").withStyle(ChatFormatting.YELLOW);
            boolean first = true;
            for (Threats.Guard g : Threats.plan(main.id()).guards()) {
                ResourceLocation gid = ResourceLocation.tryParse(g.type());
                if (gid == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(gid)) {
                    continue;
                }
                danger.append(Component.literal(first ? "" : ", ")).append(Component.literal("etwa " + g.count() + " × ").withStyle(ChatFormatting.WHITE))
                        .append(Component.translatable(BuiltInRegistries.ENTITY_TYPE.get(gid).getDescriptionId()).withStyle(ChatFormatting.WHITE));
                first = false;
            }
            if (!first) {
                b.text(danger);
                any = true;
            }
        }
        if ((mask & Lead.HAZARDS) != 0) {
            b.text(Ui.gray(st.sites.size() > 1 ? "Die Orte liegen verstreut im abgesperrten Gebiet; dazwischen ist offenes Land." : "Die Anlage liegt ungefähr in der Mitte des abgesperrten Gebiets."));
            any = true;
        }
        if ((mask & Lead.LOOT) != 0) {
            Rewards.Profile prof = Rewards.all().get(f.reward());
            if (prof != null) {
                java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>();
                for (Rewards.Entry e : prof.common()) {
                    ResourceLocation id = ResourceLocation.tryParse(e.item());
                    if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                        names.add(new ItemStack(BuiltInRegistries.ITEM.get(id)).getHoverName().getString());
                    }
                    if (names.size() >= 4) {
                        break;
                    }
                }
                b.text(Ui.gray("Zu erwarten: " + String.join(", ", names)));
                any = true;
            }
        }
        if ((mask & Lead.RISK) != 0 && main != null && !f.isBoss()) {
            int n = 0;
            for (Threats.Guard g : Threats.plan(main.id()).guards()) {
                n += Math.max(0, g.count());
            }
            b.text(Ui.gray("Gefahr: " + (n <= 5 ? "gering" : n <= 10 ? "mittel" : "hoch")));
            any = true;
        }
        if (!any && st.recovery == null) {
            b.text(Ui.gray("Über Gegner und Gelände weißt du nichts. Wer sich vorher am Lesepult im Planungsraum kundig macht, erfährt mehr."));
        }
        b.text(Ui.gray("Dein Kompass zeigt zum Ziel. Rechtsklick auf den Rückholstein zeigt dir den Stand."));
        b.text(Ui.red("Wer stirbt, verliert alles, was er mitgenommen oder gefunden hat. Es bleibt in einem Bergungsauftrag am Kartentisch erhalten."));
        b.button("Los", 1);
        dev.deutschquest.Net.panel(p, b.build(), i -> { });
    }

}
