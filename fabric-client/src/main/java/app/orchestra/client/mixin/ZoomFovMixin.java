package app.orchestra.client.mixin;

import app.orchestra.client.modules.BetterMinecraftModule;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class ZoomFovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void orchestra$applyZoom(Camera camera, float partialTick, boolean changingFov,
                                     CallbackInfoReturnable<Double> cir) {
        double baseFov = cir.getReturnValue();
        cir.setReturnValue(baseFov * BetterMinecraftModule.zoomMultiplier());
    }
}
