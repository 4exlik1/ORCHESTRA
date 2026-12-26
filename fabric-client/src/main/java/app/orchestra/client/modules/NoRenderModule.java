package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;

/** Client-side visual cleanup options. */
public final class NoRenderModule extends Module {
    public NoRenderModule() {
        super(
                "No Render",
                "Hides selected screen overlays and camera shake without changing gameplay.",
                "Interface",
                () -> OrchestraConfig.noRender,
                value -> OrchestraConfig.noRender = value,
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
                "Fire Overlay",
                () -> OrchestraConfig.noFireOverlay,
                value -> OrchestraConfig.noFireOverlay = value
        ));
        addSetting(ModuleSetting.toggle(
                "Camera Shake",
                () -> OrchestraConfig.noCameraShake,
                value -> OrchestraConfig.noCameraShake = value
        ));
        addSetting(ModuleSetting.toggle(
                "Portal Overlay",
                () -> OrchestraConfig.noPortalOverlay,
                value -> OrchestraConfig.noPortalOverlay = value
        ));
        addSetting(ModuleSetting.toggle(
                "Nausea Overlay",
                () -> OrchestraConfig.noNauseaOverlay,
                value -> OrchestraConfig.noNauseaOverlay = value
        ));
        addSetting(ModuleSetting.toggle(
                "Pumpkin Overlay",
                () -> OrchestraConfig.noPumpkinOverlay,
                value -> OrchestraConfig.noPumpkinOverlay = value
        ));
    }
}
