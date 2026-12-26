package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

import java.util.List;

/**
 * Cosmetic crosshair marker for a visible, non-player mob directly attacked
 * by the local player. It never tracks players or entities through walls.
 */
public final class TargetMarkerModule extends Module {
    private static Mob target;
    private static long lastHitNanos;
    private static long lastFrameNanos;
    private static float fade;

    public TargetMarkerModule() {
        super(
                "Target Marker",
                "Shows a small crosshair marker for the visible mob you last attacked.",
                "Interface",
                () -> OrchestraConfig.targetMarker,
                value -> OrchestraConfig.targetMarker = value,
                () -> 1.0f,
                value -> { },
                () -> OrchestraConfig.targetMarkerOpacity,
                value -> OrchestraConfig.targetMarkerOpacity = value,
                null,
                null,
                0,
                (mc, preview) -> false,
                false
        );
        addSetting(ModuleSetting.slider(
                "Thickness", 0.5, 3.0,
                () -> OrchestraConfig.targetMarkerThickness,
                value -> OrchestraConfig.targetMarkerThickness = value
        ));
        addSetting(ModuleSetting.slider(
                "Speed", 0.25, 2.5,
                () -> OrchestraConfig.targetMarkerSpeed,
                value -> OrchestraConfig.targetMarkerSpeed = value
        ));
        addSetting(ModuleSetting.slider(
                "Opacity", 0.1, 1.0,
                () -> OrchestraConfig.targetMarkerOpacity,
                value -> OrchestraConfig.targetMarkerOpacity = value
        ));
        addSetting(ModuleSetting.slider(
                "Size", 0.75, 2.5,
                () -> OrchestraConfig.targetMarkerSize,
                value -> OrchestraConfig.targetMarkerSize = value
        ));
        addSetting(ModuleSetting.mode(
                "Style", List.of("Ring", "Double Ring", "Star"),
                () -> OrchestraConfig.targetMarkerStyle,
                value -> OrchestraConfig.targetMarkerStyle = value
        ));
    }

    public static void onAttack(net.minecraft.world.entity.Entity entity) {
        if (entity instanceof Mob mob) {
            target = mob;
            lastHitNanos = System.nanoTime();
            lastFrameNanos = lastHitNanos;
            fade = Math.max(fade, 0.01f);
        }
    }

    /** Draws a purely cosmetic indicator at the crosshair; no world overlay or player tracking. */
    public static void renderHud(GuiGraphics graphics, Minecraft client) {
        long now = System.nanoTime();
        long elapsed = Math.max(1L, Math.min(100_000_000L, now - lastFrameNanos));
        lastFrameNanos = now;

        boolean valid = OrchestraConfig.targetMarker
                && client.player != null
                && target != null
                && target.isAlive()
                && !target.isInvisible()
                && target.level() == client.player.level()
                && now - lastHitNanos <= 3_000_000_000L
                && client.player.distanceToSqr(target) <= 64.0
                && client.player.hasLineOfSight(target);

        float speed = Mth.clamp(OrchestraConfig.targetMarkerSpeed, 0.25f, 2.5f);
        float step = elapsed / 220_000_000.0f * speed;
        fade = valid ? Math.min(1.0f, fade + step) : Math.max(0.0f, fade - step);
        if (!valid && fade <= 0.001f) {
            target = null;
            return;
        }

        int alpha = Mth.clamp(Math.round(255.0f
                * Mth.clamp(OrchestraConfig.targetMarkerOpacity, 0.1f, 1.0f)
                * fade), 0, 255);
        if (alpha == 0) return;

        int centerX = graphics.guiWidth() / 2;
        int centerY = graphics.guiHeight() / 2;
        float size = Mth.clamp(OrchestraConfig.targetMarkerSize, 0.75f, 2.5f);
        int radius = Math.round(8.0f * size);
        int thickness = Mth.clamp(Math.round(OrchestraConfig.targetMarkerThickness), 1, 3);
        int color = (alpha << 24) | 0x00C9A7FF;

        drawRing(graphics, centerX, centerY, radius, thickness, color);
        if ("Double Ring".equals(OrchestraConfig.targetMarkerStyle)) {
            drawRing(graphics, centerX, centerY, Math.max(3, radius - 4), thickness, color);
        } else if ("Star".equals(OrchestraConfig.targetMarkerStyle)) {
            drawRing(graphics, centerX, centerY, radius + 3, thickness, color);
            graphics.fill(centerX - 1, centerY - 1, centerX + 2, centerY + 2, color);
        }
    }

    private static void drawRing(
            GuiGraphics graphics, int centerX, int centerY,
            int radius, int thickness, int color
    ) {
        // Eight short segments form a lightweight, antialias-free ring.
        int inner = Math.max(1, radius - thickness);
        int outer = radius + thickness;
        int[][] points = {
                {0, -radius}, {radius, 0}, {0, radius}, {-radius, 0},
                {radius * 7 / 10, -radius * 7 / 10},
                {radius * 7 / 10, radius * 7 / 10},
                {-radius * 7 / 10, radius * 7 / 10},
                {-radius * 7 / 10, -radius * 7 / 10}
        };
        for (int i = 0; i < points.length; i++) {
            int x = centerX + points[i][0];
            int y = centerY + points[i][1];
            int half = Math.max(1, (outer - inner) / 2);
            graphics.fill(x - half, y - half, x + half + 1, y + half + 1, color);
        }
    }
}
