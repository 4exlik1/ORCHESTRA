package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;
import net.minecraft.client.Minecraft;
import java.util.List;

/** Standalone collection of additional client-side quality-of-life features. */
public final class BetterMinecraftModule extends Module {
    private static boolean zoomActive;
    private static int originalFov;
    private static float animatedFov;
    private static boolean zoomToggled;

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
                false,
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
        addSetting(ModuleSetting.mode(
                "Zoom Mode", List.of("Hold", "Toggle"),
                () -> OrchestraConfig.betterMinecraftZoomMode,
                value -> {
                    OrchestraConfig.betterMinecraftZoomMode = value;
                    zoomToggled = false;
                }
        ));
        addSetting(ModuleSetting.slider(
                "Zoom Strength", 2.0, 8.0,
                () -> OrchestraConfig.betterMinecraftZoomStrength,
                value -> OrchestraConfig.betterMinecraftZoomStrength = value
        ));
        addSetting(ModuleSetting.toggle(
                "ViewModel",
                () -> OrchestraConfig.betterMinecraftViewModel,
                value -> OrchestraConfig.betterMinecraftViewModel = value
        ));
        addSetting(ModuleSetting.slider(
                "ViewModel X", -1.0, 1.0,
                () -> OrchestraConfig.betterMinecraftViewModelX,
                value -> OrchestraConfig.betterMinecraftViewModelX = value
        ));
        addSetting(ModuleSetting.slider(
                "ViewModel Y", -1.0, 1.0,
                () -> OrchestraConfig.betterMinecraftViewModelY,
                value -> OrchestraConfig.betterMinecraftViewModelY = value
        ));
        addSetting(ModuleSetting.slider(
                "ViewModel Z", -1.0, 1.0,
                () -> OrchestraConfig.betterMinecraftViewModelZ,
                value -> OrchestraConfig.betterMinecraftViewModelZ = value
        ));
        addSetting(ModuleSetting.toggle(
                "Smooth Swing",
                () -> OrchestraConfig.betterMinecraftSmoothSwing,
                value -> OrchestraConfig.betterMinecraftSmoothSwing = value
        ));
        addSetting(ModuleSetting.toggle(
                "Smooth Equip Animation",
                () -> OrchestraConfig.betterMinecraftSmoothEquip,
                value -> OrchestraConfig.betterMinecraftSmoothEquip = value
        ));
        addSetting(ModuleSetting.toggle(
                "Shulker Preview",
                () -> OrchestraConfig.betterMinecraftShulkerPreview,
                value -> OrchestraConfig.betterMinecraftShulkerPreview = value
        ));
        addSetting(ModuleSetting.toggle(
                "Improved Chat",
                () -> OrchestraConfig.betterMinecraftImprovedChat,
                value -> OrchestraConfig.betterMinecraftImprovedChat = value
        ));
    }

    /** Applies a temporary FOV change while the configured zoom key is held. */
    public static void tickZoom(Minecraft client, boolean keyPressed, boolean keyDown) {
        if (keyPressed && "Toggle".equals(OrchestraConfig.betterMinecraftZoomMode)) {
            zoomToggled = !zoomToggled;
        }
        if (!OrchestraConfig.betterMinecraft || !OrchestraConfig.betterMinecraftZoom) {
            zoomToggled = false;
        }
        boolean keyRequestsZoom = "Toggle".equals(OrchestraConfig.betterMinecraftZoomMode)
                ? zoomToggled : keyDown;
        boolean shouldZoom = OrchestraConfig.betterMinecraft
                && OrchestraConfig.betterMinecraftZoom
                && keyRequestsZoom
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
            if (OrchestraConfig.betterMinecraftSmoothZoom && client.player != null) {
                animatedFov += (originalFov - animatedFov) * 0.35f;
                if (Math.abs(originalFov - animatedFov) < 0.5f) {
                    animatedFov = originalFov;
                    client.options.fov().set(originalFov);
                    zoomActive = false;
                } else {
                    client.options.fov().set(Math.round(animatedFov));
                }
            } else {
                client.options.fov().set(originalFov);
                animatedFov = originalFov;
                zoomActive = false;
            }
        }
    }
}
