package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.OrchestraClient;
import app.orchestra.client.OrchestraConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;

/** Displays active potion effects and their remaining duration. */
public final class PotionHudModule extends Module {
    private static final int WIDTH = 150;
    private static final int HEIGHT = 66;
    private static final int MAX_EFFECTS = 4;

    public PotionHudModule() {
        super(
                "Potion HUD",
                "Displays active effects and their remaining duration.",
                "Interface",
                () -> OrchestraConfig.potionHud,
                value -> OrchestraConfig.potionHud = value,
                () -> OrchestraConfig.potionHudScale,
                value -> OrchestraConfig.potionHudScale = value,
                () -> OrchestraConfig.potionHudOpacity,
                value -> OrchestraConfig.potionHudOpacity = value,
                PotionHudModule::render,
                mc -> WIDTH,
                HEIGHT,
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
        OrchestraClient.panel(graphics, x, y, WIDTH, HEIGHT, accent,
                OrchestraConfig.potionHudOpacity);
        graphics.drawString(client.font, "Effects", x + 7, y + 5, 0xFFF4F0F8, false);

        List<MobEffectInstance> effects = new ArrayList<>();
        if (client.player != null) {
            effects.addAll(client.player.getActiveEffects());
        }
        effects.sort(Comparator.comparingInt(MobEffectInstance::getDuration));

        if (preview && effects.isEmpty()) {
            graphics.drawString(client.font, "Speed II", x + 7, y + 20, 0xFFF4F0F8, false);
            graphics.drawString(client.font, "1:24", x + WIDTH - 34, y + 20, 0xFFBDB5C8, false);
            graphics.drawString(client.font, "Strength", x + 7, y + 33, 0xFFF4F0F8, false);
            graphics.drawString(client.font, "0:42", x + WIDTH - 34, y + 33, 0xFFBDB5C8, false);
            return;
        }

        if (effects.isEmpty()) {
            graphics.drawString(client.font, "No active effects", x + 7, y + 31,
                    0xFFBDB5C8, false);
            return;
        }

        int visible = Math.min(MAX_EFFECTS, effects.size());
        for (int index = 0; index < visible; index++) {
            MobEffectInstance effect = effects.get(index);
            String name = effect.getEffect().value().getDisplayName().getString();
            if (effect.getAmplifier() > 0) {
                name += " " + roman(effect.getAmplifier() + 1);
            }
            int rowY = y + 20 + index * 11;
            graphics.drawString(client.font, name, x + 7, rowY, 0xFFF4F0F8, false);
            String duration = effect.isInfiniteDuration()
                    ? "∞"
                    : formatDuration(effect.getDuration());
            int durationX = x + WIDTH - 7 - client.font.width(duration);
            graphics.drawString(client.font, duration, durationX, rowY, 0xFFBDB5C8, false);
        }
    }

    private static String formatDuration(int ticks) {
        int seconds = Math.max(0, ticks) / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private static String roman(int level) {
        return switch (level) {
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            case 10 -> "X";
            default -> Integer.toString(level);
        };
    }
}
