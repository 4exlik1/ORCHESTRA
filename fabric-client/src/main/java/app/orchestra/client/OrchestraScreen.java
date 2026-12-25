package app.orchestra.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class OrchestraScreen extends Screen {
    public OrchestraScreen() {
        super(Component.literal("ORCHESTRA"));
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        int top = Math.max(100, this.height / 2 - 30);
        addRenderableWidget(Button.builder(Component.literal("Модули"), b -> showNotice("Модули ORCHESTRA"))
            .bounds(center - 105, top, 210, 26).build());
        addRenderableWidget(Button.builder(Component.literal("HUD Editor"), b -> showNotice("Редактор HUD"))
            .bounds(center - 105, top + 34, 210, 26).build());
        addRenderableWidget(Button.builder(Component.literal("Визуалы"), b -> showNotice("Визуальные настройки"))
            .bounds(center - 105, top + 68, 210, 26).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
            .bounds(center - 105, top + 108, 210, 24).build());
    }

    private void showNotice(String section) {
        Minecraft.getInstance().setScreen(new InfoScreen(section));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0xD9080714);
        graphics.fill(width / 2 - 150, height / 2 - 105, width / 2 + 150, height / 2 + 145, 0xF0151028);
        graphics.renderOutline(width / 2 - 150, height / 2 - 105, 300, 250, 0xFF9B68FF);
        graphics.drawCenteredString(font, Component.literal("ORCHESTRA"), width / 2, height / 2 - 88, 0xFFE9D9FF);
        graphics.drawCenteredString(font, Component.literal("PURPLE COSMIC CLIENT"), width / 2, height / 2 - 72, 0xFFB99AFF);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }

    private static final class InfoScreen extends Screen {
        private final String section;
        private InfoScreen(String section) { super(Component.literal(section)); this.section = section; }
        @Override protected void init() {
            addRenderableWidget(Button.builder(Component.literal("Назад"), b -> Minecraft.getInstance().setScreen(new OrchestraScreen()))
                .bounds(width / 2 - 90, height / 2 + 30, 180, 24).build());
        }
        @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            graphics.fill(0, 0, width, height, 0xE9080714);
            graphics.drawCenteredString(font, Component.literal("ORCHESTRA · " + section), width / 2, height / 2 - 10, 0xFFE9D9FF);
            super.render(graphics, mouseX, mouseY, delta);
        }
    }
}
