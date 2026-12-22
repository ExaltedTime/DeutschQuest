package dev.deutschquest.client;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Net;
import dev.deutschquest.Settings;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client side: the key that opens the bestiary, the menu and chest screens' hooks, and the notebook button on the inventory screen. */
public final class DeutschQuestClient {
    static final KeyMapping MENU = new KeyMapping("key.deutschquest.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.deutschquest");

    static final KeyMapping JOURNAL = new KeyMapping("key.deutschquest.journal", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.deutschquest");

    static final KeyMapping OBJECTIVES = new KeyMapping("key.deutschquest.objectives", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.deutschquest");

    private DeutschQuestClient() {}

    @Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent e) {
            Net.clientChest = CampChestScreen.Hook::announce;
            Net.clientPanel = pn -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen instanceof PanelScreen old) {
                    old.replaced = true;
                }
                mc.setScreen(new PanelScreen(pn));
            };
            EnchantMask.init();
            Net.clientNotebook = d -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen instanceof NotebookScreen ns) {
                    ns.update(d);
                } else {
                    mc.setScreen(new NotebookScreen(d));
                }
            };
            Net.clientCoins = c -> CoinsHud.coins = c;
            Net.clientHud = ObjectivesHud::news;
            Net.clientLoading = LoadingScreen::news;
            Net.clientIntro = m -> Minecraft.getInstance().setScreen(new IntroScreen());
            Pictures.init();
        }

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(MENU);
            e.register(JOURNAL);
            e.register(OBJECTIVES);
        }
    }

    @Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void loggedIn(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn e) {
            dev.deutschquest.perf.MemoryWatch.worldEntered();
        }

        @SubscribeEvent
        public static void loggedOut(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) {
            dev.deutschquest.perf.MemoryWatch.worldLeft();
            EnchantMask.reset();
            CoinsHud.coins = -1;
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            while (MENU.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    Net.CHANNEL.sendToServer(new Net.Action(2));
                }
            }
            while (OBJECTIVES.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    ObjectivesHud.visible = !ObjectivesHud.visible;
                }
            }
            while (JOURNAL.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    Net.CHANNEL.sendToServer(new Net.Action(3));
                }
            }
        }

        /**
         * The bestiary button on the inventory screen. By default ("auto") it sits against the inventory panel, in the first of a few places that is on the screen and
         * does not touch another widget (see {@link ButtonPlacement}): the screen corner belongs to the sidebars of FTB Library / FTB Quests and to JEI's bookmark list.
         * Setting {@code notebookButton}: "corner" is the old place (top left, beside the FTB sidebar), "hidden" leaves it out (the K key still opens it).
         */
        @SubscribeEvent
        public static void inventoryButton(net.minecraftforge.client.event.ScreenEvent.Init.Post e) {
            if (!(e.getScreen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen screen)) {
                return;
            }
            String mode = Settings.notebookButton;
            if (mode.equals("hidden")) {
                return;
            }
            java.util.List<ButtonPlacement.Rect> others = new java.util.ArrayList<>();
            int x = 2;
            int y = 2;
            for (var w : e.getListenersList()) {
                if (w instanceof net.minecraft.client.gui.components.AbstractWidget aw && aw.visible) {
                    others.add(new ButtonPlacement.Rect(aw.getX(), aw.getY(), aw.getWidth(), aw.getHeight()));
                    if (aw.getClass().getName().contains("SidebarGroupGuiButton") && x == 2) {
                        x = aw.getX() + Math.max(aw.getWidth(), 17) + 4;
                        y = aw.getY();
                    }
                }
            }
            if (!mode.equals("corner")) {
                int[] at = ButtonPlacement.choose(screen.width, screen.height, screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(), screen.getYSize(), others);
                x = at[0];
                y = at[1];
            }
            e.addListener(new NotebookButton(x, y));
        }
    }
}
