package app.orchestra.client.mixin;

import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class WorldFogMixin {
    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void orchestra$applyFogTint(
            Camera camera, float partialTick, ClientLevel level,
            int renderDistance, float bossColorModifier, CallbackInfo ci
    ) {
        // The 1.21.11 render pipeline no longer exposes the legacy global fog-color setter.
        // Keep the mixin inert until a supported fog pipeline hook is implemented.
    }
}
