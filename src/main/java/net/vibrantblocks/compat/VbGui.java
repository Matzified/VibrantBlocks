package net.vibrantblocks.compat;

import net.minecraft.client.gui.Font;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;*/
//?}

/**
 * Wrapper around {@code GuiGraphics} (1.21-1.21.11) and {@code GuiGraphicsExtractor} (26.1-26.4).
 */
public final class VbGui {
    //? if >=26.1 {
    private final GuiGraphicsExtractor g;

    public VbGui(GuiGraphicsExtractor g) {
        this.g = g;
    }

    public GuiGraphicsExtractor raw() {
        return g;
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y2, color);
    }

    public void fillOutline(int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y1 + 1, color);
        g.fill(x1, y2 - 1, x2, y2, color);
        g.fill(x1, y1, x1 + 1, y2, color);
        g.fill(x2 - 1, y1, x2, y2, color);
    }

    public void text(Font font, String text, int x, int y, int color, boolean shadow) {
        g.text(font, text, x, y, color, shadow);
    }

    public void centeredText(Font font, String text, int cx, int y, int color) {
        int w = font.width(text);
        g.text(font, text, cx - w / 2, y, color, true);
    }

    public void item(ItemStack stack, int x, int y) {
        if (stack != null && !stack.isEmpty()) {
            g.item(stack, x, y);
        }
    }

    public void enableScissor(int x1, int y1, int x2, int y2) {
        g.enableScissor(x1, y1, x2, y2);
    }

    public void disableScissor() {
        g.disableScissor();
    }
    //?} else {
    /*private final GuiGraphics g;

    public VbGui(GuiGraphics g) {
        this.g = g;
    }

    public GuiGraphics raw() {
        return g;
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y2, color);
    }

    public void fillOutline(int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y1 + 1, color);
        g.fill(x1, y2 - 1, x2, y2, color);
        g.fill(x1, y1, x1 + 1, y2, color);
        g.fill(x2 - 1, y1, x2, y2, color);
    }

    public void text(Font font, String text, int x, int y, int color, boolean shadow) {
        g.drawString(font, text, x, y, color, shadow);
    }

    public void centeredText(Font font, String text, int cx, int y, int color) {
        int w = font.width(text);
        g.drawString(font, text, cx - w / 2, y, color, true);
    }

    public void item(ItemStack stack, int x, int y) {
        if (stack != null && !stack.isEmpty()) {
            g.renderItem(stack, x, y);
        }
    }

    public void enableScissor(int x1, int y1, int x2, int y2) {
        g.enableScissor(x1, y1, x2, y2);
    }

    public void disableScissor() {
        g.disableScissor();
    }*/
    //?}
}
