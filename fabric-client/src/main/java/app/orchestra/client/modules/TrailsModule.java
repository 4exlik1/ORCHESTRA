package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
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
        // Rendering is temporarily disabled while migrating to the 1.21.11 world render pipeline.
    }
}
