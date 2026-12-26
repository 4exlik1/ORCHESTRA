package app.orchestra.client.mixin;

import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.GameRenderer;

@Mixin(GameRenderer.class)
abstract class NoRenderCameraMixin {
    @Inject(
            method = "bobHurt(Lcom/mojang/blaze3d/vertex/PoseStack;F)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void orchestra$disableCameraShake(
            PoseStack poseStack,
            float partialTick,
            CallbackInfo ci
    ) {
        if (OrchestraConfig.noRender && OrchestraConfig.noCameraShake) {
            ci.cancel();
        }
    }
}
