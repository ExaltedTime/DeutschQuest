package dev.deutschquest.compat;

import dev.deutschquest.DeutschQuest;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.WaystoneTeleportEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Waystones: teleports work normally in the camp and are blocked on expeditions. */
public final class WaystonesCompat {
    private WaystonesCompat() {}

    public static void init() {
        Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, WaystonesCompat::onTeleport);
        DeutschQuest.LOGGER.info("Waystones integration active: teleports are normal in the camp, blocked on expeditions");
    }

    private static void onTeleport(WaystoneTeleportEvent.Pre e) {
        if (e.getContext().getEntity() instanceof ServerPlayer rp && dev.deutschquest.rogue.Dims.isRun(rp.level().dimension())) {
            e.setCanceled(true); // no waystone travel on an expedition
            rp.sendSystemMessage(Component.literal("Auf einer Expedition funktionieren Wegpunkte nicht.").withStyle(ChatFormatting.GRAY));
        }
    }
}
