package app.orchestra.client.mixin;

import app.orchestra.client.OrchestraConfig;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class ShulkerPreviewMixin {
    @Shadow protected Slot hoveredSlot;

    @Inject(method = "render", at = @At("TAIL"))
    private void orchestra$renderShulkerPreview(
            GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
            CallbackInfo ci
    ) {
        if (!OrchestraConfig.betterMinecraft || !OrchestraConfig.betterMinecraftShulkerPreview
                || hoveredSlot == null) {
            return;
        }
        ItemStack shulker = hoveredSlot.getItem();
        if (shulker.isEmpty() || !(shulker.getItem() instanceof BlockItem blockItem)
                || !(blockItem.getBlock() instanceof ShulkerBoxBlock)) {
            return;
        }
        ItemContainerContents contents = shulker.get(DataComponents.CONTAINER);
        if (contents == null) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        int panelWidth = 164;
        int panelHeight = 76;
        int x = Math.min(mouseX + 14, client.getWindow().getGuiScaledWidth() - panelWidth - 4);
        int y = Math.min(mouseY + 14, client.getWindow().getGuiScaledHeight() - panelHeight - 4);
        x = Math.max(4, x);
        y = Math.max(4, y);

        graphics.fill(x, y, x + panelWidth, y + panelHeight, 0xF014101C);
        graphics.fill(x, y, x + panelWidth, y + 2, OrchestraConfig.accentColor());
        graphics.drawString(client.font, "SHULKER CONTENTS", x + 7, y + 6, 0xFFE9DDF7, false);
        List<ItemStack> items = contents.stream().limit(27).toList();
        for (int slot = 0; slot < 27; slot++) {
            int itemX = x + 7 + (slot % 9) * 17;
            int itemY = y + 22 + (slot / 9) * 17;
            graphics.fill(itemX - 1, itemY - 1, itemX + 16, itemY + 16, 0x553C3349);
            if (slot < items.size() && !items.get(slot).isEmpty()) {
                ItemStack item = items.get(slot);
                graphics.renderItem(item, itemX, itemY);
                graphics.renderItemDecorations(client.font, item, itemX, itemY);
            }
        }
    }
}
