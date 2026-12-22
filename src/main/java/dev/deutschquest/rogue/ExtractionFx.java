package dev.deutschquest.rogue;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;

/**
 * What the player sees and hears at the extraction stone: a beam of light that marks the place from far away (a beacon beside the stone with a coloured pane above it;
 * where the sky is closed a column of particles does the same), none while the job is open, green once the stone can be used; a ring that closes in while the
 * channel runs, with a note that rises every second; and, when the channel breaks, a red title, a red beam, a shattering sound and a red burst.
 */
final class ExtractionFx {
    /** How long the beam stays red after an interruption (ticks). */
    static final int RED_TICKS = 60;

    private ExtractionFx() {}

    /** The beacon that sends the beam up: two blocks beside the stone (the stone's own top stays free to click on). */
    static BlockPos beacon(BlockPos stone) {
        return stone.offset(-2, 0, 0);
    }

    static BlockPos pane(BlockPos stone) {
        return beacon(stone).above();
    }

    /** True for the blocks of the beam (they may not be broken or blown up). */
    static boolean isBeam(BlockPos stone, BlockPos pos) {
        if (pos.equals(beacon(stone)) || pos.equals(pane(stone))) {
            return true;
        }
        BlockPos b = beacon(stone);
        return pos.getY() == b.getY() - 1 && Math.abs(pos.getX() - b.getX()) <= 1 && Math.abs(pos.getZ() - b.getZ()) <= 1;
    }

    /** True while the beam stands (it is only built once the stone can be used). */
    static boolean shown(ServerLevel run, BlockPos stone) {
        return run.getBlockState(beacon(stone)).is(Blocks.BEACON);
    }

