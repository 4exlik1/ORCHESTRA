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
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ViewModelMixin {
    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"),
            argsOnly = true, ordinal = 2)
    private float orchestra$smoothSwingProgress(float swingProgress) {
        if (!OrchestraConfig.betterMinecraft || !OrchestraConfig.betterMinecraftSmoothSwing) {
            return swingProgress;
        }
        float t = Math.max(0.0f, Math.min(1.0f, swingProgress));
        return t * t * (3.0f - 2.0f * t);
    }

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"),
            argsOnly = true, ordinal = 3)
    private float orchestra$smoothEquipProgress(float equipProgress) {
        if (!OrchestraConfig.betterMinecraft || !OrchestraConfig.betterMinecraftSmoothEquip) {
            return equipProgress;
        }
        float t = Math.max(0.0f, Math.min(1.0f, equipProgress));
        return t * t * (3.0f - 2.0f * t);
    }

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"),
            argsOnly = true, ordinal = 2)
    private float orchestra$smoothSwingProgress(float swingProgress) {
        if (!OrchestraConfig.betterMinecraft || !OrchestraConfig.betterMinecraftSmoothSwing) {
            return swingProgress;
        }
        float t = Math.max(0.0f, Math.min(1.0f, swingProgress));
        return t * t * (3.0f - 2.0f * t);
    }

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"),
            argsOnly = true, ordinal = 3)
    private float orchestra$smoothEquipProgress(float equipProgress) {
        if (!OrchestraConfig.betterMinecraft || !OrchestraConfig.betterMinecraftSmoothEquip) {
            return equipProgress;
        }
        float t = Math.max(0.0f, Math.min(1.0f, equipProgress));
        return t * t * (3.0f - 2.0f * t);
    }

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
