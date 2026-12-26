package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
//? if >=1.21.11 {
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
//?} else {
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
//?}
import net.minecraft.client.Minecraft;
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
import net.minecraft.client.renderer.RenderType;
//?}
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
        Minecraft client = Minecraft.getInstance();
        if (!OrchestraConfig.targetMarker || client.player == null || client.level == null) {
            fade = 0.0f;
            target = null;
            return;
        }

        if (target != null && target.isInvisible()) {
            target = null;
            fade = 0.0f;
            lastFrameNanos = 0L;
            return;
        }

        PoseStack matrices = context.matrixStack();
        if (matrices == null || context.consumers() == null) {
            return;
        }

        long now = System.nanoTime();
        long elapsed = lastFrameNanos == 0L
                ? 0L
                : Math.max(0L, Math.min(100_000_000L, now - lastFrameNanos));
        lastFrameNanos = now;

        boolean valid = isValid(client, now);
        float fadeStep = elapsed / 200_000_000.0f;
        fade = valid
                ? Math.min(1.0f, fade + fadeStep)
                : Math.max(0.0f, fade - fadeStep);

        if (fade <= 0.001f || target == null) {
            if (!valid) {
                target = null;
            }
            return;
        }

        float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
        double x = Mth.lerp(partialTick, target.xo, target.getX());
        double y = Mth.lerp(partialTick, target.yo, target.getY());
        double z = Mth.lerp(partialTick, target.zo, target.getZ());
        Vec3 camera = context.camera().getPosition();

        float speed = OrchestraConfig.targetMarkerSpeed;
        double period = 2_000_000_000.0 / Math.max(0.25f, speed);
        double phase = (now % (long) period) / period * Math.PI * 2.0;
        float bob = (float) Math.sin(phase) * 0.22f;
        float radius = Math.max(0.30f, target.getBbWidth() * 0.5f + 0.12f) * OrchestraConfig.targetMarkerSize;
        float baseY = (float) (y - camera.y) + 0.10f;
        float alpha = Mth.clamp(fade * OrchestraConfig.targetMarkerOpacity, 0.0f, 1.0f);
        int color = OrchestraConfig.accentColor();
        int red = (color >> 16) & 255;
        int green = (color >> 8) & 255;
        int blue = color & 255;

        matrices.pushPose();
        try {
            matrices.translate(x - camera.x, 0.0, z - camera.z);
            PoseStack.Pose pose = matrices.last();
            VertexConsumer lines = context.consumers().getBuffer(RenderType.lines());

            // The vanilla line render type keeps depth testing enabled, so blocks occlude the marker.
            int layers = Math.max(1, Math.min(3, (int) Math.ceil(OrchestraConfig.targetMarkerThickness)));
            if ("Star".equals(OrchestraConfig.targetMarkerStyle)) {
                drawStar(lines, pose, radius * 1.12f, baseY + bob + 0.025f,
                        red, green, blue, Math.round(alpha * 255.0f));
            } else if ("Double Ring".equals(OrchestraConfig.targetMarkerStyle)) {
                drawRing(lines, pose, radius * 1.24f, baseY + bob + 0.035f,
                        red, green, blue, Math.round(alpha * 190.0f));
            }
            for (int layer = 0; layer < layers; layer++) {
                float offset = (layer - (layers - 1) * 0.5f) * 0.012f;
                float ringRadius = radius + offset;
                drawRing(lines, pose, ringRadius, baseY + bob, red, green, blue,
                        Math.round(alpha * 255.0f));
            }

            // A fading helical trail follows the ring's previous vertical positions.
            int trailSegments = 36;
            for (int i = 0; i < trailSegments; i++) {
                float a0 = (float) (i * Math.PI * 2.0 / trailSegments);
                float a1 = (float) ((i + 1) * Math.PI * 2.0 / trailSegments);
                float age = (float) i / trailSegments;
                double oldPhase = phase - age * Math.PI * 1.35;
                float y0 = baseY + (float) Math.sin(oldPhase) * 0.16f;
                float y1 = baseY + (float) Math.sin(oldPhase - Math.PI * 2.0 / trailSegments) * 0.16f;
                int trailAlpha = Math.round(alpha * (1.0f - age) * 125.0f);
                drawSegment(lines, pose,
                        (float) Math.cos(a0) * radius, y0, (float) Math.sin(a0) * radius,
                        (float) Math.cos(a1) * radius, y1, (float) Math.sin(a1) * radius,
                        red, green, blue, trailAlpha);
            }
        } finally {
            matrices.popPose();
        }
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
