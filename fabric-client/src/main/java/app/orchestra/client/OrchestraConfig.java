package app.orchestra.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;

public final class OrchestraConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = Minecraft.getInstance().gameDirectory.toPath()
            .resolve("config")
            .resolve("orchestra-client.json");

    public static boolean watermark = true;
    public static boolean coordinates = true;
    public static boolean fps = true;
    public static boolean sprintStatus = true;
    public static boolean targetHud = true;
    public static boolean targetMarker = true;
    public static boolean keystrokes = true;
    public static boolean cps = true;
    public static boolean armorHud = true;
    public static boolean potionHud = true;
    public static boolean noRender = false;
    public static boolean noFireOverlay = true;
    public static boolean noCameraShake = true;
    public static boolean noPortalOverlay = true;
    public static boolean noNauseaOverlay = true;
    public static boolean noPumpkinOverlay = true;
    public static boolean worldTweaks = false;
    public static String worldFogStyle = "Violet";
    public static boolean customCrosshair = false;
    public static float crosshairSize = 6.0f;
    public static float crosshairGap = 3.0f;
    public static float crosshairThickness = 2.0f;
    public static String crosshairStyle = "Classic";
    public static boolean hitParticles = false;
    public static float hitParticlesSize = 1.0f;
    public static float hitParticlesLifetime = 650.0f;
    public static boolean hitParticlesCriticalOnly = false;
    public static boolean trails = false;
    public static float trailsLength = 12.0f;
    public static float trailsOpacity = 0.8f;
    public static boolean jumpCircles = false;
    public static float jumpCirclesSize = 1.0f;
    public static float jumpCirclesLifetime = 700.0f;
    public static float jumpCirclesOpacity = 0.85f;
    public static boolean betterMinecraft = false;
    public static boolean betterMinecraftZoom = true;
    public static boolean betterMinecraftSmoothZoom = true;
    public static String betterMinecraftZoomMode = "Hold";
    public static float betterMinecraftZoomStrength = 4.0f;
    public static boolean betterMinecraftViewModel = false;
    public static float betterMinecraftViewModelX = 0.0f;
    public static float betterMinecraftViewModelY = 0.0f;
    public static float betterMinecraftViewModelZ = 0.0f;
    public static boolean betterMinecraftSmoothSwing = false;
    public static boolean betterMinecraftSmoothEquip = false;
    public static boolean betterMinecraftShulkerPreview = false;
    public static boolean betterMinecraftImprovedChat = false;
    public static float targetMarkerThickness = 1.5f;
    public static float targetMarkerSpeed = 1.0f;
    public static float targetMarkerOpacity = 0.9f;
    public static float targetMarkerSize = 1.5f;
    public static String targetMarkerStyle = "Double Ring";

    /** Legacy group anchor retained to migrate existing configurations. */
    public static int hudX = 12;
    public static int hudY = 12;
    public static int accent = 0;
    private static Map<String, Integer> scriptHudX = new HashMap<>();
    private static Map<String, Integer> scriptHudY = new HashMap<>();

    public static int watermarkX = 12;
    public static int watermarkY = 12;
    public static int coordinatesX = 12;
    public static int coordinatesY = 39;
    public static int fpsX = 12;
    public static int fpsY = 64;
    public static int sprintX = 12;
    public static int sprintY = 89;
    public static int targetHudX = 12;
    public static int targetHudY = 114;
    public static int keystrokesX = 12;
    public static int keystrokesY = 139;
    public static int cpsX = 12;
    public static int cpsY = 214;
    public static int armorHudX = 12;
    public static int armorHudY = 240;
    public static int potionHudX = 12;
    public static int potionHudY = 275;

    public static float watermarkScale = 1.0f;
    public static float coordinatesScale = 1.0f;
    public static float fpsScale = 1.0f;
    public static float sprintScale = 1.0f;
    public static float targetHudScale = 1.0f;
    public static float keystrokesScale = 1.0f;
    public static float cpsScale = 1.0f;
    public static float armorHudScale = 1.0f;
    public static float potionHudScale = 1.0f;

    public static float watermarkOpacity = 0.82f;
    public static float coordinatesOpacity = 0.82f;
    public static float fpsOpacity = 0.82f;
    public static float sprintOpacity = 0.82f;
    public static float targetHudOpacity = 0.82f;
    public static float keystrokesOpacity = 0.82f;
    public static float cpsOpacity = 0.82f;
    public static float armorHudOpacity = 0.82f;
    public static float potionHudOpacity = 0.82f;

    private OrchestraConfig() {
    }

    public static void load() {
        try {
            if (!Files.exists(FILE)) {
                return;
            }

            Data data = GSON.fromJson(Files.readString(FILE), Data.class);
            if (data == null) {
                return;
            }

            watermark = data.watermark;
            coordinates = data.coordinates;
            fps = data.fps;
            sprintStatus = data.sprintStatus;
            targetHud = data.targetHud;
            targetMarker = data.targetMarker;
            keystrokes = data.keystrokes;
            cps = data.cps;
            armorHud = data.armorHud;
            potionHud = data.potionHud;
            noRender = data.noRender;
            noFireOverlay = data.noFireOverlay;
            noCameraShake = data.noCameraShake;
            noPortalOverlay = data.noPortalOverlay;
            noNauseaOverlay = data.noNauseaOverlay;
            noPumpkinOverlay = data.noPumpkinOverlay;
            worldTweaks = data.worldTweaks;
            worldFogStyle = fogStyle(data.worldFogStyle);
            customCrosshair = data.customCrosshair;
            crosshairSize = bounded(data.crosshairSize, 3.0f, 12.0f, 6.0f);
            crosshairGap = bounded(data.crosshairGap, 1.0f, 8.0f, 3.0f);
            crosshairThickness = bounded(data.crosshairThickness, 1.0f, 4.0f, 2.0f);
            crosshairStyle = crosshairStyle(data.crosshairStyle);
            hitParticles = data.hitParticles;
            hitParticlesSize = bounded(data.hitParticlesSize, 0.5f, 2.5f, 1.0f);
            hitParticlesLifetime = bounded(data.hitParticlesLifetime, 250.0f, 1500.0f, 650.0f);
            hitParticlesCriticalOnly = data.hitParticlesCriticalOnly;
            trails = data.trails;
            trailsLength = bounded(data.trailsLength, 4.0f, 20.0f, 12.0f);
            trailsOpacity = opacity(data.trailsOpacity);
            jumpCircles = data.jumpCircles;
            jumpCirclesSize = bounded(data.jumpCirclesSize, 0.5f, 2.0f, 1.0f);
            jumpCirclesLifetime = bounded(data.jumpCirclesLifetime, 300.0f, 1500.0f, 700.0f);
            jumpCirclesOpacity = opacity(data.jumpCirclesOpacity);
            betterMinecraft = data.betterMinecraft;
            betterMinecraftZoom = data.betterMinecraftZoom;
            betterMinecraftSmoothZoom = data.betterMinecraftSmoothZoom;
            betterMinecraftZoomMode = zoomMode(data.betterMinecraftZoomMode);
            betterMinecraftZoomStrength = zoomStrength(data.betterMinecraftZoomStrength);
            betterMinecraftViewModel = data.betterMinecraftViewModel;
            betterMinecraftViewModelX = viewModelOffset(data.betterMinecraftViewModelX);
            betterMinecraftViewModelY = viewModelOffset(data.betterMinecraftViewModelY);
            betterMinecraftViewModelZ = viewModelOffset(data.betterMinecraftViewModelZ);
            betterMinecraftSmoothSwing = data.betterMinecraftSmoothSwing;
            betterMinecraftSmoothEquip = data.betterMinecraftSmoothEquip;
            betterMinecraftShulkerPreview = data.betterMinecraftShulkerPreview;
            betterMinecraftImprovedChat = data.betterMinecraftImprovedChat;
            targetMarkerThickness = thickness(data.targetMarkerThickness);
            targetMarkerSpeed = speed(data.targetMarkerSpeed);
            targetMarkerOpacity = opacity(data.targetMarkerOpacity);
            targetMarkerSize = markerSize(data.targetMarkerSize);
            targetMarkerStyle = markerStyle(data.targetMarkerStyle);
            hudX = clamp(data.hudX, 0, 5000);
            hudY = clamp(data.hudY, 0, 5000);
            accent = clamp(data.accent, 0, 2);
            scriptHudX = positionMap(data.scriptHudX);
            scriptHudY = positionMap(data.scriptHudY);

            watermarkScale = scale(data.watermarkScale);
            coordinatesScale = scale(data.coordinatesScale);
            fpsScale = scale(data.fpsScale);
            sprintScale = scale(data.sprintScale);
            targetHudScale = scale(data.targetHudScale);
            keystrokesScale = scale(data.keystrokesScale);
            cpsScale = scale(data.cpsScale);
            armorHudScale = scale(data.armorHudScale);
            potionHudScale = scale(data.potionHudScale);

            watermarkOpacity = opacity(data.watermarkOpacity);
            coordinatesOpacity = opacity(data.coordinatesOpacity);
            fpsOpacity = opacity(data.fpsOpacity);
            sprintOpacity = opacity(data.sprintOpacity);
            targetHudOpacity = opacity(data.targetHudOpacity);
            keystrokesOpacity = opacity(data.keystrokesOpacity);
            cpsOpacity = opacity(data.cpsOpacity);
            armorHudOpacity = opacity(data.armorHudOpacity);
            potionHudOpacity = opacity(data.potionHudOpacity);

            // Migrate the old shared, vertically stacked HUD position.
            int migratedCoordinatesY = hudY + Math.round(22 * watermarkScale) + 5;
            int migratedFpsY = migratedCoordinatesY + Math.round(20 * coordinatesScale) + 5;
            int migratedSprintY = migratedFpsY + Math.round(20 * fpsScale) + 5;

            watermarkX = position(data.watermarkX, hudX);
            watermarkY = position(data.watermarkY, hudY);
            coordinatesX = position(data.coordinatesX, hudX);
            coordinatesY = position(data.coordinatesY, migratedCoordinatesY);
            fpsX = position(data.fpsX, hudX);
            fpsY = position(data.fpsY, migratedFpsY);
            sprintX = position(data.sprintX, hudX);
            sprintY = position(data.sprintY, migratedSprintY);
            targetHudX = position(data.targetHudX, 12);
            targetHudY = position(data.targetHudY, 114);
            keystrokesX = position(data.keystrokesX, 12);
            keystrokesY = position(data.keystrokesY, 139);
            cpsX = position(data.cpsX, 12);
            cpsY = position(data.cpsY, 214);
            armorHudX = position(data.armorHudX, 12);
            armorHudY = position(data.armorHudY, 240);
            potionHudX = position(data.potionHudX, 12);
            potionHudY = position(data.potionHudY, 275);
        } catch (Exception ignored) {
        }
    }

    public static int hudX(String moduleName) {
        return switch (moduleName) {
            case "Watermark" -> watermarkX;
            case "Coordinates" -> coordinatesX;
            case "FPS Counter" -> fpsX;
            case "Sprint Status" -> sprintX;
            case "Target HUD" -> targetHudX;
            case "Keystrokes" -> keystrokesX;
            case "CPS" -> cpsX;
            case "Armor HUD" -> armorHudX;
            case "Potion HUD" -> potionHudX;
            default -> scriptHudX.getOrDefault(moduleName, 12);
        };
    }

    public static int hudY(String moduleName) {
        return switch (moduleName) {
            case "Watermark" -> watermarkY;
            case "Coordinates" -> coordinatesY;
            case "FPS Counter" -> fpsY;
            case "Sprint Status" -> sprintY;
            case "Target HUD" -> targetHudY;
            case "Keystrokes" -> keystrokesY;
            case "CPS" -> cpsY;
            case "Armor HUD" -> armorHudY;
            case "Potion HUD" -> potionHudY;
            default -> scriptHudY.getOrDefault(moduleName, 12);
        };
    }

    public static void setHudPosition(String moduleName, int x, int y) {
        switch (moduleName) {
            case "Watermark" -> {
                watermarkX = x;
                watermarkY = y;
            }
            case "Coordinates" -> {
                coordinatesX = x;
                coordinatesY = y;
            }
            case "FPS Counter" -> {
                fpsX = x;
                fpsY = y;
            }
            case "Sprint Status" -> {
                sprintX = x;
                sprintY = y;
            }
            case "Target HUD" -> {
                targetHudX = x;
                targetHudY = y;
            }
            case "Keystrokes" -> {
                keystrokesX = x;
                keystrokesY = y;
            }
            case "CPS" -> {
                cpsX = x;
                cpsY = y;
            }
            case "Armor HUD" -> {
                armorHudX = x;
                armorHudY = y;
            }
            case "Potion HUD" -> {
                potionHudX = x;
                potionHudY = y;
            }
            default -> {
                scriptHudX.put(moduleName, clamp(x, 0, 5000));
                scriptHudY.put(moduleName, clamp(y, 0, 5000));
            }
        }
    }

    private static Map<String, Integer> positionMap(Map<String, Integer> values) {
        Map<String, Integer> result = new HashMap<>();
        if (values != null) {
            values.forEach((key, value) -> {
                if (key != null && key.length() <= 80 && value != null) {
                    result.put(key, clamp(value, 0, 5000));
                }
            });
        }
        return result;
    }

    private static int position(Integer value, int fallback) {
        return clamp(value == null ? fallback : value, 0, 5000);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float scale(float value) {
        return Float.isFinite(value) ? Math.max(0.5f, Math.min(2.0f, value)) : 1.0f;
    }

    private static float thickness(float value) {
        return Float.isFinite(value) ? Math.max(0.5f, Math.min(3.0f, value)) : 1.5f;
    }

    private static float markerSize(float value) {
        return Float.isFinite(value) ? Math.max(0.75f, Math.min(2.5f, value)) : 1.5f;
    }

    private static String markerStyle(String value) {
        return "Ring".equals(value) || "Star".equals(value) || "Double Ring".equals(value)
                ? value : "Double Ring";
    }

    private static float speed(float value) {
        return Float.isFinite(value) ? Math.max(0.25f, Math.min(2.5f, value)) : 1.0f;
    }

    private static String fogStyle(String value) {
        return "Blue".equals(value) || "Rose".equals(value) || "Mint".equals(value)
                ? value : "Violet";
    }

    private static String crosshairStyle(String value) {
        return "Dot".equals(value) || "Circle".equals(value) ? value : "Classic";
    }

    private static float bounded(float value, float min, float max, float fallback) {
        return Float.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
    }

    private static float zoomStrength(float value) {
        return Float.isFinite(value) ? Math.max(2.0f, Math.min(8.0f, value)) : 4.0f;
    }

    private static String zoomMode(String value) {
        return "Toggle".equals(value) ? "Toggle" : "Hold";
    }

    private static float viewModelOffset(float value) {
        return Float.isFinite(value) ? Math.max(-1.0f, Math.min(1.0f, value)) : 0.0f;
    }

    private static float opacity(float value) {
        return Float.isFinite(value) ? Math.max(0.1f, Math.min(1.0f, value)) : 0.82f;
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(new Data(true)));
        } catch (IOException ignored) {
        }
    }

    public static int accentColor() {
        return switch (accent) {
            case 1 -> 0xFFB36BFF;
            case 2 -> 0xFFE06BFF;
            default -> 0xFF9B68FF;
        };
    }

    private static final class Data {
        boolean watermark = OrchestraConfig.watermark;
        boolean coordinates = OrchestraConfig.coordinates;
        boolean fps = OrchestraConfig.fps;
        boolean sprintStatus = OrchestraConfig.sprintStatus;
        boolean targetHud = OrchestraConfig.targetHud;
        boolean targetMarker = OrchestraConfig.targetMarker;
        boolean keystrokes = OrchestraConfig.keystrokes;
        boolean cps = OrchestraConfig.cps;
        boolean armorHud = OrchestraConfig.armorHud;
        boolean potionHud = OrchestraConfig.potionHud;
        boolean noRender = OrchestraConfig.noRender;
        boolean noFireOverlay = OrchestraConfig.noFireOverlay;
        boolean noCameraShake = OrchestraConfig.noCameraShake;
        boolean noPortalOverlay = OrchestraConfig.noPortalOverlay;
        boolean noNauseaOverlay = OrchestraConfig.noNauseaOverlay;
        boolean noPumpkinOverlay = OrchestraConfig.noPumpkinOverlay;
        boolean worldTweaks = OrchestraConfig.worldTweaks;
        String worldFogStyle = OrchestraConfig.worldFogStyle;
        boolean customCrosshair = OrchestraConfig.customCrosshair;
        float crosshairSize = OrchestraConfig.crosshairSize;
        float crosshairGap = OrchestraConfig.crosshairGap;
        float crosshairThickness = OrchestraConfig.crosshairThickness;
        String crosshairStyle = OrchestraConfig.crosshairStyle;
        boolean hitParticles = OrchestraConfig.hitParticles;
        float hitParticlesSize = OrchestraConfig.hitParticlesSize;
        float hitParticlesLifetime = OrchestraConfig.hitParticlesLifetime;
        boolean hitParticlesCriticalOnly = OrchestraConfig.hitParticlesCriticalOnly;
        boolean trails = OrchestraConfig.trails;
        float trailsLength = OrchestraConfig.trailsLength;
        float trailsOpacity = OrchestraConfig.trailsOpacity;
        boolean jumpCircles = OrchestraConfig.jumpCircles;
        float jumpCirclesSize = OrchestraConfig.jumpCirclesSize;
        float jumpCirclesLifetime = OrchestraConfig.jumpCirclesLifetime;
        float jumpCirclesOpacity = OrchestraConfig.jumpCirclesOpacity;
        boolean betterMinecraft = OrchestraConfig.betterMinecraft;
        boolean betterMinecraftZoom = OrchestraConfig.betterMinecraftZoom;
        boolean betterMinecraftSmoothZoom = OrchestraConfig.betterMinecraftSmoothZoom;
        String betterMinecraftZoomMode = OrchestraConfig.betterMinecraftZoomMode;
        float betterMinecraftZoomStrength = OrchestraConfig.betterMinecraftZoomStrength;
        boolean betterMinecraftViewModel = OrchestraConfig.betterMinecraftViewModel;
        float betterMinecraftViewModelX = OrchestraConfig.betterMinecraftViewModelX;
        float betterMinecraftViewModelY = OrchestraConfig.betterMinecraftViewModelY;
        float betterMinecraftViewModelZ = OrchestraConfig.betterMinecraftViewModelZ;
        boolean betterMinecraftSmoothSwing = OrchestraConfig.betterMinecraftSmoothSwing;
        boolean betterMinecraftSmoothEquip = OrchestraConfig.betterMinecraftSmoothEquip;
        boolean betterMinecraftShulkerPreview = OrchestraConfig.betterMinecraftShulkerPreview;
        boolean betterMinecraftImprovedChat = OrchestraConfig.betterMinecraftImprovedChat;
        float targetMarkerThickness = OrchestraConfig.targetMarkerThickness;
        float targetMarkerSpeed = OrchestraConfig.targetMarkerSpeed;
        float targetMarkerOpacity = OrchestraConfig.targetMarkerOpacity;
        float targetMarkerSize = OrchestraConfig.targetMarkerSize;
        String targetMarkerStyle = OrchestraConfig.targetMarkerStyle;

        int hudX = OrchestraConfig.hudX;
        int hudY = OrchestraConfig.hudY;
        int accent = OrchestraConfig.accent;
        Map<String, Integer> scriptHudX = new HashMap<>();
        Map<String, Integer> scriptHudY = new HashMap<>();

        // Null during deserialization means the file predates independent HUD positions.
        Integer watermarkX;
        Integer watermarkY;
        Integer coordinatesX;
        Integer coordinatesY;
        Integer fpsX;
        Integer fpsY;
        Integer sprintX;
        Integer sprintY;
        Integer targetHudX;
        Integer targetHudY;
        Integer keystrokesX;
        Integer keystrokesY;
        Integer cpsX;
        Integer cpsY;
        Integer armorHudX;
        Integer armorHudY;
        Integer potionHudX;
        Integer potionHudY;

        float watermarkScale = OrchestraConfig.watermarkScale;
        float coordinatesScale = OrchestraConfig.coordinatesScale;
        float fpsScale = OrchestraConfig.fpsScale;
        float sprintScale = OrchestraConfig.sprintScale;
        float targetHudScale = OrchestraConfig.targetHudScale;
        float keystrokesScale = OrchestraConfig.keystrokesScale;
        float cpsScale = OrchestraConfig.cpsScale;
        float armorHudScale = OrchestraConfig.armorHudScale;
        float potionHudScale = OrchestraConfig.potionHudScale;

        float watermarkOpacity = OrchestraConfig.watermarkOpacity;
        float coordinatesOpacity = OrchestraConfig.coordinatesOpacity;
        float fpsOpacity = OrchestraConfig.fpsOpacity;
        float sprintOpacity = OrchestraConfig.sprintOpacity;
        float targetHudOpacity = OrchestraConfig.targetHudOpacity;
        float keystrokesOpacity = OrchestraConfig.keystrokesOpacity;
        float cpsOpacity = OrchestraConfig.cpsOpacity;
        float armorHudOpacity = OrchestraConfig.armorHudOpacity;
        float potionHudOpacity = OrchestraConfig.potionHudOpacity;

        Data() {
        }

        Data(boolean snapshot) {
            watermarkX = OrchestraConfig.watermarkX;
            watermarkY = OrchestraConfig.watermarkY;
            coordinatesX = OrchestraConfig.coordinatesX;
            coordinatesY = OrchestraConfig.coordinatesY;
            fpsX = OrchestraConfig.fpsX;
            fpsY = OrchestraConfig.fpsY;
            sprintX = OrchestraConfig.sprintX;
            sprintY = OrchestraConfig.sprintY;
            targetHudX = OrchestraConfig.targetHudX;
            targetHudY = OrchestraConfig.targetHudY;
            keystrokesX = OrchestraConfig.keystrokesX;
            keystrokesY = OrchestraConfig.keystrokesY;
            cpsX = OrchestraConfig.cpsX;
            cpsY = OrchestraConfig.cpsY;
            armorHudX = OrchestraConfig.armorHudX;
            armorHudY = OrchestraConfig.armorHudY;
            potionHudX = OrchestraConfig.potionHudX;
            potionHudY = OrchestraConfig.potionHudY;
            scriptHudX = new HashMap<>(OrchestraConfig.scriptHudX);
            scriptHudY = new HashMap<>(OrchestraConfig.scriptHudY);
        }
    }
}
