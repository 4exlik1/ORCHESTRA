package app.orchestra.client.mixin;

import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
abstract class NoRenderFireMixin {
    @Inject(
            method = "renderFire(Lnet/minecraft/client/Minecraft;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void orchestra$hideFireOverlay(
            Minecraft minecraft,
            PoseStack poseStack,
            CallbackInfo ci
    ) {
        if (OrchestraConfig.noRender && OrchestraConfig.noFireOverlay) {
            ci.cancel();
        }
    }
}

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

@Mixin(net.minecraft.client.gui.Gui.class)
abstract class NoRenderPortalMixin {
    @Inject(
            method = "renderPortalOverlay(Lnet/minecraft/client/gui/GuiGraphics;F)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void orchestra$hidePortalOverlay(
            GuiGraphics graphics,
            float nauseaStrength,
            CallbackInfo ci
    ) {
        if (OrchestraConfig.noRender && OrchestraConfig.noPortalOverlay) {
            ci.cancel();
        }
    }
}
