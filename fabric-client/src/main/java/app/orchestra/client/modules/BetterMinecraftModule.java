package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;
import net.minecraft.client.Minecraft;

/** Standalone collection of additional client-side quality-of-life features. */
public final class BetterMinecraftModule extends Module {
    private static boolean zoomActive;
    private static int originalFov;
    private static float animatedFov;

    public BetterMinecraftModule() {
        super(
                "Better Minecraft",
                "Additional visual and interface quality-of-life options.",
                "Interface",
                () -> OrchestraConfig.betterMinecraft,
                value -> OrchestraConfig.betterMinecraft = value,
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
        addSetting(ModuleSetting.toggle(
                "Zoom",
                () -> OrchestraConfig.betterMinecraftZoom,
                value -> OrchestraConfig.betterMinecraftZoom = value
        ));
        addSetting(ModuleSetting.toggle(
                "Smooth Zoom",
                () -> OrchestraConfig.betterMinecraftSmoothZoom,
                value -> OrchestraConfig.betterMinecraftSmoothZoom = value
        ));
        addSetting(ModuleSetting.slider(
                "Zoom Strength", 2.0, 8.0,
                () -> OrchestraConfig.betterMinecraftZoomStrength,
                value -> OrchestraConfig.betterMinecraftZoomStrength = value
        ));
    }

    /** Applies a temporary FOV change while the configured zoom key is held. */
    public static void tickZoom(Minecraft client, boolean keyDown) {
        boolean shouldZoom = OrchestraConfig.betterMinecraft
                && OrchestraConfig.betterMinecraftZoom
                && keyDown
                && client.player != null;

        if (shouldZoom) {
            if (!zoomActive) {
                originalFov = client.options.fov().get();
                animatedFov = originalFov;
                zoomActive = true;
            }

            float targetFov = Math.max(
                    10.0f,
                    originalFov / OrchestraConfig.betterMinecraftZoomStrength
            );
            if (OrchestraConfig.betterMinecraftSmoothZoom) {
                animatedFov += (targetFov - animatedFov) * 0.35f;
                if (Math.abs(targetFov - animatedFov) < 0.5f) {
                    animatedFov = targetFov;
                }
                client.options.fov().set(Math.round(animatedFov));
            } else {
                animatedFov = targetFov;
                client.options.fov().set(Math.round(targetFov));
            }
        } else if (zoomActive) {
            client.options.fov().set(originalFov);
            zoomActive = false;
        }
    }
}
