package app.orchestra.client;

import app.orchestra.client.modules.CoordinatesModule;
import app.orchestra.client.modules.CpsModule;
import app.orchestra.client.modules.ArmorHudModule;
import app.orchestra.client.modules.BetterMinecraftModule;
import app.orchestra.client.modules.FpsCounterModule;
import app.orchestra.client.modules.KeystrokesModule;
import app.orchestra.client.modules.JumpCirclesModule;
import app.orchestra.client.modules.HitParticlesModule;
import app.orchestra.client.modules.CustomCrosshairModule;
import app.orchestra.client.modules.WorldTweaksModule;
import app.orchestra.client.modules.PotionHudModule;
import app.orchestra.client.modules.NoRenderModule;
import app.orchestra.client.modules.SprintStatusModule;
import app.orchestra.client.modules.TargetHudModule;
import app.orchestra.client.modules.TrailsModule;
import app.orchestra.client.modules.TargetMarkerModule;
import app.orchestra.client.modules.WatermarkModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Single registry used by ClickGUI and the HUD renderer/editor. */
public final class ModuleManager {
    public record HudElement(Module module, int x, int y, int width, int height) {
    }

    private static final List<Module> MODULES = new ArrayList<>(List.of(
            new WatermarkModule(),
            new CoordinatesModule(),
            new FpsCounterModule(),
            new SprintStatusModule(),
            new KeystrokesModule(),
            new CpsModule(),
            new ArmorHudModule(),
            new PotionHudModule(),
            new NoRenderModule(),
            new JumpCirclesModule(),
            new TrailsModule(),
            new HitParticlesModule(),
            new CustomCrosshairModule(),
            new WorldTweaksModule(),
            new BetterMinecraftModule(),
            new TargetHudModule(),
            new TargetMarkerModule()
    ));

    private ModuleManager() {
    }

    public static void loadScripts() {
        MODULES.addAll(app.orchestra.client.scripting.ScriptManager.loadModules());
    }

    public static void reloadScripts() {
        MODULES.removeIf(module -> module.name().startsWith("Script: "));
        MODULES.addAll(app.orchestra.client.scripting.ScriptManager.loadModules());
    }

    public static List<Module> modules() {
        return MODULES;
    }

    public static List<HudElement> hudElements(Minecraft client, boolean preview) {
        if (client == null) {
            return List.of();
        }

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        List<HudElement> elements = new ArrayList<>();

        for (Module module : MODULES) {
            if (!module.shouldRenderHud(client, preview)) {
                continue;
            }

            int elementWidth = module.hudWidth(client);
            int elementHeight = module.hudHeight();
            int x = clamp(
                    OrchestraConfig.hudX(module.name()),
                    0,
                    Math.max(0, screenWidth - elementWidth)
            );
            int y = clamp(
                    OrchestraConfig.hudY(module.name()),
                    0,
                    Math.max(0, screenHeight - elementHeight)
            );

            if (x != OrchestraConfig.hudX(module.name())
                    || y != OrchestraConfig.hudY(module.name())) {
                OrchestraConfig.setHudPosition(module.name(), x, y);
            }

            elements.add(new HudElement(module, x, y, elementWidth, elementHeight));
        }

        return List.copyOf(elements);
    }

    public static void moveHudElement(
            Module module,
            Minecraft client,
            int x,
            int y,
            boolean preview
    ) {
        if (module == null || client == null || !module.shouldRenderHud(client, preview)) {
            return;
        }

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        int maxX = Math.max(0, screenWidth - module.hudWidth(client));
        int maxY = Math.max(0, screenHeight - module.hudHeight());

        OrchestraConfig.setHudPosition(
                module.name(),
                clamp(x, 0, maxX),
                clamp(y, 0, maxY)
        );
    }

    public static void resetHudPositions() {
        int y = 12;
        for (Module module : MODULES) {
            OrchestraConfig.setHudPosition(module.name(), 12, y);
            y += module.hudHeight() + 5;
        }
        OrchestraConfig.save();
    }

    public static void renderHud(GuiGraphics graphics, Minecraft client, boolean preview) {
        if (client.player == null && !preview) {
            return;
        }

        int accent = OrchestraConfig.accentColor();
        for (HudElement element : hudElements(client, preview)) {
            element.module().renderHud(
                    graphics,
                    client,
                    element.x(),
                    element.y(),
                    accent,
                    preview
            );
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
