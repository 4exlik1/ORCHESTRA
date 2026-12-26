package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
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
        // Rendering is temporarily disabled while migrating to the 1.21.11 world render pipeline.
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
