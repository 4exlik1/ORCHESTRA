package app.orchestra.client;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
//? if >=1.21.11 {
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
//?} else {
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
//?}
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import app.orchestra.client.modules.BetterMinecraftModule;
import org.lwjgl.glfw.GLFW;
public final class OrchestraClient implements ClientModInitializer {
    private static KeyMapping openMenu;
    private static KeyMapping zoomKey;
    @Override
    public void onInitializeClient() {
        OrchestraConfig.load();
        app.orchestra.client.accounts.LocalAccountManager.initialize(Minecraft.getInstance());
        ModuleManager.loadScripts();
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
        "key.orchestra.open_menu", InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.misc"
        ));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.orchestra.zoom", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_C, "key.categories.misc"
        ));
        AttackEntityCallback.EVENT.register((player, world, hand, target, hitResult) -> {
            Minecraft mc = Minecraft.getInstance();
            if (world.isClientSide && player == mc.player) {
                if (OrchestraConfig.targetHud) {
                    app.orchestra.client.modules.TargetHudModule.onAttack(target);
                }
                app.orchestra.client.modules.HitParticlesModule.onAttack(player, target);
                if (OrchestraConfig.targetMarker) {
                    app.orchestra.client.modules.TargetMarkerModule.onAttack(target);
                }
            }
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            app.orchestra.client.modules.CpsModule.tick(client);
            app.orchestra.client.modules.JumpCirclesModule.tick(client);
            app.orchestra.client.modules.TrailsModule.tick(client);
            BetterMinecraftModule.tickZoom(client, zoomKey.consumeClick(), zoomKey.isDown());
            while (openMenu.consumeClick()) {
                Minecraft mc = Minecraft.getInstance();
                mc.setScreen(mc.screen instanceof OrchestraScreen ? null : new OrchestraScreen());
            }
        });
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> renderHud(graphics));
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            app.orchestra.client.modules.TargetMarkerModule.renderWorld(context);
            app.orchestra.client.modules.JumpCirclesModule.renderWorld(context);
            app.orchestra.client.modules.TrailsModule.renderWorld(context);
            app.orchestra.client.modules.HitParticlesModule.renderWorld(context);
        });
    }
    private static void renderHud(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        drawHud(graphics, false);
        app.orchestra.client.modules.CustomCrosshairModule.render(graphics, mc);
    }
    static void renderHudForEditor(GuiGraphics graphics) {
        drawHud(graphics, true);
    }
    private static void drawHud(GuiGraphics graphics, boolean editorPreview) {
        ModuleManager.renderHud(graphics, Minecraft.getInstance(), editorPreview);
    }
    static void panel(GuiGraphics g,int x,int y,int w,int h,int accent) {
        panel(g,x,y,w,h,accent,0.82f);
    }
    public static void panel(GuiGraphics g,int x,int y,int w,int h,int accent,float opacity) {
        OrchestraRender.shadow(g,x,y,w,h,3,0x66000000);
        int alpha=Math.max(0,Math.min(255,Math.round(opacity*255f)));
        OrchestraRender.roundedRect(g,x,y,w,h,4,(alpha<<24)|0x00141020);
        OrchestraRender.rect(g,x,y,2,h,accent);
        OrchestraRender.outline(g,x,y,w,h,0x805E477A);
    }
}
