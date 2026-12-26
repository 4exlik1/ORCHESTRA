package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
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

/** A depth-tested movement trail for the local player only. */
public final class TrailsModule extends Module {
    private record Point(Vec3 position) {
    }

    private static final Deque<Point> POINTS = new ArrayDeque<>();
    private static Player trackedPlayer;

    public TrailsModule() {
        super(
                "Trails",
                "Draws a fading path behind your own movement.",
                "Visuals",
                () -> OrchestraConfig.trails,
                value -> OrchestraConfig.trails = value,
                () -> 1.0f,
                value -> { },
                () -> OrchestraConfig.trailsOpacity,
                value -> OrchestraConfig.trailsOpacity = value,
                null,
                null,
                0,
                (mc, preview) -> false,
                false
        );
        addSetting(ModuleSetting.slider(
                "Length", 4.0, 20.0,
                () -> OrchestraConfig.trailsLength,
                value -> OrchestraConfig.trailsLength = value
        ));
        addSetting(ModuleSetting.slider(
                "Opacity", 0.1, 1.0,
                () -> OrchestraConfig.trailsOpacity,
                value -> OrchestraConfig.trailsOpacity = value
        ));
    }

    public static void tick(Minecraft client) {
        Player player = client.player;
        if (!OrchestraConfig.trails || player == null) {
            POINTS.clear();
            trackedPlayer = player;
            return;
        }
        if (trackedPlayer != player) {
            POINTS.clear();
            trackedPlayer = player;
        }
        Vec3 position = player.position().add(0.0, 0.08, 0.0);
        Point last = POINTS.peekLast();
        if (last == null || last.position().distanceToSqr(position) > 0.0004) {
            POINTS.addLast(new Point(position));
        }
        int limit = Math.max(8, Math.round(OrchestraConfig.trailsLength * 4.0f));
        while (POINTS.size() > limit) {
            POINTS.removeFirst();
        }
    }

    public static void renderWorld(WorldRenderContext context) {
        if (!OrchestraConfig.trails || POINTS.size() < 2
                || context.matrixStack() == null || context.consumers() == null) {
            return;
        }
        Vec3 camera = context.camera().getPosition();
        PoseStack matrices = context.matrixStack();
        matrices.pushPose();
        try {
            matrices.translate(-camera.x, -camera.y, -camera.z);
            PoseStack.Pose pose = matrices.last();
            VertexConsumer lines = context.consumers().getBuffer(RenderType.lines());
            int color = OrchestraConfig.accentColor();
            int red = (color >> 16) & 255;
            int green = (color >> 8) & 255;
            int blue = color & 255;
            Point previous = null;
            int index = 0;
            int total = POINTS.size();
            Iterator<Point> iterator = POINTS.iterator();
            while (iterator.hasNext()) {
                Point current = iterator.next();
                if (previous != null) {
                    float progress = (float) index / Math.max(1, total - 1);
                    int alpha = Mth.clamp(Math.round(
                            255.0f * OrchestraConfig.trailsOpacity * progress), 0, 255);
                    Vec3 a = previous.position();
                    Vec3 b = current.position();
                    lines.addVertex(pose, (float) a.x, (float) a.y, (float) a.z)
                            .setColor(red, green, blue, alpha)
                            .setNormal(pose, 0.0f, 1.0f, 0.0f);
                    lines.addVertex(pose, (float) b.x, (float) b.y, (float) b.z)
                            .setColor(red, green, blue, alpha)
                            .setNormal(pose, 0.0f, 1.0f, 0.0f);
                }
                previous = current;
                index++;
            }
        } finally {
            matrices.popPose();
        }
    }
}
