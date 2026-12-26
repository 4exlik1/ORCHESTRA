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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Small, non-obstructive space-style burst for directly hit visible entities. */
public final class HitParticlesModule extends Module {
    private record Burst(double x, double y, double z, long createdAt) {
    }

    private static final List<Burst> BURSTS = new ArrayList<>();

    public HitParticlesModule() {
        super(
                "Hit Particles",
                "Adds a short space-style visual burst when you hit a visible target.",
                "Visuals",
                () -> OrchestraConfig.hitParticles,
                value -> OrchestraConfig.hitParticles = value,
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
        addSetting(ModuleSetting.slider(
                "Size", 0.5, 2.5,
                () -> OrchestraConfig.hitParticlesSize,
                value -> OrchestraConfig.hitParticlesSize = value
        ));
        addSetting(ModuleSetting.slider(
                "Lifetime (ms)", 250.0, 1500.0,
                () -> OrchestraConfig.hitParticlesLifetime,
                value -> OrchestraConfig.hitParticlesLifetime = value
        ));
        addSetting(ModuleSetting.toggle(
                "Critical Only",
                () -> OrchestraConfig.hitParticlesCriticalOnly,
                value -> OrchestraConfig.hitParticlesCriticalOnly = value
        ));
    }

    public static void onAttack(Player attacker, Entity entity) {
        if (!OrchestraConfig.hitParticles || attacker == null
                || !(entity instanceof LivingEntity living)
                || !living.isAlive() || living.isInvisible()
                || living.level() != attacker.level()
                || !attacker.hasLineOfSight(living)) {
            return;
        }
        if (OrchestraConfig.hitParticlesCriticalOnly
                && (attacker.onGround() || attacker.fallDistance <= 0.0f)) {
            return;
        }
        BURSTS.add(new Burst(living.getX(), living.getY() + living.getBbHeight() * 0.55,
                living.getZ(), System.nanoTime()));
        if (BURSTS.size() > 24) {
            BURSTS.remove(0);
        }
    }

    public static void renderWorld(WorldRenderContext context) {
        if (!OrchestraConfig.hitParticles || BURSTS.isEmpty()
                || context.matrixStack() == null || context.consumers() == null) {
            return;
        }
        long now = System.nanoTime();
        long lifetime = (long) (OrchestraConfig.hitParticlesLifetime * 1_000_000.0);
        Vec3 camera = context.camera().getPosition();
        PoseStack matrices = context.matrixStack();
        Iterator<Burst> iterator = BURSTS.iterator();
        while (iterator.hasNext()) {
            Burst burst = iterator.next();
            float progress = (float) (now - burst.createdAt()) / lifetime;
            if (progress >= 1.0f) {
                iterator.remove();
                continue;
            }
            matrices.pushPose();
            try {
                matrices.translate(burst.x() - camera.x, burst.y() - camera.y,
                        burst.z() - camera.z);
                VertexConsumer lines = context.consumers().getBuffer(RenderType.lines());
                int color = OrchestraConfig.accentColor();
                int red = (color >> 16) & 255;
                int green = (color >> 8) & 255;
                int blue = color & 255;
                int alpha = Mth.clamp(Math.round(230.0f * (1.0f - progress)), 0, 255);
                float size = OrchestraConfig.hitParticlesSize * (0.12f + progress * 0.34f);
                float rise = progress * 0.12f;
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4.0 + progress * 0.7;
                    float dx = (float) Math.cos(angle) * size;
                    float dz = (float) Math.sin(angle) * size;
                    drawLine(lines, matrices.last(),
                            dx * 0.35f, rise, dz * 0.35f,
                            dx, rise + size * 0.18f, dz,
                            red, green, blue, alpha);
                    drawLine(lines, matrices.last(),
                            dx * 0.35f, rise, dz * 0.35f,
                            dx * 0.82f, rise - size * 0.12f, dz * 0.82f,
                            red, green, blue, alpha);
                }
            } finally {
                matrices.popPose();
            }
        }
    }

    private static void drawLine(VertexConsumer lines, PoseStack.Pose pose,
                                 float x0, float y0, float z0,
                                 float x1, float y1, float z1,
                                 int red, int green, int blue, int alpha) {
        lines.addVertex(pose, x0, y0, z0).setColor(red, green, blue, alpha)
                .setNormal(pose, 0.0f, 1.0f, 0.0f);
        lines.addVertex(pose, x1, y1, z1).setColor(red, green, blue, alpha)
                .setNormal(pose, 0.0f, 1.0f, 0.0f);
    }
}
