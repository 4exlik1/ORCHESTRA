package app.orchestra.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Small, mapping-safe 2D rendering toolkit shared by ClickGUI and HUD. */
public final class OrchestraRender {
    private OrchestraRender() {}

    public static void rect(GuiGraphics g, int x, int y, int w, int h, int color) {
        if (w > 0 && h > 0) g.fill(x, y, x + w, y + h, color);
    }

    public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        if (w > 0 && h > 0) g.renderOutline(x, y, w, h, color);
    }

    public static void roundedRect(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (r == 0) { rect(g, x, y, w, h, color); return; }
        rect(g, x + r, y, w - 2 * r, h, color);
        rect(g, x, y + r, r, h - 2 * r, color);
        rect(g, x + w - r, y + r, r, h - 2 * r, color);
        for (int row = 0; row < r; row++) {
            int inset = r - (int)Math.floor(Math.sqrt((double)r * r - (double)(r-row)*(r-row)));
            rect(g, x + inset, y + row, w - inset * 2, 1, color);
            rect(g, x + inset, y + h - row - 1, w - inset * 2, 1, color);
        }
    }

    public static void horizontalGradient(GuiGraphics g, int x, int y, int w, int h, int left, int right) {
        if (w <= 0 || h <= 0) return;
        for (int i = 0; i < w; i++) rect(g, x + i, y, 1, h, mix(left, right, w <= 1 ? 0f : (float)i/(w-1)));
    }

    public static void verticalGradient(GuiGraphics g, int x, int y, int w, int h, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        for (int i = 0; i < h; i++) rect(g, x, y + i, w, 1, mix(top, bottom, h <= 1 ? 0f : (float)i/(h-1)));
    }

    public static void shadow(GuiGraphics g, int x, int y, int w, int h, int layers, int color) {
        int count = Math.max(0, Math.min(layers, 12));
        for (int i = count; i >= 1; i--) {
            int alpha = (color >>> 24) & 255;
            int faded = (Math.max(0, alpha / (i + 2)) << 24) | (color & 0x00FFFFFF);
            rect(g, x - i, y - i, w + i * 2, h + i * 2, faded);
        }
    }

    public static void text(GuiGraphics g, Font font, String value, int x, int y, int color) {
        g.drawString(font, Component.literal(value), x, y, color, false);
    }

    public static void centeredText(GuiGraphics g, Font font, String value, int centerX, int y, int color) {
        text(g, font, value, centerX - font.width(value) / 2, y, color);
    }

    private static int mix(int a, int b, float t) {
        int aa = (a >>> 24) & 255, ar = (a >>> 16) & 255, ag = (a >>> 8) & 255, ab = a & 255;
        int ba = (b >>> 24) & 255, br = (b >>> 16) & 255, bg = (b >>> 8) & 255, bb = b & 255;
        int alpha = Math.round(aa + (ba-aa)*t), red = Math.round(ar + (br-ar)*t);
        int green = Math.round(ag + (bg-ag)*t), blue = Math.round(ab + (bb-ab)*t);
        return (alpha<<24) | (red<<16) | (green<<8) | blue;
    }
}