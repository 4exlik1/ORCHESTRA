package app.orchestra.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Full-screen editor for independently positioned HUD modules. */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private Module draggingModule;
    private Module selectedModule;
    private double dragOffsetX;
    private double dragOffsetY;

    public HudEditorScreen(Screen parent) {
        super(Component.literal("ORCHESTRA HUD EDITOR"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        selectedModule = ModuleManager.modules().isEmpty() ? null : ModuleManager.modules().get(0);
        ModuleManager.hudElements(Minecraft.getInstance(), true);
        OrchestraConfig.save();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0x9906040B);
        graphics.fill(12, 12, 210, 39, 0xD91B1723);
        graphics.drawString(font, "ORCHESTRA  /  HUD EDITOR", 22, 22, 0xFFF4F0F8, false);
        graphics.fill(width - 104, 12, width - 12, 39, 0xD91B1723);
        graphics.drawString(font, "DONE  [ESC]", width - 94, 22, 0xFFBFA6E8, false);

        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            int previewLeft = width - 150;
            int previewTop = 48;
            int previewRight = width - 12;
            int previewBottom = Math.min(height - 54, previewTop + 190);
            graphics.fill(previewLeft, previewTop, previewRight, previewBottom, 0xB91B1723);
            graphics.fill(previewLeft, previewTop, previewRight, previewTop + 2,
                    OrchestraConfig.accentColor());
            graphics.drawString(font, "PLAYER PREVIEW", previewLeft + 10,
                    previewTop + 9, 0xFFE9DDF7, false);
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics,
                    previewLeft + 12,
                    previewTop + 26,
                    previewRight - 12,
                    previewBottom - 8,
                    38,
                    0.0f,
                    mouseX,
                    mouseY,
                    client.player
            );
        }

        OrchestraClient.renderHudForEditor(graphics);
        List<ModuleManager.HudElement> elements =
                ModuleManager.hudElements(Minecraft.getInstance(), true);

        if (elements.isEmpty()) {
            graphics.drawString(
                    font,
                    "Enable at least one HUD module to position it.",
                    22,
                    56,
                    0xFFE9DDF7,
                    false
            );
        } else {
            for (ModuleManager.HudElement element : elements) {
                int x = element.x();
                int y = element.y();
                int elementWidth = element.width();
                int elementHeight = element.height();
                int accent = element.module() == selectedModule
                        ? 0xFFE0C4FF
                        : OrchestraConfig.accentColor();

                graphics.fill(x, y, x + elementWidth, y + 2, accent);
                graphics.fill(
                        x,
                        y + elementHeight - 2,
                        x + elementWidth,
                        y + elementHeight,
                        accent
                );
                graphics.fill(x, y, x + 2, y + elementHeight, accent);
                graphics.fill(
                        x + elementWidth - 2,
                        y,
                        x + elementWidth,
                        y + elementHeight,
                        accent
                );

                int labelY = y > 14 ? y - 12 : y + elementHeight + 3;
                graphics.drawString(
                        font,
                        element.module().name(),
                        x,
                        labelY,
                        0xFFE9DDF7,
                        false
                );
            }
        }

        String positionText = selectedModule == null
                ? "Select a HUD element"
                : selectedModule.name() + "  ·  X "
                        + OrchestraConfig.hudX(selectedModule.name())
                        + "  Y " + OrchestraConfig.hudY(selectedModule.name());
        graphics.drawString(
                font,
                positionText + "   ·   Drag elements independently",
                22,
                height - 24,
                0xFFB8AFBF,
                false
        );
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        if (mouseX >= width - 104 && mouseX <= width - 12
                && mouseY >= 12 && mouseY <= 39) {
            closeToParent();
            return true;
        }

        List<ModuleManager.HudElement> elements =
                ModuleManager.hudElements(Minecraft.getInstance(), true);
        for (int index = elements.size() - 1; index >= 0; index--) {
            ModuleManager.HudElement element = elements.get(index);
            if (mouseX >= element.x()
                    && mouseX <= element.x() + element.width()
                    && mouseY >= element.y()
                    && mouseY <= element.y() + element.height()) {
                selectedModule = element.module();
                draggingModule = element.module();
                dragOffsetX = mouseX - element.x();
                dragOffsetY = mouseY - element.y();
                return true;
            }
        }

        return true;
    }

    @Override
    public boolean mouseDragged(
            double mouseX,
            double mouseY,
            int button,
            double dragX,
            double dragY
    ) {
        if (draggingModule != null && button == 0) {
            ModuleManager.moveHudElement(
                    draggingModule,
                    Minecraft.getInstance(),
                    (int) Math.round(mouseX - dragOffsetX),
                    (int) Math.round(mouseY - dragOffsetY),
                    true
            );
            return true;
        }

        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingModule != null) {
            draggingModule = null;
            OrchestraConfig.save();
            return true;
        }

        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void closeToParent() {
        draggingModule = null;
        OrchestraConfig.save();
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            closeToParent();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        closeToParent();
    }
}
