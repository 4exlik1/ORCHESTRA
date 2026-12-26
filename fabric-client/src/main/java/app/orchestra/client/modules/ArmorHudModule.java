package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.OrchestraClient;
import app.orchestra.client.OrchestraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import java.util.List;

/** Displays the player's equipped armor pieces in a movable HUD panel. */
public final class ArmorHudModule extends Module {
    private static final int SLOT_SIZE = 20;
    private static final int PADDING = 6;

    public ArmorHudModule() {
        super(
                "Armor HUD",
                "Displays equipped armor pieces and their durability.",
                "Interface",
                () -> OrchestraConfig.armorHud,
                value -> OrchestraConfig.armorHud = value,
                () -> OrchestraConfig.armorHudScale,
                value -> OrchestraConfig.armorHudScale = value,
                () -> OrchestraConfig.armorHudOpacity,
                value -> OrchestraConfig.armorHudOpacity = value,
                ArmorHudModule::render,
                mc -> SLOT_SIZE * 4 + PADDING * 2,
                SLOT_SIZE + PADDING * 2,
                (mc, preview) -> mc.player != null || preview
        );
    }

    private static void render(
            GuiGraphics graphics,
            Minecraft client,
            int x,
            int y,
            int accent,
            boolean preview
    ) {
        int width = SLOT_SIZE * 4 + PADDING * 2;
        int height = SLOT_SIZE + PADDING * 2;
        OrchestraClient.panel(graphics, x, y, width, height, accent,
                OrchestraConfig.armorHudOpacity);

        List<ItemStack> armor = client.player == null ? List.of() : List.of(
                client.player.getItemBySlot(EquipmentSlot.FEET),
                client.player.getItemBySlot(EquipmentSlot.LEGS),
                client.player.getItemBySlot(EquipmentSlot.CHEST),
                client.player.getItemBySlot(EquipmentSlot.HEAD));

        for (int index = 0; index < 4; index++) {
            int slotX = x + PADDING + index * SLOT_SIZE;
            int slotY = y + PADDING;
            graphics.fill(slotX, slotY, slotX + 18, slotY + 18, 0x663B3348);

            if (armor.size() <= index) {
                continue;
            }

            // Inventory armor order is boots, leggings, chestplate, helmet.
            ItemStack stack = armor.get(3 - index);
            if (stack.isEmpty()) {
                continue;
            }

            graphics.renderItem(stack, slotX + 1, slotY + 1);
            graphics.renderItemDecorations(client.font, stack, slotX + 1, slotY + 1);
        }
    }
}
