package app.orchestra.client.accounts;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class LocalAccountScreen extends Screen {
    private final Screen parent;
    private EditBox nameField;
    private int accountScroll;
    private String message = "Локальные профили работают только там, где сервер разрешает offline-вход.";

    public LocalAccountScreen(Screen parent) {
        super(Component.literal("ORCHESTRA Accounts"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = width / 2;
        nameField = new EditBox(font, center - 105, 54, 210, 20,
                Component.literal("Никнейм"));
        nameField.setMaxLength(16);
        nameField.setHint(Component.literal("Никнейм 3–16 символов"));
        addRenderableWidget(nameField);
        addRenderableWidget(Button.builder(Component.literal("Добавить"), button -> addAccount())
                .bounds(center - 105, 80, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Назад"), button -> minecraft.setScreen(parent))
                .bounds(center + 5, 80, 100, 20).build());
        rebuildAccountButtons();
    }

    private void addAccount() {
        String name = nameField.getValue().trim();
        if (LocalAccountManager.add(name)) {
            message = "Профиль добавлен: " + name;
            nameField.setValue("");
            clearWidgets();
            init();
        } else {
            message = "Никнейм должен быть уникальным и содержать 3–16 латинских букв, цифр или _.";
        }
    }

    private void rebuildAccountButtons() {
        int center = width / 2;
        addRenderableWidget(Button.builder(Component.literal("Вернуться к Microsoft"), button -> {
            LocalAccountManager.selectMicrosoft();
            message = "Используется аккаунт, с которым запущен клиент.";
            clearWidgets();
            init();
        }).bounds(center - 105, 108, 210, 20).build());

        List<String> accounts = LocalAccountManager.accounts();
        int visible = Math.min(Math.max(0, accounts.size() - accountScroll), 8);
        for (int i = 0; i < visible; i++) {
            String name = accounts.get(accountScroll + i);
            int y = 136 + i * 25;
            String label = name.equalsIgnoreCase(LocalAccountManager.activeName())
                    ? name + " · активен" : name;
            addRenderableWidget(Button.builder(Component.literal(label), button -> {
                LocalAccountManager.select(name);
                message = "Активный профиль: " + name
                        + ". Онлайн-серверы с проверкой Microsoft его не примут.";
                clearWidgets();
                init();
            }).bounds(center - 105, y, 150, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Удалить"), button -> {
                LocalAccountManager.remove(name);
                message = "Профиль удалён: " + name;
                clearWidgets();
                init();
            }).bounds(center + 50, y, 55, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // Avoid Screen.renderBackground(): in 1.21.11 it requests a frame blur,
        // which may already have been used by another screen in this frame.
        graphics.fill(0, 0, width, height, 0xC0101010);
        graphics.drawCenteredString(font, title, width / 2, 24, 0xFFE5D4FF);
        graphics.drawCenteredString(font, Component.literal(
                "Текущий профиль: " + (LocalAccountManager.activeName().isEmpty()
                        ? "Microsoft" : LocalAccountManager.activeName())),
                width / 2, 40, 0xFFB78CFF);
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, Component.literal(message),
                width / 2, height - 34, 0xFFB8A8CE);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
                                 double horizontalAmount, double verticalAmount) {
        List<String> accounts = LocalAccountManager.accounts();
        if (mouseY >= 132 && mouseY <= 340 && accounts.size() > 8) {
            accountScroll = Math.max(0, Math.min(accounts.size() - 8,
                    accountScroll - (int) Math.signum(verticalAmount)));
            clearWidgets();
            init();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
