package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Cosmetic expanding ring emitted only when the local player jumps. */
public final class JumpCirclesModule extends Module {
    private record Effect(double x, double y, double z, long createdAt) {
    }

    private static final List<Effect> EFFECTS = new ArrayList<>();
    private static Player trackedPlayer;
    private static boolean wasOnGround;

    public JumpCirclesModule() {
        super(
                "Jump Circles",
                "Shows a fading ring at your own position when you jump.",
                "Visuals",
                () -> OrchestraConfig.jumpCircles,
                value -> OrchestraConfig.jumpCircles = value,
                () -> 1.0f,
                value -> { },
                () -> OrchestraConfig.jumpCirclesOpacity,
                value -> OrchestraConfig.jumpCirclesOpacity = value,
                null,
                null,
                0,
                (mc, preview) -> false,
                false
        );
        addSetting(ModuleSetting.slider(
                "Size", 0.5, 2.0,
                () -> OrchestraConfig.jumpCirclesSize,
                value -> OrchestraConfig.jumpCirclesSize = value
        ));
        addSetting(ModuleSetting.slider(
                "Lifetime (ms)", 300.0, 1500.0,
                () -> OrchestraConfig.jumpCirclesLifetime,
                value -> OrchestraConfig.jumpCirclesLifetime = value
        ));
        addSetting(ModuleSetting.slider(
                "Opacity", 0.1, 1.0,
                () -> OrchestraConfig.jumpCirclesOpacity,
                value -> OrchestraConfig.jumpCirclesOpacity = value
        ));
    }

    public static void tick(Minecraft client) {
        Player player = client.player;
        if (player == null) {
            trackedPlayer = null;
            wasOnGround = false;
            EFFECTS.clear();
            return;
        }
        if (trackedPlayer != player) {
            trackedPlayer = player;
            wasOnGround = player.onGround();
            return;
        }
        boolean onGround = player.onGround();
        if (OrchestraConfig.jumpCircles && wasOnGround && !onGround
                && player.getDeltaMovement().y > 0.0) {
            EFFECTS.add(new Effect(player.getX(), player.getY() + 0.015, player.getZ(),
                    System.nanoTime()));
            if (EFFECTS.size() > 24) {
                EFFECTS.remove(0);
            }
        }
        wasOnGround = onGround;
    }

    public static void renderWorld(WorldRenderContext context) {
        if (!OrchestraConfig.jumpCircles || EFFECTS.isEmpty()
                || context.matrixStack() == null || context.consumers() == null) {
            return;
        }
        long now = System.nanoTime();
        long lifetime = (long) (OrchestraConfig.jumpCirclesLifetime * 1_000_000.0);
        Iterator<Effect> iterator = EFFECTS.iterator();
        while (iterator.hasNext()) {
            Effect effect = iterator.next();
            float progress = (float) (now - effect.createdAt()) / lifetime;
            if (progress >= 1.0f) {
                iterator.remove();
                continue;
            }
            Vec3 camera = context.camera().getPosition();
            PoseStack matrices = context.matrixStack();
            matrices.pushPose();
            try {
                matrices.translate(effect.x() - camera.x, effect.y() - camera.y,
                        effect.z() - camera.z);
                VertexConsumer lines = context.consumers().getBuffer(RenderType.lines());
                int color = OrchestraConfig.accentColor();
                int alpha = Mth.clamp(Math.round(
                        255.0f * OrchestraConfig.jumpCirclesOpacity * (1.0f - progress)), 0, 255);
                float radius = (0.22f + progress * 0.78f) * OrchestraConfig.jumpCirclesSize;
                drawRing(lines, matrices.last(), radius, color, alpha);
            } finally {
                matrices.popPose();
            }
        }
    }

    private static void drawRing(VertexConsumer lines, PoseStack.Pose pose,
                                 float radius, int color, int alpha) {
        int red = (color >> 16) & 255;
        int green = (color >> 8) & 255;
        int blue = color & 255;
        int segments = 48;
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segments);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
            lines.addVertex(pose, (float) Math.cos(a0) * radius, 0.0f,
                    (float) Math.sin(a0) * radius)
                    .setColor(red, green, blue, alpha)
                    .setNormal(pose, 0.0f, 1.0f, 0.0f);
            lines.addVertex(pose, (float) Math.cos(a1) * radius, 0.0f,
                    (float) Math.sin(a1) * radius)
                    .setColor(red, green, blue, alpha)
                    .setNormal(pose, 0.0f, 1.0f, 0.0f);
        }
    }
}
