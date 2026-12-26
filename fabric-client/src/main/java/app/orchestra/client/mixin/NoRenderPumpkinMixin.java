package app.orchestra.client.mixin;

import app.orchestra.client.OrchestraConfig;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class NoRenderPumpkinMixin {
    @Inject(
            method = "renderTextureOverlay(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/resources/ResourceLocation;F)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void orchestra$hidePumpkinOverlay(
            GuiGraphics graphics,
            ResourceLocation texture,
            float alpha,
            CallbackInfo ci
    ) {
        if (OrchestraConfig.noRender
                && OrchestraConfig.noPumpkinOverlay
                && "textures/misc/pumpkinblur.png".equals(texture.getPath())) {
            ci.cancel();
        }
    }
}
