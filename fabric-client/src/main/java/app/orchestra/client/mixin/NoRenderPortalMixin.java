package app.orchestra.client.mixin;

import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.Gui;

@Mixin(Gui.class)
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
