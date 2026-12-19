package dev.deutschquest.client;

import java.lang.reflect.Method;
import java.io.File;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import dev.deutschquest.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Development aid, off unless the game is started with {@code -Ddq.probe=true}: asks one question, answers it and writes to the log whether the game stayed
 * paused while the next screen was on its way. Not used in normal play.
 */
@Mod.EventBusSubscriber(modid = "deutschquest", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class QuizProbe {
    private static final String TITLE_DIR = System.getProperty("dq.probe.title");
    private static int titleTicks = 0;
    private static final boolean ON = Boolean.getBoolean("dq.probe") || System.getProperty("dq.probe.rogue") != null || System.getProperty("dq.probe.layout") != null;
    private static int ticks = 0;
    private static int walk = 0;
    private static int phase = 0;
    private static int since = 0;
    private static Screen last;

    private QuizProbe() {
    }

    private static String clientTop(Minecraft mc) {
        int x = mc.player.getBlockX();
        int z = mc.player.getBlockZ();
        if (!mc.level.hasChunkAt(new net.minecraft.core.BlockPos(x, 0, z))) {
            return "nochunk";
        }
        StringBuilder sb = new StringBuilder();
        for (int y = 110; y > -60; y--) {
            if (!mc.level.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).isAir()) {
                sb.append(y).append(':').append(mc.level.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).getBlock().getDescriptionId().replace("block.minecraft.", ""));
                if (++n2 >= 1) {
                    break;
                }
            }
        }
        n2 = 0;
        return sb.toString();
    }

    private static int n2 = 0;

    private static BlockPos clickAt;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (TITLE_DIR != null && e.phase == TickEvent.Phase.END) { // the main menu: a picture of it, then quit
            Minecraft m = Minecraft.getInstance();
            if (m.level == null && m.screen instanceof net.minecraft.client.gui.screens.TitleScreen) {
                titleTicks++;
                if (titleTicks == 150) {
                    System.out.println("[dq-probe] title screen is " + m.screen.getClass().getName());
                    Screenshot.grab(new File(TITLE_DIR), "title.png", m.getMainRenderTarget(), c -> {});
                } else if (titleTicks == 190) {
                    m.stop();
                }
            }
        }
        if (!ON || e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        ticks++;
        if (walk != 0) { // a script step "walk:<ticks>": hold the forward key (and sprint), as a player pushing against something would; "watch:<ticks>" only logs
            if (walk > 0) {
                mc.options.keyUp.setDown(true);
                mc.options.keySprint.setDown(true);
            }
            var wb = mc.level.getWorldBorder();
            System.out.println("[dq-probe] walk x=" + String.format("%.2f z=%.2f", mc.player.getX(), mc.player.getZ()) + " inside=" + String.format("%.2f", Math.min(wb.getMaxX() - mc.player.getX(), Math.min(mc.player.getX() - wb.getMinX(), Math.min(wb.getMaxZ() - mc.player.getZ(), mc.player.getZ() - wb.getMinZ()))))
                    + " speed=" + String.format("%.2f", mc.player.getDeltaMovement().horizontalDistance()) + " flying=" + mc.player.getAbilities().flying + " dim=" + mc.level.dimension().location());
            walk += walk > 0 ? -1 : 1;
            if (walk == 0) {
                mc.options.keyUp.setDown(false);
                mc.options.keySprint.setDown(false);
            }
        }
        String rogueDir = System.getProperty("dq.probe.rogue");
        if (rogueDir != null) { // the roguelite loop: photograph the camp, run the self test (server side), photograph the result
            if (ticks == 240 && mc.getSingleplayerServer() != null) {
                var srv = mc.getSingleplayerServer();
                var profile = mc.player.getGameProfile();
                srv.execute(() -> srv.getPlayerList().op(profile));
            } else if (ticks == 300) {
                Screenshot.grab(new File(rogueDir), "camp_1.png", mc.getMainRenderTarget(), c -> {});
            } else if (System.getProperty("dq.probe.script") != null) {
                if (ticks >= 330 && ticks % 10 == 0) {
                    System.out.println("[dq-probe] pos " + String.format("%.1f %.1f %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()) + " " + mc.level.dimension().location() + " hp=" + mc.player.getHealth() + " border=" + (int) mc.level.getWorldBorder().getSize() + "@" + (int) mc.level.getWorldBorder().getCenterX() + "," + (int) mc.level.getWorldBorder().getCenterZ() + " clientTop=" + clientTop(mc) + " screen=" + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()));
                } // a script: cmd:<command> | shot:<name> | ans:<option number>, one step every 50 ticks
                String[] steps = System.getProperty("dq.probe.script").split(";");
                int i = (ticks - 330) / 50;
                if (ticks >= 330 && (ticks - 330) % 50 == 0 && i < steps.length) {
                    String st = steps[i];
                    if (st.startsWith("cmd:")) {
                        mc.player.connection.sendCommand(st.substring(4));
                    } else if (st.startsWith("shot:")) {
                        Screenshot.grab(new File(rogueDir), st.substring(5) + ".png", mc.getMainRenderTarget(), c -> {});
                    } else if (st.startsWith("ans:") && mc.screen instanceof QuestionScreen qs) {
                        try {
                            Method m = QuestionScreen.class.getDeclaredMethod("answer", String.class);
                            m.setAccessible(true);
                            m.invoke(qs, st.substring(4));
                        } catch (ReflectiveOperationException ex) {
                            ex.printStackTrace();
                        }
                    } else if (st.startsWith("ans:") && mc.screen instanceof PanelScreen ps) {
                        ps.pick(Integer.parseInt(st.substring(4)) - 1);
                    } else if (st.equals("esc") && mc.screen != null) {
                        mc.screen.keyPressed(256, 0, 0);
                    } else if (st.startsWith("key:") && mc.screen != null) { // key codes separated by commas, e.g. key:264,264 (down, down)
                        for (String k : st.substring(4).split(",")) {
                            mc.screen.keyPressed(Integer.parseInt(k.trim()), 0, 0);
                        }
                    } else if (st.equals("reload")) { // like F3+T: the resource reload puts the loading overlay up again
                        mc.reloadResourcePacks();
                    } else if (st.equals("close")) {
                        mc.setScreen(null);
                    } else if (st.startsWith("walk:")) {
                        walk = Integer.parseInt(st.substring(5));
                    } else if (st.startsWith("watch:")) { // log the position every tick for a while, with no keys held
                        walk = -Integer.parseInt(st.substring(6));
                    } else if (st.startsWith("select:")) {
                        mc.player.getInventory().selected = Integer.parseInt(st.substring(7));
                    } else if (st.startsWith("click:") && mc.getSingleplayerServer() != null) { // click:<station>: go next to the station block and right-click it, as a player would
                        var srv = mc.getSingleplayerServer();
                        String station = st.substring(6);
                        srv.execute(() -> {
                            var rd = dev.deutschquest.rogue.RogueData.get(srv);
                            var at = rd.stations.get(station);
                            System.out.println("[dq-probe] station " + station + " at " + at + " tier=" + rd.tier + " dialog=" + Net.hasDialog(mc.player.getUUID()));
                            if (at != null) {
                                var sp = srv.getPlayerList().getPlayer(mc.player.getUUID());
                                sp.teleportTo(dev.deutschquest.rogue.Camp.level(srv), at.getX() + 0.5, at.getY(), at.getZ() + 2.5, 180f, 30f);
                                clickAt = at;
                            }
                        });
                    } else if (st.equals("tap") && clickAt != null) {
                        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(clickAt), net.minecraft.core.Direction.SOUTH, clickAt, false);
                        var res = mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                        System.out.println("[dq-probe] right-click on " + clickAt + " -> " + res);
                    } else if (st.equals("use")) {
                        mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
                    } else if (st.equals("fly")) { // creative flight, as a player double-tapping jump would start it
                        mc.player.setPos(mc.player.getX(), mc.player.getY() + 3, mc.player.getZ()); // in the air: the client drops flight the moment it is on the ground
                        mc.player.setOnGround(false);
                        mc.player.getAbilities().flying = true;
                        mc.player.onUpdateAbilities();
                    }
                } else if (i >= steps.length + 1) {
                    mc.stop();
                }
            } else if (ticks == 320) {
                var stack = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
                stack.enchant(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, 3);
                stack.enchant(net.minecraft.world.item.enchantment.Enchantments.MENDING, 1);
                var lines = new java.util.ArrayList<>(stack.getTooltipLines(mc.player, net.minecraft.world.item.TooltipFlag.Default.NORMAL));
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.ItemTooltipEvent(stack, mc.player, lines, net.minecraft.world.item.TooltipFlag.Default.NORMAL));
                for (var l : lines) {
                    System.out.println("[dq-probe] tooltip: '" + l.getString() + "' font=" + l.getStyle().getFont() + " obfuscated=" + l.getStyle().isObfuscated());
                }
            } else if (ticks == 340) {
                mc.player.connection.sendCommand("deutsch rogue selftest");
                System.out.println("[dq-probe] rogue selftest sent");
            } else if (ticks == 1200) {
                Screenshot.grab(new File(rogueDir), "after.png", mc.getMainRenderTarget(), c -> {});
            } else if (ticks == 1260) {
                mc.stop();
            }
            return;
        }
        String shotDir = System.getProperty("dq.probe.layout");
        if (shotDir != null) { // layout check: an answer screen with a second button, photographed
            if (ticks == 250) {
                Net.clientQuestion.accept(new Net.Question(List.of(Component.literal(" "), Component.literal("✔ Richtig!").withStyle(net.minecraft.ChatFormatting.GREEN, net.minecraft.ChatFormatting.BOLD),
                        Component.literal("Regel: Nach \"dass\" steht das Verb am Ende."), Component.literal(" ")), List.of("Weiter", "Alle 3 wartenden Fundstücke jetzt durchgehen"), false));
            } else if (ticks == 330) {
                Screenshot.grab(new File(shotDir), "answer_two_buttons.png", mc.getMainRenderTarget(), c -> {});
            } else if (ticks == 380) {
                mc.stop();
            }
            return;
        }
        if (ticks == 240 && mc.getSingleplayerServer() != null) {
            var srv = mc.getSingleplayerServer();
            var profile = mc.player.getGameProfile();
            srv.execute(() -> srv.getPlayerList().op(profile)); // the test world has no cheats: make the player an operator so the quiz command is allowed
        }
        if (phase == 0 && ticks == 290) {
            mc.player.connection.sendCommand("deutsch quiz");
            System.out.println("[dq-probe] asked for a question");
            phase = 1;
        } else if (phase == 1 && mc.screen instanceof QuestionScreen qs) {
            System.out.println("[dq-probe] question open, paused=" + mc.isPaused() + " single=" + mc.hasSingleplayerServer());
            last = qs;
            if (Boolean.getBoolean("dq.probe.lose")) { // as if a container closing packet had closed it
                mc.setScreen(null);
                System.out.println("[dq-probe] screen closed from outside");
                phase = 2;
                return;
            }
            try {
                Method m = QuestionScreen.class.getDeclaredMethod("answer", String.class);
                m.setAccessible(true);
                m.invoke(qs, "1");
            } catch (ReflectiveOperationException ex) {
                ex.printStackTrace();
            }
            phase = 2;
        } else if (phase == 2) {
            since++;
            String name = mc.screen == null ? "none" : mc.screen.getClass().getSimpleName() + (mc.screen == last ? "(same)" : "(new)");
            System.out.println("[dq-probe] t+" + since + " screen=" + name + " paused=" + mc.isPaused());
            if (since >= 60) {
                mc.stop();
            }
        }
    }
}
