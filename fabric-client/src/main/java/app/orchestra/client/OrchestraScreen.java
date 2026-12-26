package app.orchestra.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** ORCHESTRA ClickGUI with a category sidebar, module cards and a settings panel. */
public final class OrchestraScreen extends Screen {
    private static final int W = 760;
    private static final int H = 400;
    private static final int SIDEBAR = 130;
    private static final int CONTENT_LEFT = 144;
    private static final int CONTENT_RIGHT = 416;
    private static final int SETTINGS_LEFT = 445;
    private static final int SETTINGS_RIGHT = 740;

    private static final int BG = 0xF20D0B13;
    private static final int PANEL = 0xFF191620;
    private static final int PANEL_HOVER = 0xFF282331;
    private static final int PANEL_SELECTED = 0xFF352744;
    private static final int WHITE = 0xFFF4F0F8;
    private static final int GREY = 0xFFAAA2B5;
    private static final int DIM = 0xFF71697D;

    private static final List<Module> MODULES = ModuleManager.modules();

    private Module selected = MODULES.isEmpty() ? null : MODULES.get(0);
    private int category = 0;
    private String search = "";
    private boolean searchFocused = false;
    private float scale = 1f;
    private double ox;
    private double oy;
    private int moduleScroll;
    private int settingsScroll;
    private final long openedAtNanos = System.nanoTime();

    private record Hit(int x, int y, int w, int h, Runnable action) {}

    private final List<Hit> hits = new ArrayList<>();
    private ModuleSetting draggingSlider;

    public OrchestraScreen() {
        super(Component.literal("ORCHESTRA"));
    }

    @Override
    protected void init() {
        layout();
    }

    private void layout() {
        scale = Math.min(1.72f, Math.min((width * 0.86f) / W, (height * 0.84f) / H));
        ox = (width - W * scale) / 2.0;
        oy = (height - H * scale) / 2.0;
    }

    private double lx(double x) {
        return (x - ox) / scale;
    }

    private double ly(double y) {
        return (y - oy) / scale;
    }

    private void rect(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    private void round(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        OrchestraRender.roundedRect(g, x, y, w, h, radius, color);
    }

    private void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        OrchestraRender.outline(g, x, y, w, h, color);
    }

    private void txt(GuiGraphics g, String value, int x, int y, int color) {
        g.drawString(font, value, x, y, color, false);
    }

    private boolean hit(double x, double y, int bx, int by, int bw, int bh) {
        return x >= bx && x < bx + bw && y >= by && y < by + bh;
    }

    private void registerHit(int x, int y, int w, int h, Runnable action) {
        hits.add(new Hit(x, y, w, h, action));
    }

    private int settingHeight(ModuleSetting setting) {
        return switch (setting.type()) {
            case TOGGLE -> 34;
            case SLIDER -> 48;
            case MODE -> 42;
            case COLOR -> 45;
        };
    }

    private int maxSettingsScroll() {
        if (selected == null) {
            return 0;
        }
        int contentHeight = 0;
        for (ModuleSetting setting : selected.settings()) {
            contentHeight += settingHeight(setting);
        }
        return Math.max(0, contentHeight - 200);
    }

    private void updateSlider(ModuleSetting setting, double x) {
        double ratio = Math.max(0, Math.min(1, (x - 452.0) / 272.0));
        setting.set((float) (setting.min() + ratio * (setting.max() - setting.min())));
    }

    private int categoryCount(int categoryIndex) {
        int count = 0;
        for (Module module : MODULES) {
            if (categoryIndex == 0
                    || categoryIndex == 1 && module.category().equals("Tools")
                    || categoryIndex == 2 && module.category().equals("Cosmetics")
                    || categoryIndex == 3 && module.category().equals("Interface")) {
                count++;
            }
        }
        return count;
    }

    private int accent() {
        return OrchestraConfig.accentColor();
    }

