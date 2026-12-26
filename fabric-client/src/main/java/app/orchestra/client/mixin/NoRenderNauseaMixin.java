package app.orchestra.client.mixin;

import app.orchestra.client.OrchestraConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class NoRenderNauseaMixin {
    @Inject(
            method = "renderConfusionOverlay(Lnet/minecraft/client/gui/GuiGraphics;F)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void orchestra$hideNauseaOverlay(
            GuiGraphics graphics,
            float intensity,
            CallbackInfo ci
    ) {
        if (OrchestraConfig.noRender && OrchestraConfig.noNauseaOverlay) {
            ci.cancel();
        }
    }
}
