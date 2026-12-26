package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.OrchestraClient;
import app.orchestra.client.OrchestraConfig;
import net.minecraft.client.Minecraft;

/** Displays the local movement key states without interacting with other players. */
public final class KeystrokesModule extends Module {
    private static final int KEY_WIDTH = 18;
    private static final int KEY_HEIGHT = 18;
    private static final int GAP = 3;

    public KeystrokesModule() {
        super(
                "Keystrokes",
                "Displays the current WASD and jump key states.",
                "Interface",
                () -> OrchestraConfig.keystrokes,
                value -> OrchestraConfig.keystrokes = value,
                () -> OrchestraConfig.keystrokesScale,
                value -> OrchestraConfig.keystrokesScale = value,
                () -> OrchestraConfig.keystrokesOpacity,
                value -> OrchestraConfig.keystrokesOpacity = value,
                KeystrokesModule::render,
                mc -> KEY_WIDTH * 3 + GAP * 2 + 16,
                KEY_HEIGHT * 3 + GAP * 2 + 16,
                (mc, preview) -> mc.player != null || preview
        );
    }

    private static void render(
            net.minecraft.client.gui.GuiGraphics graphics,
            Minecraft client,
            int x,
            int y,
            int accent,
            boolean preview
    ) {
        int width = KEY_WIDTH * 3 + GAP * 2 + 16;
        int height = KEY_HEIGHT * 3 + GAP * 2 + 16;
        OrchestraClient.panel(graphics, x, y, width, height, accent,
                OrchestraConfig.keystrokesOpacity);

        boolean up = preview || client.options.keyUp.isDown();
        boolean left = preview || client.options.keyLeft.isDown();
        boolean down = preview || client.options.keyDown.isDown();
        boolean right = preview || client.options.keyRight.isDown();
        boolean jump = preview || client.options.keyJump.isDown();

        drawKey(graphics, x + 26, y + 8, "W", up, accent);
        drawKey(graphics, x + 8, y + 29, "A", left, accent);
        drawKey(graphics, x + 29, y + 29, "S", down, accent);
        drawKey(graphics, x + 50, y + 29, "D", right, accent);
        drawKey(graphics, x + 8, y + 50, "JUMP", jump, accent);
    }

    private static void drawKey(
            net.minecraft.client.gui.GuiGraphics graphics,
            int x,
            int y,
            String label,
            boolean active,
            int accent
    ) {
        int width = "JUMP".equals(label) ? KEY_WIDTH * 3 + GAP * 2 : KEY_WIDTH;
        int color = active ? accent : 0xFF302A38;
        graphics.fill(x, y, x + width, y + KEY_HEIGHT, color);
        int textWidth = Minecraft.getInstance().font.width(label);
        graphics.drawString(Minecraft.getInstance().font, label,
                x + (width - textWidth) / 2, y + 5, 0xFFF4F0F8, false);
    }
}
