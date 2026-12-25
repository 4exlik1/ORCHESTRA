package app.orchestra.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * ORCHESTRA's in-game control center.
 * All controls in this screen modify the persisted client HUD configuration.
 */
public final class OrchestraScreen extends Screen {
    private enum Page { HOME, MODULES, HUD, VISUALS }

    private final Page page;
    private static final int PANEL = 0xF012101C;
    private static final int SIDEBAR = 0xF51A1525;
    private static final int CARD = 0xE91D1729;
    private static final int CARD_HOVER = 0xFF292039;
    private static final int TEXT = 0xFFF4EFFA;
    private static final int MUTED = 0xFFB5A9C6;
    private int left, top, contentX, contentW;

    public OrchestraScreen() { this(Page.HOME); }

    private OrchestraScreen(Page page) {
        super(Component.literal("ORCHESTRA"));
        this.page = page;
    }

    private void navigate(Page next) {
        Minecraft.getInstance().setScreen(new OrchestraScreen(next));
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
            .bounds(x, y, w, 24).build());
    }

    private void toggle(String label, boolean enabled, int x, int y, int w, Runnable action) {
        button((enabled ? "●  " : "○  ") + label + (enabled ? "     ON" : "     OFF"),
            x, y, w, action);
    }

    private void change(Runnable mutation) {
        mutation.run();
        OrchestraConfig.save();
        navigate(page);
    }

    private String accentName() {
        return switch (OrchestraConfig.accent) {
            case 1 -> "LAVENDER";
            case 2 -> "MAGENTA";
            default -> "VIOLET";
        };
    }

    @Override
    protected void init() {
        left = Math.max(12, (width - 540) / 2);
        top = Math.max(12, (height - 350) / 2);
        contentX = left + 158;
        contentW = 366;

        button("⌂   OVERVIEW", left + 12, top + 58, 130, () -> navigate(Page.HOME));
        button("▦   MODULES", left + 12, top + 91, 130, () -> navigate(Page.MODULES));
        button("▣   HUD EDITOR", left + 12, top + 124, 130, () -> navigate(Page.HUD));
        button("◈   VISUALS", left + 12, top + 157, 130, () -> navigate(Page.VISUALS));
        button("✕   CLOSE", left + 12, top + 298, 130, this::onClose);

        switch (page) {
            case HOME -> {
                button("OPEN MODULES  →", contentX + 8, top + 220, 166, () -> navigate(Page.MODULES));
                button("CUSTOMIZE HUD  →", contentX + 190, top + 220, 166, () -> navigate(Page.HUD));
            }
            case MODULES -> {
                int y1 = top + 112, y2 = top + 174;
                int w = 170;
                toggle("Watermark", OrchestraConfig.watermark, contentX + 8, y1, w,
                    () -> change(() -> OrchestraConfig.watermark = !OrchestraConfig.watermark));
                toggle("Coordinates", OrchestraConfig.coordinates, contentX + 188, y1, w,
                    () -> change(() -> OrchestraConfig.coordinates = !OrchestraConfig.coordinates));
                toggle("FPS Counter", OrchestraConfig.fps, contentX + 8, y2, w,
                    () -> change(() -> OrchestraConfig.fps = !OrchestraConfig.fps));
                toggle("Sprint Status", OrchestraConfig.sprintStatus, contentX + 188, y2, w,
                    () -> change(() -> OrchestraConfig.sprintStatus = !OrchestraConfig.sprintStatus));
            }
            case HUD -> {
                int w = 170;
                button("←  MOVE LEFT", contentX + 8, top + 142, w, () ->
                    change(() -> OrchestraConfig.hudX = Math.max(0, OrchestraConfig.hudX - 5)));
                button("MOVE RIGHT  →", contentX + 188, top + 142, w, () ->
                    change(() -> OrchestraConfig.hudX = Math.min(5000, OrchestraConfig.hudX + 5)));
                button("↑  MOVE UP", contentX + 8, top + 174, w, () ->
                    change(() -> OrchestraConfig.hudY = Math.max(0, OrchestraConfig.hudY - 5)));
                button("MOVE DOWN  ↓", contentX + 188, top + 174, w, () ->
                    change(() -> OrchestraConfig.hudY = Math.min(5000, OrchestraConfig.hudY + 5)));
                button("RESET HUD POSITION", contentX + 8, top + 220, 350, () ->
                    change(() -> { OrchestraConfig.hudX = 12; OrchestraConfig.hudY = 12; }));
            }
            case VISUALS -> {
                button("VIOLET  ·  #9B68FF", contentX + 8, top + 130, 170,
                    () -> change(() -> OrchestraConfig.accent = 0));
                button("LAVENDER  ·  #B36BFF", contentX + 188, top + 130, 170,
                    () -> change(() -> OrchestraConfig.accent = 1));
                button("MAGENTA  ·  #E06BFF", contentX + 8, top + 164, 170,
                    () -> change(() -> OrchestraConfig.accent = 2));
                button("SAVE SETTINGS", contentX + 188, top + 164, 170, () -> {
                    OrchestraConfig.save();
                    navigate(Page.VISUALS);
                });
            }
        }
    }

    private void card(GuiGraphics g, int x, int y, int w, int h, int accent) {
        g.fill(x, y, x + w, y + h, CARD);
        g.fill(x, y, x + 2, y + h, accent);
        g.renderOutline(x, y, w, h, 0x805B496F);
    }

    private String pageTitle() {
        return switch (page) {
            case HOME -> "YOUR CLIENT AT A GLANCE";
            case MODULES -> "HUD MODULES";
            case HUD -> "HUD LAYOUT";
            case VISUALS -> "APPEARANCE";
        };
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int accent = OrchestraConfig.accentColor();
        g.fill(0, 0, width, height, 0xB9080710);
        g.fill(left, top, left + 540, top + 350, PANEL);
        g.renderOutline(left, top, 540, 350, 0xFF514064);
        g.fill(left, top, left + 540, top + 3, accent);
        g.fill(left, top + 34, left + 150, top + 350, SIDEBAR);
        g.fill(left + 149, top + 34, left + 151, top + 350, 0xFF40334F);

        g.drawString(font, "ORCHESTRA", left + 16, top + 13, TEXT, false);
        g.drawString(font, "CLIENT  /  1.21.1", left + 410, top + 14, MUTED, false);
        g.drawString(font, "CONTROL CENTER", left + 16, top + 43, accent, false);
        g.drawString(font, pageTitle(), contentX + 8, top + 55, TEXT, false);

        switch (page) {
            case HOME -> {
                card(g, contentX + 8, top + 82, 350, 62, accent);
                g.drawString(font, "WELCOME TO ORCHESTRA", contentX + 20, top + 96, TEXT, false);
                g.drawString(font, "Your client. Your layout. Your style.", contentX + 20, top + 116, MUTED, false);
                card(g, contentX + 8, top + 154, 168, 54, accent);
                card(g, contentX + 190, top + 154, 168, 54, accent);
                g.drawString(font, "ACTIVE HUD", contentX + 20, top + 166, MUTED, false);
                g.drawString(font, enabledCount() + " / 4 MODULES", contentX + 20, top + 185, TEXT, false);
                g.drawString(font, "ACCENT", contentX + 202, top + 166, MUTED, false);
                g.drawString(font, accentName(), contentX + 202, top + 185, accent, false);
                g.drawString(font, "Right Shift  ·  Open / close menu", contentX + 12, top + 265, MUTED, false);
            }
            case MODULES -> {
                g.drawString(font, "Toggle the information shown on your screen.", contentX + 8, top + 82, MUTED, false);
                card(g, contentX + 8, top + 104, 170, 56, accent);
                card(g, contentX + 188, top + 104, 170, 56, accent);
                card(g, contentX + 8, top + 166, 170, 56, accent);
                card(g, contentX + 188, top + 166, 170, 56, accent);
                g.drawString(font, "BRANDING", contentX + 18, top + 112, MUTED, false);
                g.drawString(font, "POSITION", contentX + 198, top + 112, MUTED, false);
                g.drawString(font, "PERFORMANCE", contentX + 18, top + 174, MUTED, false);
                g.drawString(font, "MOVEMENT", contentX + 198, top + 174, MUTED, false);
            }
            case HUD -> {
                g.drawString(font, "Move the HUD stack in 5-pixel steps.", contentX + 8, top + 82, MUTED, false);
                card(g, contentX + 8, top + 104, 350, 28, accent);
                g.drawString(font, "CURRENT POSITION     X: " + OrchestraConfig.hudX
                    + "     Y: " + OrchestraConfig.hudY, contentX + 18, top + 114, TEXT, false);
                card(g, contentX + 8, top + 260, 350, 36, accent);
                g.drawString(font, "Preview position is saved automatically.", contentX + 18, top + 273, MUTED, false);
            }
            case VISUALS -> {
                g.drawString(font, "Choose the accent used by panels and HUD widgets.", contentX + 8, top + 82, MUTED, false);
                card(g, contentX + 8, top + 104, 350, 84, accent);
                g.fill(contentX + 22, top + 120, contentX + 48, top + 146, accent);
                g.drawString(font, "ACTIVE ACCENT", contentX + 60, top + 120, MUTED, false);
                g.drawString(font, accentName(), contentX + 60, top + 139, TEXT, false);
            }
        }

        super.render(g, mouseX, mouseY, delta);
    }

    private int enabledCount() {
        int count = 0;
        if (OrchestraConfig.watermark) count++;
        if (OrchestraConfig.coordinates) count++;
        if (OrchestraConfig.fps) count++;
        if (OrchestraConfig.sprintStatus) count++;
        return count;
    }

    @Override
    public void onClose() {
        OrchestraConfig.save();
        Minecraft.getInstance().setScreen(null);
    }
}
