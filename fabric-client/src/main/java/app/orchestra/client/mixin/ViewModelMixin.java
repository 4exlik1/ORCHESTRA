package app.orchestra.client.mixin;

import app.orchestra.client.OrchestraConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ViewModelMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void orchestra$applyViewModel(
            AbstractClientPlayer player, float partialTick, float pitch,
            InteractionHand hand, float swingProgress, ItemStack stack,
            float equipProgress, PoseStack poseStack, MultiBufferSource buffer,
            int packedLight, CallbackInfo ci
    ) {
        if (OrchestraConfig.betterMinecraft && OrchestraConfig.betterMinecraftViewModel) {
            poseStack.pushPose();
            poseStack.translate(
                    OrchestraConfig.betterMinecraftViewModelX,
                    OrchestraConfig.betterMinecraftViewModelY,
                    OrchestraConfig.betterMinecraftViewModelZ
            );
        }
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void orchestra$restoreViewModelPose(
            AbstractClientPlayer player, float partialTick, float pitch,
            InteractionHand hand, float swingProgress, ItemStack stack,
            float equipProgress, PoseStack poseStack, MultiBufferSource buffer,
            int packedLight, CallbackInfo ci
    ) {
        if (OrchestraConfig.betterMinecraft && OrchestraConfig.betterMinecraftViewModel) {
            poseStack.popPose();
        }
    }
}