    private boolean visible(Module module) {
        if (!search.isBlank()
                && !module.name().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))) {
            return false;
        }
        return switch (category) {
            case 1 -> module.category().equals("Tools");
            case 2 -> module.category().equals("Cosmetics");
            case 3 -> module.category().equals("Interface");
            default -> category == 0;
        };
    }

    private int enabledCount() {
        int count = 0;
        for (Module module : MODULES) {
            if (module.enabled()) {
                count++;
            }
        }
        return count;
    }

    private String username() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getUser() != null ? mc.getUser().getName() : "Player";
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        layout();
        int accent = accent();
        hits.clear();

        g.fill(0, 0, width, height, 0x9906040B);
        g.pose().pushMatrix();
        g.pose().translate((float) ox, (float) oy);
        g.pose().scale(scale);

        // Main floating panel and subtle accent edge.
        round(g, 4, 6, W, H, 15, 0x88000000);
        round(g, 0, 0, W, H, 15, BG);
        outline(g, 0, 0, W, H, 0xC06C587E);
        round(g, 0, 0, W, 3, 2, accent);

        // Header identity capsule.
        round(g, 286, -18, 188, 25, 12, 0xE91A1522);
        outline(g, 286, -18, 188, 25, 0x805B496B);
        round(g, 299, -10, 7, 7, 4, accent);
        txt(g, "ORCHESTRA", 312, -12, WHITE);
        txt(g, username(), 418, -12, GREY);

        // Three clear zones: navigation, module library and settings.
        rect(g, SIDEBAR, 12, 1, H - 24, 0x665B5068);
        rect(g, 430, 12, 1, H - 24, 0x665B5068);

        renderSidebar(g, accent);
        renderModuleLibrary(g, accent, mouseX, mouseY);
        renderSettings(g, accent);

        g.pose().popMatrix();

        float openProgress = Math.max(0.0f, Math.min(1.0f,
                (System.nanoTime() - openedAtNanos) / 220_000_000.0f));
        int overlayAlpha = Math.round((1.0f - openProgress) * 150.0f);
        if (overlayAlpha > 0) {
            g.fill(0, 0, width, height, (overlayAlpha << 24) | 0x000000);
        }
    }

    private void renderSidebar(GuiGraphics g, int accent) {
        txt(g, "ORCHESTRA", 15, 17, WHITE);
        txt(g, "CLIENT MENU", 15, 34, DIM);
        txt(g, "CATEGORIES", 15, 61, GREY);

        String[] categories = {"All modules", "Tools", "Cosmetics", "Interface", "Scripts"};
        String[] icons = {"◈", "⌘", "✧", "▣", "</>"};

        for (int i = 0; i < categories.length; i++) {
            int y = 82 + i * 36;
            boolean active = category == i;

            if (active) {
                round(g, 9, y - 6, 111, 29, 6, PANEL_SELECTED);
                round(g, 9, y - 2, 2, 21, 1, accent);
            } else {
                round(g, 9, y - 6, 111, 29, 6, 0x001B1723);
            }

            txt(g, icons[i], 17, y + 3, active ? accent : GREY);
            txt(g, categories[i], 35, y + 3, active ? WHITE : GREY);

            if (i < 4) {
                txt(g, String.valueOf(categoryCount(i)), 106, y + 3, active ? accent : DIM);
            } else {
                txt(g, String.valueOf(app.orchestra.client.scripting.ScriptManager.scriptFiles().size()), 106, y + 3, DIM);
            }

            int selectedCategory = i;
            registerHit(9, y - 6, 111, 29, () -> {
                if (selectedCategory == 4) {
                    Minecraft.getInstance().setScreen(new app.orchestra.client.scripting.ScriptEditorScreen(this));
                } else {
                    category = selectedCategory;
                    moduleScroll = 0;
                }
            });
        }

        rect(g, 14, 286, 101, 1, 0x554F455A);
        txt(g, "PROFILE", 15, 301, DIM);
        round(g, 15, 321, 29, 29, 15, 0xFF392B4B);
        String name = username();
        txt(g, name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT),
                25, 331, WHITE);
        txt(g, name, 51, 324, WHITE);
        txt(g, "CLIENT ACTIVE", 51, 339, 0xFFB69AD8);
        txt(g, "1.21.1  /  FABRIC", 15, 374, DIM);
    }

    private void renderModuleLibrary(GuiGraphics g, int accent, int mouseX, int mouseY) {
        txt(g, "MODULE LIBRARY", CONTENT_LEFT, 17, WHITE);
        txt(g, enabledCount() + " ENABLED", 337, 18, accent);

        round(g, CONTENT_LEFT, 39, CONTENT_RIGHT - CONTENT_LEFT, 29, 7, PANEL);
        outline(g, CONTENT_LEFT, 39, CONTENT_RIGHT - CONTENT_LEFT, 29, 0x665B4C6C);
        round(g, CONTENT_LEFT + 9, 48, 10, 10, 5, 0xFF393143);
        txt(g, searchFocused ? "| " + search
                        : (search.isEmpty() ? "⌕  Search modules" : search),
                CONTENT_LEFT + 27, 49, search.isEmpty() ? GREY : WHITE);
        registerHit(CONTENT_LEFT, 39, CONTENT_RIGHT - CONTENT_LEFT, 29,
                () -> searchFocused = true);

        int row = 0;
        for (Module module : MODULES) {
            if (!visible(module)) {
                continue;
            }

            int y = 81 + (row - moduleScroll) * 44;
            if (y >= 76 && y <= 344) {
                boolean active = selected == module;
                boolean enabled = module.enabled();

                boolean hovered = hit(lx(mouseX), ly(mouseY), CONTENT_LEFT, y, CONTENT_RIGHT - CONTENT_LEFT, 39);
                round(g, CONTENT_LEFT, y, CONTENT_RIGHT - CONTENT_LEFT, 39, 7,
                        active ? PANEL_SELECTED : hovered ? PANEL_HOVER : PANEL);
                if (active) {
                    outline(g, CONTENT_LEFT, y, CONTENT_RIGHT - CONTENT_LEFT, 39,
                            0xA66F5590);
                }

                round(g, CONTENT_LEFT + 10, y + 11, 17, 17, 6,
                        enabled ? 0xFF443354 : 0xFF302B38);
                round(g, CONTENT_LEFT + 15, y + 16, 7, 7, 4,
                        enabled ? accent : 0xFF6D6576);
                txt(g, module.name(), CONTENT_LEFT + 36, y + 8,
                        active || enabled ? WHITE : GREY);
                txt(g, module.category().toUpperCase(Locale.ROOT),
                        CONTENT_LEFT + 36, y + 23, DIM);

                round(g, CONTENT_RIGHT - 54, y + 10, 43, 19, 7,
                        enabled ? 0xFF3B2C4B : 0xFF292530);
                txt(g, enabled ? "ON" : "OFF", CONTENT_RIGHT - 44, y + 16,
                        enabled ? accent : DIM);

                registerHit(CONTENT_LEFT, y, CONTENT_RIGHT - CONTENT_LEFT - 58, 39, () -> {
                    if (selected != module) {
                        selected = module;
                        settingsScroll = 0;
                    }
                });
                registerHit(CONTENT_RIGHT - 58, y, 58, 39, () -> {
                    module.toggle();
                    OrchestraConfig.save();
                    selected = module;
                });
            }
            row++;
        }

        if (row == 0) {
            round(g, CONTENT_LEFT, 82, CONTENT_RIGHT - CONTENT_LEFT, 66, 8, PANEL);
            txt(g, "No modules found", CONTENT_LEFT + 14, 100, WHITE);
            txt(g, "Try another category or search.", CONTENT_LEFT + 14, 118, GREY);
        }

        txt(g, "CLICK A MODULE TO VIEW ITS SETTINGS", CONTENT_LEFT, 374, DIM);
    }

    private void renderSettings(GuiGraphics g, int accent) {
        txt(g, "MODULE SETTINGS", SETTINGS_LEFT, 17, WHITE);

        if (selected == null) {
            txt(g, "No module selected", SETTINGS_LEFT, 52, GREY);
            return;
        }

        round(g, SETTINGS_LEFT, 36, SETTINGS_RIGHT - SETTINGS_LEFT, 42, 8, PANEL);
        round(g, SETTINGS_LEFT + 10, 48, 17, 17, 6, 0xFF443354);
        round(g, SETTINGS_LEFT + 15, 53, 7, 7, 4, accent);
        txt(g, selected.name(), SETTINGS_LEFT + 36, 43, WHITE);
        txt(g, selected.category().toUpperCase(Locale.ROOT), SETTINGS_LEFT + 36, 59, DIM);

        settingsScroll = Math.min(settingsScroll, maxSettingsScroll());
        int settingY = 94 - settingsScroll;
        for (ModuleSetting setting : selected.settings()) {
            int rowHeight = settingHeight(setting);
            if (settingY < 84 || settingY + rowHeight > 294) {
                settingY += rowHeight;
                continue;
            }
            txt(g, setting.name().toUpperCase(Locale.ROOT), SETTINGS_LEFT + 7,
                    settingY, GREY);

            switch (setting.type()) {
                case TOGGLE -> {
                    boolean value = (Boolean) setting.value();
                    round(g, 690, settingY - 5, 38, 19, 10,
                            value ? accent : 0xFF514A5B);
                    round(g, value ? 710 : 692, settingY - 3, 15, 15, 8,
                            0xFFF8F5FA);
                    registerHit(686, settingY - 7, 46, 23, () -> {
                        setting.set(!(Boolean) setting.value());
                        OrchestraConfig.save();
                    });
                    settingY += 34;
                }
                case SLIDER -> {
                    double value = ((Number) setting.value()).doubleValue();
                    int left = 452;
                    int right = 724;
                    int barY = settingY + 17;
                    round(g, left, barY, right - left, 5, 3, 0xFF302A38);
                    int knob = left + (int) Math.round(
                            (value - setting.min()) / (setting.max() - setting.min())
                                    * (right - left));
                    round(g, left, barY, Math.max(1, knob - left), 5, 3, accent);
                    round(g, knob - 5, barY - 4, 10, 13, 5, 0xFFF4F0F8);
                    txt(g, String.format(Locale.ROOT, "%.2f", value), 681,
                            settingY - 1, WHITE);
                    registerHit(left, barY - 7, right - left, 19,
                            () -> draggingSlider = setting);
                    settingY += 48;
                }
                case MODE -> {
                    round(g, SETTINGS_LEFT + 7, settingY + 7,
                            SETTINGS_RIGHT - SETTINGS_LEFT - 14, 25, 6, PANEL);
                    txt(g, String.valueOf(setting.value()), SETTINGS_LEFT + 16,
                            settingY + 15, WHITE);
                    txt(g, "‹       ›", 686, settingY + 15, accent);
                    registerHit(SETTINGS_LEFT + 7, settingY + 7,
                            SETTINGS_RIGHT - SETTINGS_LEFT - 14, 25, () -> {
                                List<String> modes = setting.modes();
                                if (!modes.isEmpty()) {
                                    int modeIndex = modes.indexOf(setting.value());
                                    setting.set(modes.get((modeIndex + 1) % modes.size()));
                                    OrchestraConfig.save();
                                }
                            });
                    settingY += 42;
                }
                case COLOR -> {
                    int value = ((Number) setting.value()).intValue();
                    int[] colors = {0xFF9B68FF, 0xFFB36BFF, 0xFFE06BFF};
                    String[] names = {"Violet", "Lilac", "Pink"};

                    for (int i = 0; i < colors.length; i++) {
                        int bx = SETTINGS_LEFT + 7 + i * 96;
                        round(g, bx, settingY + 7, 87, 27, 6,
                                value == i ? 0xFF382A49 : PANEL);
                        round(g, bx + 8, settingY + 15, 11, 11, 6, colors[i]);
                        txt(g, names[i], bx + 25, settingY + 17,
                                value == i ? WHITE : GREY);
                        if (value == i) {
                            outline(g, bx, settingY + 7, 87, 27, 0xFFB69AD8);
                        }

                        int colorIndex = i;
                        registerHit(bx, settingY + 7, 87, 27, () -> {
                            setting.set(colorIndex);
                            OrchestraConfig.save();
                        });
                    }
                    settingY += 45;
                }
            }
        }

        rect(g, SETTINGS_LEFT + 7, 300, SETTINGS_RIGHT - SETTINGS_LEFT - 14,
                1, 0x554F455A);
        round(g, SETTINGS_LEFT + 7, 313, 139, 29, 7, PANEL_SELECTED);
        txt(g, "OPEN HUD EDITOR", SETTINGS_LEFT + 19, 323, WHITE);
        registerHit(SETTINGS_LEFT + 7, 313, 139, 29,
                () -> Minecraft.getInstance().setScreen(new HudEditorScreen(this)));

        round(g, SETTINGS_LEFT + 154, 313, 134, 29, 7, PANEL);
        txt(g, "RESET HUD POS", SETTINGS_LEFT + 166, 323, GREY);
        registerHit(SETTINGS_LEFT + 154, 313, 134, 29, ModuleManager::resetHudPositions);

        txt(g, "HUD POSITION", SETTINGS_LEFT + 7, 359, DIM);
        if (selected != null) {
            txt(g, "X " + OrchestraConfig.hudX(selected.name()) + "    Y "
                    + OrchestraConfig.hudY(selected.name()),
                    SETTINGS_LEFT + 105, 359, GREY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x();
        double y = event.y();
        int button = event.button();
        layout();
        if (button != 0) return super.mouseClicked(event, doubleClick);
        x = lx(x); y = ly(y); searchFocused = false;
        for (Hit area : hits) {
            if (hit(x, y, area.x(), area.y(), area.w(), area.h())) {
                area.action().run();
                if (draggingSlider != null) updateSlider(draggingSlider, x);
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (event.button() == 0 && draggingSlider != null) {
            updateSlider(draggingSlider, lx(event.x())); return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0 && draggingSlider != null) {
            updateSlider(draggingSlider, lx(event.x())); draggingSlider = null;
            OrchestraConfig.save(); return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
            double horizontalAmount, double verticalAmount) {
        layout();
        double x = lx(mouseX);
        double y = ly(mouseY);

        if (hit(x, y, SETTINGS_LEFT, 80, SETTINGS_RIGHT - SETTINGS_LEFT, 214)) {
            settingsScroll = Math.max(0, Math.min(maxSettingsScroll(),
                    settingsScroll - (int) Math.signum(verticalAmount) * 32));
            return true;
        }

        if (hit(x, y, CONTENT_LEFT, 75, CONTENT_RIGHT - CONTENT_LEFT, 278)) {
            int count = 0;
            for (Module module : MODULES) {
                if (visible(module)) {
                    count++;
                }
            }
            int maxScroll = Math.max(0, count - 6);
            moduleScroll = Math.max(0,
                    Math.min(maxScroll, moduleScroll - (int) Math.signum(verticalAmount)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int codePoint = event.codepoint();
        if (searchFocused && !Character.isISOControl(codePoint) && search.length() < 28) {
            search += event.codepointAsString(); moduleScroll = 0; return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        if (searchFocused && key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1); moduleScroll = 0; return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        OrchestraConfig.save();
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
