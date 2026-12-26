package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;
import net.minecraft.client.Minecraft;
import java.util.List;

/** Standalone collection of additional client-side quality-of-life features. */
public final class BetterMinecraftModule extends Module {
    private static boolean zoomActive;
    private static float animatedZoom = 1.0f;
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

    /** Updates zoom animation state; the actual FOV is modified by ZoomFovMixin. */
    public static void tickZoom(Minecraft client, boolean keyPressed, boolean keyDown) {
        if (keyPressed && "Toggle".equals(OrchestraConfig.betterMinecraftZoomMode)) {
            zoomToggled = !zoomToggled;
        }
        if (!OrchestraConfig.betterMinecraft || !OrchestraConfig.betterMinecraftZoom
                || client.player == null) {
            zoomToggled = false;
        }
        boolean keyRequestsZoom = "Toggle".equals(OrchestraConfig.betterMinecraftZoomMode)
                ? zoomToggled : keyDown;
        boolean shouldZoom = OrchestraConfig.betterMinecraft
                && OrchestraConfig.betterMinecraftZoom
                && keyRequestsZoom
                && client.player != null;
        float target = shouldZoom
                ? 1.0f / Math.max(2.0f, Math.min(8.0f, OrchestraConfig.betterMinecraftZoomStrength))
                : 1.0f;
        if (OrchestraConfig.betterMinecraftSmoothZoom) {
            animatedZoom += (target - animatedZoom) * 0.35f;
            if (Math.abs(target - animatedZoom) < 0.0025f) {
                animatedZoom = target;
            }
        } else {
            animatedZoom = target;
        }
    }

    public static float zoomMultiplier() {
        return OrchestraConfig.betterMinecraft && OrchestraConfig.betterMinecraftZoom
                ? Math.max(0.125f, Math.min(1.0f, animatedZoom))
                : 1.0f;
    }

}
