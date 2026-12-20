package dev.deutschquest;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;

/**
 * The per-world switch of the roguelite game: the game rule {@code deutschquestEnabled}. It is set with a checkbox on the world-creation screen (or later with
 * {@code /gamerule deutschquestEnabled false}). Off, the world is plain Minecraft: no camp, no expeditions, no welcome film, no border work. What stays is what is
 * only a tool: the bestiary, the enchantment art and the commands.
 */
public final class Toggle {
    public static final GameRules.Key<GameRules.BooleanValue> KEY = GameRules.register("deutschquestEnabled", GameRules.Category.MISC, GameRules.BooleanValue.create(true));

    private Toggle() {}

    /** Whether the game of DeutschQuest (camp, expeditions) is on in this world. */
    public static boolean on(MinecraftServer server) {
        return server == null || server.getGameRules().getBoolean(KEY);
    }

    /** Forces the class to load (and the rule to register) before any world is created. */
    public static void init() {
        // the static initializer does the work
    }
}
