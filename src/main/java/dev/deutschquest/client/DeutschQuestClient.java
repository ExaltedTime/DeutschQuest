package dev.deutschquest.client;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import dev.deutschquest.DeutschQuest;
import dev.deutschquest.Net;
import dev.deutschquest.Settings;
import dev.deutschquest.Vocab;
import dev.deutschquest.Word;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client side: the pausing question screen, the German name on item tooltips, and a small label under the crosshair
 * for the block or mob you are looking at. Gender colors: der = blue, die = red, das = green.
 */
public final class DeutschQuestClient {
    private static boolean showTooltips = true;
    /** Jade already shows the German name in its own tooltip, so the label in the middle of the screen is off when Jade is installed. */
    private static boolean showCrosshair = true;

    static final KeyMapping TOGGLE_CROSSHAIR = new KeyMapping("key.deutschquest.crosshair", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.deutschquest");
    static final KeyMapping TOGGLE_TOOLTIPS = new KeyMapping("key.deutschquest.tooltips", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.deutschquest");

    static final KeyMapping MENU = new KeyMapping("key.deutschquest.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.deutschquest");

    private DeutschQuestClient() {}

    @Mod.EventBusSubscriber(modid = DeutschQuest.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent e) {
            Vocab.ensureLoaded();
            showCrosshair = !net.minecraftforge.fml.ModList.get().isLoaded("jade");
            Net.clientQuestion = q -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen instanceof QuestionScreen old) {
                    old.replaced = true; // the next screen takes its place: not a lost question
                }
                mc.setScreen(new QuestionScreen(q.lines(), q.options(), q.canHint()));
            };
            Net.clientChest = CampChestScreen.Hook::announce;
            Net.clientPanel = pn -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen instanceof PanelScreen old) {
                    old.replaced = true;
                }
                mc.setScreen(new PanelScreen(pn));
            };
            Net.clientWrite = w -> Minecraft.getInstance().setScreen(new WritingScreen(w.title(), w.lines(), w.minWords(), w.maxWords(), w.initial(), w.voice()));
            EnchantMask.init();
            Net.clientSpeak = m -> Tts.speak(m.text(), m.rate());
            Net.clientTranscript = t -> {
                if (Minecraft.getInstance().screen instanceof WritingScreen ws) {
                    ws.onTranscript(t.text(), t.message());
                }
            };
            Net.clientNotebook = d -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen instanceof NotebookScreen ns) {
                    ns.update(d);
                } else {
                    mc.setScreen(new NotebookScreen(d));
                }
            };
            Net.clientCoins = c -> CoinsHud.coins = c;
            Net.clientHint = h -> {
                if (Minecraft.getInstance().screen instanceof QuestionScreen qs) {
                    qs.setHint(h.text());
                }
            };
        }

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(TOGGLE_CROSSHAIR);
            e.register(TOGGLE_TOOLTIPS);
            e.register(MENU);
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
            while (TOGGLE_CROSSHAIR.consumeClick()) {
                showCrosshair = !showCrosshair;
                notice(mc, "Fadenkreuz-Wort: " + (showCrosshair ? "an" : "aus"));
            }
            while (TOGGLE_TOOLTIPS.consumeClick()) {
                showTooltips = !showTooltips;
                notice(mc, "Tooltips auf Deutsch: " + (showTooltips ? "an" : "aus"));
            }
        }

        /**
         * The notebook button on the inventory screen. By default ("auto") it sits against the inventory panel, in the first of a few places that is on the screen and
         * does not touch another widget (see {@link ButtonPlacement}): the screen corner belongs to the sidebars of FTB Library / FTB Quests and to JEI's bookmark list.
         * Setting {@code notebookButton}: "corner" is the old place (top left, beside the FTB sidebar), "hidden" leaves it out (the K menu still has the notebook).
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

        @SubscribeEvent
        public static void tooltip(ItemTooltipEvent e) {
            if (!showTooltips || e.getItemStack().isEmpty()) {
                return;
            }
            Word w = Vocab.BY_MC.get(BuiltInRegistries.ITEM.getKey(e.getItemStack().getItem()).toString());
            if (w != null) {
                e.getToolTip().add(label(w));
            }
        }

        @SubscribeEvent
        public static void hud(RenderGuiOverlayEvent.Post e) {
            if (!showCrosshair || e.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null) {
                return;
            }
            Word w = lookedAt(mc);
            if (w == null) {
                return;
            }
            GuiGraphics ctx = e.getGuiGraphics();
            Component text = label(w);
            int x = e.getWindow().getGuiScaledWidth() / 2;
            int y = e.getWindow().getGuiScaledHeight() / 2 + 14;
            int half = mc.font.width(text) / 2;
            ctx.fill(x - half - 3, y - 2, x + half + 3, y + 10, 0x80000000); // translucent backdrop
            ctx.drawString(mc.font, text, x - half, y, 0xFFFFFFFF, true);
        }
    }

    private static Word lookedAt(Minecraft mc) {
        HitResult hit = mc.hitResult;
        if (hit == null) {
            return null;
        }
        if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult bhr) {
            var block = mc.level.getBlockState(bhr.getBlockPos()).getBlock();
            Word w = Vocab.BY_MC.get(BuiltInRegistries.BLOCK.getKey(block).toString());
            if (w == null) {
                w = Vocab.BY_MC.get(BuiltInRegistries.ITEM.getKey(block.asItem()).toString());
            }
            return w;
        }
        if (hit.getType() == HitResult.Type.ENTITY && hit instanceof EntityHitResult ehr) {
            return Vocab.BY_MC.get(BuiltInRegistries.ENTITY_TYPE.getKey(ehr.getEntity().getType()).toString());
        }
        return null;
    }

    /** "der Apfel · apple" with the article colored by gender. */
    private static MutableComponent label(Word w) {
        MutableComponent t = Component.empty();
        if (w.isNoun()) {
            ChatFormatting c = switch (w.article()) {
                case "der" -> ChatFormatting.BLUE;
                case "die" -> ChatFormatting.RED;
                default -> ChatFormatting.GREEN;
            };
            t.append(Component.literal(w.article() + " ").withStyle(c, ChatFormatting.BOLD));
        }
        t.append(Component.literal(w.de()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
        t.append(Component.literal("  ·  " + w.primaryEn()).withStyle(ChatFormatting.GRAY));
        return t;
    }

    private static void notice(Minecraft client, String s) {
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal(s).withStyle(ChatFormatting.YELLOW), true);
        }
    }
}
