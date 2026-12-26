package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.OrchestraClient;
import app.orchestra.client.OrchestraConfig;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Counts local left and right mouse presses over a rolling one-second window. */
public final class CpsModule extends Module {
    private static final long WINDOW_MILLIS = 1000L;
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static boolean wasLeftDown;
    private static boolean wasRightDown;

    public CpsModule() {
        super(
                "CPS",
                "Displays recent left and right mouse clicks per second.",
                "Interface",
                () -> OrchestraConfig.cps,
                value -> OrchestraConfig.cps = value,
                () -> OrchestraConfig.cpsScale,
                value -> OrchestraConfig.cpsScale = value,
                () -> OrchestraConfig.cpsOpacity,
                value -> OrchestraConfig.cpsOpacity = value,
                CpsModule::render,
                mc -> mc.font.width("LMB  20   RMB  20") + 16,
                20,
                (mc, preview) -> mc.player != null || preview
        );
    }

    public static void tick(Minecraft client) {
        if (!OrchestraConfig.cps) {
            LEFT_CLICKS.clear();
            RIGHT_CLICKS.clear();
            wasLeftDown = false;
            wasRightDown = false;
            return;
        }

        long window = client.getWindow().getWindow();
        boolean leftDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT)
                == GLFW.GLFW_PRESS;
        boolean rightDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT)
                == GLFW.GLFW_PRESS;

        if (client.player == null || client.screen != null || !client.isWindowActive()) {
            wasLeftDown = leftDown;
            wasRightDown = rightDown;
            return;
        }

        long now = System.currentTimeMillis();
        if (leftDown && !wasLeftDown) {
            LEFT_CLICKS.addLast(now);
        }
        if (rightDown && !wasRightDown) {
            RIGHT_CLICKS.addLast(now);
        }
        wasLeftDown = leftDown;
        wasRightDown = rightDown;

        trim(LEFT_CLICKS, now);
        trim(RIGHT_CLICKS, now);
    }

    private static void trim(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() >= WINDOW_MILLIS) {
            clicks.removeFirst();
        }
    }

    private static void render(
            net.minecraft.client.gui.GuiGraphics graphics,
            Minecraft client,
            int x,
            int y,
            int accent,
            boolean preview
    ) {
        int left = preview ? 0 : LEFT_CLICKS.size();
        int right = preview ? 0 : RIGHT_CLICKS.size();
        String text = "LMB  " + left + "   RMB  " + right;
        int width = client.font.width(text) + 16;
        OrchestraClient.panel(graphics, x, y, width, 20, accent, OrchestraConfig.cpsOpacity);
        graphics.drawString(client.font, text, x + 8, y + 6, 0xFFE9E2F2, false);
    }
}
