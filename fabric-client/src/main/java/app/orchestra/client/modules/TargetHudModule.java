package app.orchestra.client.modules;

import app.orchestra.client.Module;
import app.orchestra.client.OrchestraConfig;
import app.orchestra.client.OrchestraRender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
import net.minecraft.resources.ResourceLocation;
//?}
//?}

import java.util.Locale;

/** HUD for the last living entity directly attacked by the local player. */
public final class TargetHudModule extends Module {
    private static LivingEntity target;
    private static long lastHitAt;
    private static long lastFrameAt;
    private static long fadeOutAt;
    private static float visibility;
    private static float displayedHealth;
    private static boolean active;

    public TargetHudModule() {
        super(
                "Target HUD",
                "Shows health for the last entity you attacked.",
                "Interface",
                () -> OrchestraConfig.targetHud,
                value -> OrchestraConfig.targetHud = value,
                () -> OrchestraConfig.targetHudScale,
                value -> OrchestraConfig.targetHudScale = value,
                () -> OrchestraConfig.targetHudOpacity,
                value -> OrchestraConfig.targetHudOpacity = value,
                TargetHudModule::render,
                mc -> 140,
                40,
                (mc, preview) -> preview || hasDisplay(mc)
        );
    }

    public static void onAttack(Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        target = living;
        lastHitAt = System.currentTimeMillis();
        lastFrameAt = lastHitAt;
        fadeOutAt = 0L;
        displayedHealth = safeHealth(living);
        visibility = Math.max(visibility, 0.01f);
        active = true;
    }

    private static boolean hasDisplay(Minecraft mc) {
        return active || visibility > 0.001f;
    }

    private static boolean isValid(Minecraft mc, long now) {
        if (!active || target == null || mc.player == null) {
            return false;
        }
        if (now - lastHitAt > 3000L || target.level() != mc.player.level()) {
            return false;
        }
        return target.isAlive()
                && !target.isInvisible()
                && mc.player.distanceToSqr(target) <= 64.0
                && mc.player.hasLineOfSight(target);
    }

    private static void render(
            GuiGraphics graphics,
            Minecraft mc,
            int x,
            int y,
            int accent,
            boolean preview
    ) {
        long now = System.currentTimeMillis();
        long elapsed = Math.max(1L, Math.min(100L, now - lastFrameAt));
        lastFrameAt = now;

        if (!preview && target != null && target.isInvisible()) {
            target = null;
            active = false;
            visibility = 0.0f;
            displayedHealth = 0.0f;
            fadeOutAt = 0L;
            return;
        }
        boolean valid = !preview && isValid(mc, now);
        if (!preview) {
            if (!valid) {
                active = false;
                if (fadeOutAt == 0L) {
                    fadeOutAt = now;
                }
                visibility = Math.max(0.0f, visibility - elapsed / 200.0f);
            } else {
                fadeOutAt = 0L;
                visibility = Math.min(1.0f, visibility + elapsed / 200.0f);
                float health = safeHealth(target);
                float smoothing = 1.0f - (float) Math.exp(-elapsed / 115.0);
                displayedHealth += (health - displayedHealth) * smoothing;
            }
        }

        if (preview && target == null) {
            drawCard(graphics, mc, x, y, accent, 1.0f, "Example Target",
                    16.0f, 20.0f, null);
            return;
        }
        if (visibility <= 0.001f || target == null) {
            return;
        }

        float maxHealth = safeMaxHealth(target);
        float health = Math.max(0.0f, Math.min(maxHealth, displayedHealth));
        drawCard(
                graphics,
                mc,
                x,
                y,
                accent,
                visibility,
                target.getName().getString(),
                health,
                maxHealth,
                target instanceof AbstractClientPlayer player ? player : null
        );
    }

    private static float safeHealth(LivingEntity entity) {
        float health = entity.getHealth();
        return Float.isFinite(health) ? Math.max(0.0f, health) : 0.0f;
    }

    private static float safeMaxHealth(LivingEntity entity) {
        float maxHealth = entity.getMaxHealth();
        return Float.isFinite(maxHealth) && maxHealth > 0.0f ? maxHealth : 1.0f;
    }

    private static void drawCard(
            GuiGraphics g,
            Minecraft mc,
            int x,
            int y,
            int accent,
            float fade,
            String name,
            float health,
            float maxHealth,
            AbstractClientPlayer player
    ) {
        int opacity = Math.max(0, Math.min(255,
                Math.round(OrchestraConfig.targetHudOpacity * fade * 255.0f)));
        int background = (opacity << 24) | 0x00141020;
        int strong = withAlpha(0xFFF4F0F8, fade);
        int muted = withAlpha(0xFFB8AFBF, fade);
        int accentFade = withAlpha(accent, fade);

        OrchestraRender.shadow(g, x, y, 140, 40, 4,
                withAlpha(0x66000000, fade));
        OrchestraRender.roundedRect(g, x, y, 140, 40, 7, background);
        OrchestraRender.outline(g, x, y, 140, 40,
                withAlpha(0x805E477A, fade));
        OrchestraRender.roundedRect(g, x + 1, y + 1, 2, 38, 1, accentFade);

        OrchestraRender.roundedRect(g, x + 8, y + 8, 24, 24, 5,
                withAlpha(0xFF30263D, fade));
        if (player != null) {
            //? if >=1.21.11 {
            Identifier skin = player.getSkin().texture();
//?} else {
            ResourceLocation skin = player.getSkin().texture();
//?}
            g.blit(skin, x + 8, y + 8, 8, 8, 8, 8, 64, 64);
            g.blit(skin, x + 8, y + 8, 40, 8, 8, 8, 64, 64);
        } else {
            g.drawString(mc.font, "✦", x + 15, y + 15, accentFade, false);
        }

        String fittedName = mc.font.plainSubstrByWidth(name, 88);
        if (!fittedName.equals(name)) {
            while (!fittedName.isEmpty()
                    && mc.font.width(fittedName + "…") > 88) {
                fittedName = fittedName.substring(0, fittedName.length() - 1);
            }
            fittedName += "…";
        }
        g.drawString(mc.font, fittedName, x + 39, y + 6, strong, false);

        int barX = x + 39;
        int barY = y + 21;
        int barWidth = 91;
        OrchestraRender.roundedRect(g, barX, barY, barWidth, 5, 2,
                withAlpha(0xFF302A38, fade));
        float ratio = maxHealth > 0.0f
                ? Mth.clamp(health / maxHealth, 0.0f, 1.0f)
                : 0.0f;
        int fillWidth = Math.round(barWidth * ratio);
        if (fillWidth > 0) {
            OrchestraRender.roundedRect(g, barX, barY, fillWidth, 5, 2, accentFade);
        }

        String healthText = String.format(Locale.ROOT, "%.1f / %.1f", health, maxHealth);
        g.drawString(mc.font, healthText, barX, y + 29, muted, false);
    }

    private static int withAlpha(int color, float alpha) {
        int sourceAlpha = (color >>> 24) & 255;
        int resultAlpha = Math.max(0, Math.min(255,
                Math.round(sourceAlpha * Mth.clamp(alpha, 0.0f, 1.0f))));
        return (color & 0x00FFFFFF) | (resultAlpha << 24);
    }
}
