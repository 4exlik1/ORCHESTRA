package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Replaces the vanilla crosshair with a small configurable visual reticle. */
public final class CustomCrosshairModule extends Module {
    public CustomCrosshairModule() {
        super(
                "Custom Crosshair",
                "Replaces the default crosshair with a configurable reticle.",
                "Visuals",
                () -> OrchestraConfig.customCrosshair,
                value -> OrchestraConfig.customCrosshair = value,
                () -> 1.0f,
                value -> { },
                () -> 1.0f,
                value -> { },
                null,
                null,
                0,
                (mc, preview) -> false,
                false
        );
        addSetting(ModuleSetting.mode(
                "Style", java.util.List.of("Classic", "Dot", "Circle"),
                () -> OrchestraConfig.crosshairStyle,
                value -> OrchestraConfig.crosshairStyle = value
        ));
        addSetting(ModuleSetting.slider(
                "Size", 3.0, 12.0,
                () -> OrchestraConfig.crosshairSize,
                value -> OrchestraConfig.crosshairSize = value
        ));
        addSetting(ModuleSetting.slider(
                "Gap", 1.0, 8.0,
                () -> OrchestraConfig.crosshairGap,
                value -> OrchestraConfig.crosshairGap = value
        ));
        addSetting(ModuleSetting.slider(
                "Thickness", 1.0, 4.0,
                () -> OrchestraConfig.crosshairThickness,
                value -> OrchestraConfig.crosshairThickness = value
        ));
    }

    public static void render(GuiGraphics graphics, Minecraft client) {
        if (!OrchestraConfig.customCrosshair || client.player == null
                || client.options.hideGui) {
            return;
        }
        int centerX = client.getWindow().getGuiScaledWidth() / 2;
        int centerY = client.getWindow().getGuiScaledHeight() / 2;
        int size = Math.round(OrchestraConfig.crosshairSize);
        int gap = Math.round(OrchestraConfig.crosshairGap);
        int thickness = Math.max(1, Math.round(OrchestraConfig.crosshairThickness));
        int color = OrchestraConfig.accentColor();
        int half = thickness / 2;
        int y1 = centerY - half;
        int y2 = y1 + thickness;
        int x1 = centerX - half;
        int x2 = x1 + thickness;

        if ("Dot".equals(OrchestraConfig.crosshairStyle)) {
            graphics.fill(x1, y1, x2, y2, color);
            return;
        }
        if ("Circle".equals(OrchestraConfig.crosshairStyle)) {
            int radius = Math.max(3, size);
            int segments = 24;
            for (int i = 0; i < segments; i++) {
                double angle = i * Math.PI * 2.0 / segments;
                int px = centerX + (int) Math.round(Math.cos(angle) * radius);
                int py = centerY + (int) Math.round(Math.sin(angle) * radius);
                graphics.fill(px - half, py - half, px - half + thickness,
                        py - half + thickness, color);
            }
            return;
        }

        // A tiny dark backing cleanly masks the vanilla sprite without covering the view.
        graphics.fill(centerX - 2, centerY - 2, centerX + 2, centerY + 2, 0x99000000);
        graphics.fill(centerX - size - gap, y1, centerX - gap, y2, color);
        graphics.fill(centerX + gap, y1, centerX + gap + size, y2, color);
        graphics.fill(x1, centerY - size - gap, x2, centerY - gap, color);
        graphics.fill(x1, centerY + gap, x2, centerY + gap + size, color);
    }
}
