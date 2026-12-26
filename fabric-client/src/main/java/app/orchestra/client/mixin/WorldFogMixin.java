package app.orchestra.client.mixin;

import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
//? if >=1.21.11 {
import net.minecraft.client.renderer.fog.FogRenderer;
//?} else {
import net.minecraft.client.renderer.FogRenderer;
//?}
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
        if (!OrchestraConfig.worldTweaks) {
            return;
        }
        switch (OrchestraConfig.worldFogStyle) {
            case "Blue" -> RenderSystem.setShaderFogColor(0.34f, 0.48f, 0.78f);
            case "Rose" -> RenderSystem.setShaderFogColor(0.76f, 0.40f, 0.58f);
            case "Mint" -> RenderSystem.setShaderFogColor(0.34f, 0.68f, 0.58f);
            default -> RenderSystem.setShaderFogColor(0.53f, 0.40f, 0.78f);
        }
    }
}