    /** Builds the beam: nothing marks the stone while the job is open; this is called when it becomes usable. */
    static void show(ServerLevel run, BlockPos stone) {
        if (shown(run, stone)) {
            return;
        }
        // a beacon sends no beam without a base of metal blocks under it (the smallest one is 3 x 3)
        BlockPos b = beacon(stone);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                run.setBlock(b.offset(x, -1, z), Blocks.IRON_BLOCK.defaultBlockState(), 2);
            }
        }
        run.setBlock(b, Blocks.BEACON.defaultBlockState(), 2);
    }

    private static void color(ServerLevel run, BlockPos stone, Block glass) {
        BlockPos at = pane(stone);
        if (!run.getBlockState(at).is(glass)) {
            run.setBlock(at, glass.defaultBlockState(), 3);
        }
    }

    /** The job is done: the stone may be used, the beam turns green. */
    static void ready(ServerLevel run, Missions.Run st) {
        show(run, st.extract);
        if (st.fxRed <= 0) {
            color(run, st.extract, Blocks.LIME_STAINED_GLASS);
        }
    }

    /** Every tick for every open run. */
    static void tick(MinecraftServer server, long time) {
        for (Missions.Run st : java.util.List.copyOf(Missions.RUNS.values())) {
            ServerLevel run = server.getLevel(st.key);
            if (run == null || st.extract == null) {
                continue;
            }
            if (st.fxRed > 0 && --st.fxRed == 0) {
                color(run, st.extract, st.done || Objectives.requiredDone(st.objectives) ? Blocks.LIME_STAINED_GLASS : Blocks.CYAN_STAINED_GLASS);
            }
            double x = st.extract.getX() + 0.5;
            double y = st.extract.getY();
            double z = st.extract.getZ() + 0.5;
            boolean live = st.channel > 0;
            if (time % 20 == 0 && !shown(run, st.extract) && (st.done || Objectives.requiredDone(st.objectives))) {
                ready(run, st); // a run taken up again with its job already done
            }
            if (!shown(run, st.extract)) {
                continue;
            }
            if (time % 10 == 0 || live) {
                // the column of particles: always there, so the place is found even where a roof closes the beam
                boolean red = st.fxRed > 0;
                var kind = red ? new DustParticleOptions(new Vector3f(1f, 0.1f, 0.1f), 1.4f) : null;
                for (int i = 0; i < (live ? 3 : 1); i++) {
                    double h = 1 + run.random.nextDouble() * 14;
                    if (kind != null) {
                        run.sendParticles(kind, x, y + h, z, 2, 0.15, 0.1, 0.15, 0);
                    } else {
                        run.sendParticles(ParticleTypes.END_ROD, x, y + h, z, 1, 0.1, 0.2, 0.1, 0.01);
                    }
                }
            }
            if (live) {
                // a ring that closes in as the channel runs out
                int total = TestMode.on() ? 20 : 80;
                double r = 0.6 + 2.4 * st.channel / total;
                for (int i = 0; i < 12; i++) {
                    double a = (time * 0.35) + i * Math.PI / 6;
                    run.sendParticles(ParticleTypes.END_ROD, x + Math.cos(a) * r, y + 0.3, z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    /** The channel starts: green flash, a rising hum. */
    static void started(ServerPlayer p, Missions.Run st, boolean success) {
        ServerLevel run = p.serverLevel();
        show(run, st.extract);
        color(run, st.extract, success ? Blocks.WHITE_STAINED_GLASS : Blocks.YELLOW_STAINED_GLASS);
        run.playSound(null, st.extract, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.2f, 1.0f);
        title(p, Component.literal("Rückholung").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                Component.literal("Bleib stehen und lass dich nicht treffen").withStyle(ChatFormatting.GRAY), 3, 25, 8);
    }

    /** Once a second while the channel runs: the bar and a note that rises. */
    static void second(ServerPlayer p, Missions.Run st, int secondsLeft, int totalSeconds) {
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < totalSeconds; i++) {
            bar.append(i < totalSeconds - secondsLeft ? '█' : '░');
        }
        dev.deutschquest.Msg.actionbarAlways(p, Component.literal("Rückholung  " + bar + "  " + secondsLeft + " s").withStyle(ChatFormatting.AQUA));
        float pitch = 0.7f + 0.3f * (totalSeconds - secondsLeft) / Math.max(1, totalSeconds);
        p.serverLevel().playSound(null, st.extract, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.0f, pitch * 1.6f);
    }

    /** The channel is done (the player is taken away in the same moment): the beam flashes. */
    static void finished(ServerPlayer p, Missions.Run st) {
        p.serverLevel().playSound(null, st.extract, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.0f, 1.0f);
        p.serverLevel().sendParticles(ParticleTypes.FIREWORK, st.extract.getX() + 0.5, st.extract.getY() + 1, st.extract.getZ() + 0.5, 30, 0.4, 0.8, 0.4, 0.15);
    }

    /** The channel broke: a red title, a red beam and a burst, a shattering sound, and the reason in the chat too (the title fades, the chat stays). */
    static void interrupted(ServerPlayer p, Missions.Run st, String reason) {
        ServerLevel run = p.serverLevel();
        st.fxRed = RED_TICKS;
        color(run, st.extract, Blocks.RED_STAINED_GLASS);
        run.playSound(null, st.extract, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.4f, 0.7f);
        run.playSound(null, st.extract, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.4f, 1.0f);
        double x = st.extract.getX() + 0.5;
        double y = st.extract.getY() + 1;
        double z = st.extract.getZ() + 0.5;
        run.sendParticles(new DustParticleOptions(new Vector3f(1f, 0.1f, 0.1f), 2f), x, y, z, 60, 1.2, 0.8, 1.2, 0);
        run.sendParticles(ParticleTypes.SMOKE, x, y, z, 20, 0.8, 0.5, 0.8, 0.02);
        title(p, Component.literal("Rückholung abgebrochen").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal(reason).withStyle(ChatFormatting.GOLD), 3, 40, 12);
        p.sendSystemMessage(Component.literal("✘ Rückholung abgebrochen: " + reason + " Geh zum Stein zurück und versuch es noch einmal.").withStyle(ChatFormatting.RED));
    }

    private static void title(ServerPlayer p, Component title, Component sub, int in, int stay, int out) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(in, stay, out));
        p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }
}
