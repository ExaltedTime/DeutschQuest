package dev.deutschquest.client;

import dev.deutschquest.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** The notebook button in the corner of the inventory screen: a small leather book with a gold bookmark, drawn with rectangles. */
public class NotebookButton extends Button {
    public NotebookButton(int x, int y) {
        super(x, y, 20, 20, Component.literal("Notizbuch"), b -> Net.CHANNEL.sendToServer(new Net.NotebookReq("")), DEFAULT_NARRATION);
        setTooltip(Tooltip.create(Component.literal("Notizbuch: gefundene Geschichten")));
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        boolean hot = isHoveredOrFocused();
        g.fill(x, y, x + 20, y + 20, hot ? 0xFFFFFFFF : 0xFF000000);
        g.fill(x + 1, y + 1, x + 19, y + 19, hot ? 0xFF8A6038 : 0xFF5A3A22);
        g.fill(x + 3, y + 3, x + 17, y + 17, 0xFFF3E7C9); // the page edge
        g.fill(x + 3, y + 3, x + 6, y + 17, hot ? 0xFF8A6038 : 0xFF6B4528); // the spine
        g.fill(x + 8, y + 6, x + 15, y + 7, 0xFF7B6A55); // lines of text
        g.fill(x + 8, y + 9, x + 15, y + 10, 0xFF7B6A55);
        g.fill(x + 8, y + 12, x + 13, y + 13, 0xFF7B6A55);
        g.fill(x + 13, y + 1, x + 16, y + 9, 0xFFB8860B); // bookmark
    }
}
