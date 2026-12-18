package dev.deutschquest.client;

import dev.deutschquest.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The camp's two chest windows (stash and armory) in the look of the other camp menus: a dark panel, a title with a coloured rule, slots that are not yet unlocked
 * hatched out. The geometry is the vanilla chest's, so every slot is where the server's menu has it.
 */
public class CampChestScreen extends AbstractContainerScreen<ChestMenu> {
    private static final int BG = 0xF2121218;
    private static final int EDGE = 0xFF3C3C4E;
    private static final int HEAD = 0xFF1C1C28;

    private final Net.ChestStyle style;
    private final int rows;

    public CampChestScreen(ChestMenu menu, Inventory inv, Net.ChestStyle style) {
        super(menu, inv, style.title());
        this.style = style;
        this.rows = menu.getRowCount();
        this.imageHeight = 114 + rows * 18;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    private static int dim(int a) {
        return 0xFF000000 | (((a >> 16) & 255) / 3) << 16 | (((a >> 8) & 255) / 3) << 8 | ((a & 255) / 3);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int button, ClickType type) {
        if (slot != null && slot.index >= style.usable() && slot.index < rows * 9) {
            return; // locked
        }
        super.slotClicked(slot, slotId, button, type);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        renderBackground(g);
        super.render(g, mx, my, delta);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float delta, int mx, int my) {
        int x = leftPos;
        int y = topPos;
        int w = imageWidth;
        int h = imageHeight;
        g.fill(x - 9, y - 31, x + w + 9, y + h + 9, EDGE);
        g.fill(x - 8, y - 30, x + w + 8, y + h + 8, BG);
        g.fill(x - 8, y - 30, x + w + 8, y + 12, HEAD);
        g.fill(x - 8, y + 10, x + w + 8, y + 12, style.accent());
        g.pose().pushPose();
        g.pose().translate(x, y - 25, 0);
        g.pose().scale(1.4f, 1.4f, 1f);
        g.drawString(font, title.copy().withStyle(s -> s.withBold(true)), 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        g.drawString(font, style.sub(), x, y - 8, 0xFF9FA8B8, false);
        int used = 0;
        for (int i = 0; i < Math.min(style.usable(), rows * 9); i++) {
            if (!menu.getSlot(i).getItem().isEmpty()) {
                used++;
            }
        }
        Component cap = Component.literal(used + " / " + style.usable() + " Plätze");
        g.drawString(font, cap, x + w - font.width(cap), y - 22, used >= style.usable() ? 0xFFE06060 : 0xFF9FA8B8, false);
        for (Slot s : menu.slots) {
            int sx = x + s.x;
            int sy = y + s.y;
            boolean box = s.index < rows * 9 && s.container == menu.getContainer();
            boolean locked = box && s.index >= style.usable();
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, locked ? 0xFF2A1A1A : box ? dim(style.accent()) : 0xFF2A2A38);
            g.fill(sx, sy, sx + 16, sy + 16, locked ? 0xFF140C0C : 0xFF0E0E14);
            if (locked) {
                for (int k = 0; k < 16; k += 4) {
                    g.fill(sx + k, sy, sx + k + 1, sy + 16, 0xFF2A1818);
                }
            }
        }
        g.drawString(font, Component.literal("Dein Inventar"), x + 8, y + inventoryLabelY, 0xFF8890A0, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        // the title is drawn in renderBg
    }

    /** Swaps the vanilla chest window for this one when the server announced a camp window. */
    @Mod.EventBusSubscriber(modid = "deutschquest", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Hook {
        static volatile Net.ChestStyle pending;
        static volatile long pendingAt;

        private Hook() {}

        public static void announce(Net.ChestStyle s) {
            pending = s;
            pendingAt = System.currentTimeMillis();
        }

        @SubscribeEvent
        public static void styleChestScreen(ScreenEvent.Opening e) {
            Net.ChestStyle s = pending;
            if (s == null || !(e.getNewScreen() instanceof ContainerScreen cs) || System.currentTimeMillis() - pendingAt > 5000) {
                return;
            }
            pending = null;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                e.setNewScreen(new CampChestScreen(cs.getMenu(), mc.player.getInventory(), s));
            }
        }
    }
}
