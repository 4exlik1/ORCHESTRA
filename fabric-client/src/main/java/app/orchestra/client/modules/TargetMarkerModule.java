package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/** Depth-tested marker for the last living player or mob directly attacked by the local player. */
public final class TargetMarkerModule extends Module {
    private static LivingEntity target;
    private static long lastHitNanos;
    private static long lastFrameNanos;
    private static float fade;

    public TargetMarkerModule() {
        super(
                "Target Marker",
                "Marks only the last player or mob you directly attacked.",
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
                "Style", java.util.List.of("Ring", "Double Ring", "Star"),
                () -> OrchestraConfig.targetMarkerStyle,
                value -> OrchestraConfig.targetMarkerStyle = value
        ));
    }

    public static void onAttack(Entity entity) {
        if (entity instanceof Player || entity instanceof Mob) {
            if (entity instanceof LivingEntity living) {
                target = living;
                lastHitNanos = System.nanoTime();
                lastFrameNanos = lastHitNanos;
                fade = Math.max(fade, 0.01f);
            }
        }
    }

    public static void renderWorld(WorldRenderContext context) {
        // Rendering is temporarily disabled while migrating to the 1.21.11 world render pipeline.
    }

    private static boolean isValid(Minecraft client, long now) {
        if (target == null || client.player == null || now - lastHitNanos > 3_000_000_000L) {
            return false;
        }
        if (target.level() != client.player.level() || !target.isAlive() || target.isInvisible()) {
            return false;
        }
        return client.player.distanceToSqr(target) <= 64.0
                && client.player.hasLineOfSight(target);
    }

    private static void drawStar(
            VertexConsumer lines, PoseStack.Pose pose, float radius, float y,
            int red, int green, int blue, int alpha
    ) {
        for (int i = 0; i < 8; i++) {
            double a0 = i * Math.PI / 4.0;
            double a1 = (i + 1) * Math.PI / 4.0;
            float r0 = (i % 2 == 0) ? radius : radius * 0.48f;
            float r1 = ((i + 1) % 2 == 0) ? radius : radius * 0.48f;
            drawSegment(lines, pose,
                    (float) Math.cos(a0) * r0, y, (float) Math.sin(a0) * r0,
                    (float) Math.cos(a1) * r1, y, (float) Math.sin(a1) * r1,
                    red, green, blue, alpha);
        }
    }

    private static void drawRing(
            VertexConsumer lines,
            PoseStack.Pose pose,
            float radius,
            float y,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        int segments = 64;
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segments);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
            drawSegment(lines, pose,
                    (float) Math.cos(a0) * radius, y, (float) Math.sin(a0) * radius,
                    (float) Math.cos(a1) * radius, y, (float) Math.sin(a1) * radius,
                    red, green, blue, alpha);
        }
    }

    private static void drawSegment(
            VertexConsumer lines,
            PoseStack.Pose pose,
            float x0,
            float y0,
            float z0,
            float x1,
            float y1,
            float z1,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        lines.addVertex(pose, x0, y0, z0)
                .setColor(red, green, blue, alpha)
                .setNormal(pose, 0.0f, 1.0f, 0.0f);
        lines.addVertex(pose, x1, y1, z1)
                .setColor(red, green, blue, alpha)
                .setNormal(pose, 0.0f, 1.0f, 0.0f);
    }
}
