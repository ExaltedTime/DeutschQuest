package dev.deutschquest;

import dev.deutschquest.learning.SkillState;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Language milestones as vanilla advancements (data pack, trigger {@code minecraft:impossible}, granted by the server). They show in the advancement screen (and in mods that
 * replace it) and, because they are ordinary advancements, FTB Quests can attach them as <b>language objectives</b> to its chapters with its stock "advancement" task: no
 * dependency on FTB's code, and per-player credit stays with the learning model.
 */
public final class Milestones {
    private Milestones() {}

    public static void award(ServerPlayer p, String id) {
        if (p.getServer() == null || p.connection == null) {
            return; // fake players (tests) have no advancement tracker to update
        }
        Advancement adv = p.getServer().getAdvancements().getAdvancement(new ResourceLocation(DeutschQuest.MOD_ID, id));
        if (adv != null && !p.getAdvancements().getOrStartProgress(adv).isDone()) {
            p.getAdvancements().award(adv, "done");
        }
    }

    public static void welcome(ServerPlayer p) {
        award(p, "root");
    }

    public static void firstText(ServerPlayer p) {
        award(p, "first_text");
    }

    public static void scenarioStarted(ServerPlayer p, String scenarioId) {
        if (scenarioId.equals("rat-der-grenzstadt")) {
            award(p, "council_started");
        }
    }

    public static void scenarioFinished(ServerPlayer p, String scenarioId, boolean objectiveMet) {
        if (scenarioId.equals("rat-der-grenzstadt")) {
            award(p, "council_done");
        } else if (scenarioId.equals("lagerbericht")) {
            award(p, "storage_done");
        }
        PlayerData d = DeutschQuest.data(p);
        if (d.scenariosDone.size() >= 3) {
            award(p, "scenarios_3");
        }
        if (!ScenarioService.SHIPPED.isEmpty() && d.scenariosDone.containsAll(ScenarioService.SHIPPED)) {
            award(p, "scenarios_all");
        }
    }

    /** After every learning update: one and five secure skills. */
    public static void check(ServerPlayer p, PlayerData d) {
        long secure = d.learning.skills().values().stream().filter(SkillState::secure).count();
        if (secure >= 1) {
            award(p, "secure_1");
        }
        if (secure >= 5) {
            award(p, "secure_5");
        }
    }
}
