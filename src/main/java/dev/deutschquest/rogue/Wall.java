package dev.deutschquest.rogue;

import net.minecraft.world.level.border.WorldBorder;

/** Where the border of the camp and the expedition land puts a creature that something has carried past it (plain geometry, so it can be tested without the game). */
public final class Wall {
    /** How far inside the border a creature's middle is put: where vanilla's own collision leaves a walker (half its width). */
    public static final double REST = 0.3;

    /** Development: the wall can be switched off (`/deutsch rogue wall off`, with -Ddq.test=true) to see what vanilla's border alone does. */
    public static volatile boolean enabled = true;

    private Wall() {}

    /**
     * Where a point outside the border (or right at it) belongs: the nearest point {@link #REST} inside; null if it is inside already. Vanilla's collision leaves a
     * walker 0.3 inside, so anything closer than 0.05 to the line has been carried there by something else (an ender pearl, a spell, a command).
     */
    public static double[] inside(WorldBorder wb, double x, double z) {
        double nx = Math.max(wb.getMinX() + REST, Math.min(wb.getMaxX() - REST, x));
        double nz = Math.max(wb.getMinZ() + REST, Math.min(wb.getMaxZ() - REST, z));
        boolean past = x > wb.getMaxX() - 0.05 || x < wb.getMinX() + 0.05 || z > wb.getMaxZ() - 0.05 || z < wb.getMinZ() + 0.05;
        return past ? new double[] {nx, nz} : null;
    }
}
