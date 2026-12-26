package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;

/** Cosmetic fog tint presets; fog distance and world visibility are unchanged. */
public final class WorldTweaksModule extends Module {
    public WorldTweaksModule() {
        super(
                "World Tweaks",
                "Changes only the fog tint. Fog distance and gameplay visibility stay unchanged.",
                "Visuals",
                () -> OrchestraConfig.worldTweaks,
                value -> OrchestraConfig.worldTweaks = value,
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
        addSetting(ModuleSetting.mode(
                "Fog Color", java.util.List.of("Violet", "Blue", "Rose", "Mint"),
                () -> OrchestraConfig.worldFogStyle,
                value -> OrchestraConfig.worldFogStyle = value
        ));
    }
}
