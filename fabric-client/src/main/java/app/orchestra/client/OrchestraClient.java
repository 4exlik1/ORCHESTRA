package app.orchestra.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

public final class OrchestraClient implements ClientModInitializer {
    private static KeyMapping openMenu;

    @Override
    public void onInitializeClient() {
        OrchestraConfig.load();
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.orchestra.open_menu", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.misc"
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.consumeClick()) {
                Minecraft mc = Minecraft.getInstance();
                mc.setScreen(mc.screen instanceof OrchestraScreen ? null : new OrchestraScreen());
            }
        });
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> renderHud(graphics));
    }

    private static void renderHud(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        int x=OrchestraConfig.hudX, y=OrchestraConfig.hudY, accent=OrchestraConfig.accentColor(), line=0;
        if (OrchestraConfig.watermark) {
            panel(graphics,x,y,132,22,accent);
            graphics.drawString(mc.font,"ORCHESTRA",x+8,y+7,0xFFF4E9FF,false);
            graphics.drawString(mc.font,"CLIENT",x+91,y+7,accent,false);
            line++;
        }
        if (OrchestraConfig.coordinates) {
            String s=String.format("X %d   Y %d   Z %d",mc.player.getBlockX(),mc.player.getBlockY(),mc.player.getBlockZ());
            panel(graphics,x,y+line*25,mc.font.width(s)+16,20,accent);
            graphics.drawString(mc.font,s,x+8,y+line*25+6,0xFFE9E2F2,false); line++;
        }
        if (OrchestraConfig.fps) {
            String s="FPS  "+mc.getFps(); panel(graphics,x,y+line*25,mc.font.width(s)+16,20,accent);
            graphics.drawString(mc.font,s,x+8,y+line*25+6,0xFFE9E2F2,false); line++;
        }
        if (OrchestraConfig.sprintStatus && mc.player.isSprinting()) {
            String s="SPRINT  ACTIVE"; panel(graphics,x,y+line*25,mc.font.width(s)+16,20,accent);
            graphics.drawString(mc.font,s,x+8,y+line*25+6,0xFFE9E2F2,false);
        }
    }
    private static void panel(GuiGraphics g,int x,int y,int w,int h,int accent) {
        OrchestraRender.shadow(g,x,y,w,h,3,0x66000000);
        OrchestraRender.roundedRect(g,x,y,w,h,4,0xD9141020);
        OrchestraRender.rect(g,x,y,2,h,accent);
        OrchestraRender.outline(g,x,y,w,h,0x805E477A);
    }
}