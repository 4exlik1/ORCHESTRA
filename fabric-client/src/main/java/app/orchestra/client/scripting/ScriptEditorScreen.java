package app.orchestra.client.scripting;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** In-game editor for restricted ORCHESTRA HUD scripts. */
public final class ScriptEditorScreen extends Screen {
    private final Screen parent;
    private final List<Renderable> editorWidgets = new ArrayList<>();
    private EditBox fileName;
    private String source = "function render(hud) {\n    hud.rect(8, 8, 150, 28, 0xCC171321);\n    hud.text(\"Hello ORCHESTRA\", 16, 17, 0xFFFFFFFF);\n}\n";
    private String status = "HUD API: hud.text(text, x, y, color), hud.rect(x, y, w, h, color)";
    private boolean editing;
    private int scroll;
    private int cursor = source.length();

    public ScriptEditorScreen(Screen parent) {
        super(Component.literal("ORCHESTRA Script Studio"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        editorWidgets.clear();
        int left = 24;
        fileName = new EditBox(font, left, 42, 190, 20, Component.literal("File name"));
        fileName.setMaxLength(37);
        fileName.setValue("my_script.js");
        addRenderableWidget(fileName);
        editorWidgets.add(fileName);
        Button saveButton = Button.builder(Component.literal("Save + Run"), b -> save())
                .bounds(224, 42, 92, 20).build();
        addRenderableWidget(saveButton);
        editorWidgets.add(saveButton);
        Button reloadButton = Button.builder(Component.literal("Reload list"), b -> {
            status = "Список обновлён.";
        }).bounds(322, 42, 88, 20).build();
        addRenderableWidget(reloadButton);
        editorWidgets.add(reloadButton);
        Button backButton = Button.builder(Component.literal("Back"), b -> minecraft.setScreen(parent))
                .bounds(width - 104, 14, 80, 20).build();
        addRenderableWidget(backButton);
        editorWidgets.add(backButton);
        List<String> files = ScriptManager.scriptFiles();
        int y = 82;
        for (String file : files) {
            if (y > height - 60) break;
            Button fileButton = Button.builder(Component.literal(file), b -> {
                fileName.setValue(file);
                source = ScriptManager.readSource(file);
                cursor = source.length();
                status = "Загружен " + file;
                scroll = 0;
            }).bounds(24, y, 150, 20).build();
            addRenderableWidget(fileButton);
            editorWidgets.add(fileButton);
            y += 25;
        }
    }

    private void save() {
        String name = fileName.getValue().trim();
        if (!name.endsWith(".js")) name += ".js";
        status = ScriptManager.saveSource(name, source);
        cursor = source.length();
        clearWidgets();
        editorWidgets.clear();
        init();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xC0101010);
        g.fill(12, 12, width - 12, height - 12, 0xF0110E17);
        g.drawString(font, "ORCHESTRA  /  SCRIPT STUDIO", 24, 22, 0xFFE9DDF7, false);
        g.drawString(font, "SCRIPTS", 24, 70, 0xFFB8AFBF, false);
        int editorLeft = 190, editorTop = 76, editorRight = width - 24, editorBottom = height - 52;
        g.fill(editorLeft, editorTop, editorRight, editorBottom, 0xFF1B1723);
        g.fill(editorLeft, editorTop, editorRight, editorTop + 2, 0xFF9B70D6);
        String[] lines = source.split("\\n", -1);
        int visible = Math.max(1, (editorBottom - editorTop - 18) / 12);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, lines.length - visible)));
        for (int i = scroll; i < Math.min(lines.length, scroll + visible); i++) {
            g.drawString(font, (i + 1) + "  " + lines[i], editorLeft + 10,
                    editorTop + 10 + (i - scroll) * 12, 0xFFE4DDEB, false);
        }
        g.drawString(font, editing ? "Редактирование активно · Enter — новая строка · Ctrl+S — сохранить"
                : "Нажми по области кода, чтобы начать редактирование",
                editorLeft, editorBottom + 8, 0xFFB8AFBF, false);
        g.drawString(font, status, 24, height - 26, 0xFFC9A9F2, false);
        editorWidgets.forEach(widget -> widget.render(g, mouseX, mouseY, delta));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && event.x() >= 190 && event.y() >= 76 && event.x() <= width - 24 && event.y() <= height - 52) {
            editing = true; setFocused(null); return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (editing && event.isAllowedChatCharacter() && source.length() < 64 * 1024) {
            String value = event.codepointAsString();
            source = source.substring(0, cursor) + value + source.substring(cursor);
            cursor += value.length();
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key(), modifiers = event.modifiers();
        if (key == GLFW.GLFW_KEY_ESCAPE) { minecraft.setScreen(parent); return true; }
        if ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0 && key == GLFW.GLFW_KEY_S) { save(); return true; }
        if (editing) {
            if (key == GLFW.GLFW_KEY_ENTER) {
                source = source.substring(0, cursor) + "\n" + source.substring(cursor);
                cursor++;
                return true;
            }
            if (key == GLFW.GLFW_KEY_BACKSPACE && cursor > 0) {
                source = source.substring(0, cursor - 1) + source.substring(cursor);
                cursor--;
                return true;
            }
            if (key == GLFW.GLFW_KEY_DELETE && cursor < source.length()) {
                source = source.substring(0, cursor) + source.substring(cursor + 1);
                return true;
            }
            if (key == GLFW.GLFW_KEY_LEFT) { cursor = Math.max(0, cursor - 1); return true; }
            if (key == GLFW.GLFW_KEY_RIGHT) { cursor = Math.min(source.length(), cursor + 1); return true; }
            if (key == GLFW.GLFW_KEY_HOME) {
                cursor = source.lastIndexOf('\n', Math.max(0, cursor - 1)) + 1;
                return true;
            }
            if (key == GLFW.GLFW_KEY_END) {
                int next = source.indexOf('\n', cursor);
                cursor = next < 0 ? source.length() : next;
                return true;
            }
        }
        if (key == GLFW.GLFW_KEY_PAGE_DOWN) { scroll += 8; return true; }
        if (key == GLFW.GLFW_KEY_PAGE_UP) { scroll = Math.max(0, scroll - 8); return true; }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
