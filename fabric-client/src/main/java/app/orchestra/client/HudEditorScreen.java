package app.orchestra.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Full-screen, pixel-accurate editor for the live HUD group. */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private boolean dragging;
    private double dragOffsetX,dragOffsetY;

    public HudEditorScreen(Screen parent) {
        super(Component.literal("ORCHESTRA HUD EDITOR"));
        this.parent=parent;
    }

    @Override protected void init() {
        clampPosition();
    }

    private int[] bounds() {
        return OrchestraClient.hudBounds(Minecraft.getInstance(),true);
    }

    private void clampPosition() {
        int[] size=bounds();
        OrchestraConfig.hudX=clamp(OrchestraConfig.hudX,0,Math.max(0,width-size[0]));
        OrchestraConfig.hudY=clamp(OrchestraConfig.hudY,0,Math.max(0,height-size[1]));
        OrchestraConfig.save();
    }

    private int clamp(int value,int min,int max) {
        return Math.max(min,Math.min(max,value));
    }

    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float delta) {
        graphics.fill(0,0,width,height,0x9906040B);
        graphics.fill(12,12,210,39,0xD91B1723);
        graphics.drawString(font,"ORCHESTRA  /  HUD EDITOR",22,22,0xFFF4F0F8,false);
        graphics.fill(width-104,12,width-12,39,0xD91B1723);
        graphics.drawString(font,"DONE  [ESC]",width-94,22,0xFFBFA6E8,false);

        int[] size=bounds();
        if(size[0]>0&&size[1]>0) {
            OrchestraClient.renderHudForEditor(graphics);
            int x=OrchestraConfig.hudX,y=OrchestraConfig.hudY;
            int accent=OrchestraConfig.accentColor();
            graphics.fill(x,y,x+size[0],y+2,accent);
            graphics.fill(x,y+size[1]-2,x+size[0],y+size[1],accent);
            graphics.fill(x,y,x+2,y+size[1],accent);
            graphics.fill(x+size[0]-2,y,x+size[0],y+size[1],accent);
            graphics.drawString(font,"DRAG TO MOVE",x,y>18?y-12:y+size[1]+4,0xFFE9DDF7,false);
        } else {
            graphics.drawString(font,"Enable at least one HUD module to position it.",22,56,0xFFE9DDF7,false);
        }
        graphics.drawString(font,"Position: X "+OrchestraConfig.hudX+"  Y "+OrchestraConfig.hudY+"   •   Drag movement is 1:1",22,height-24,0xFFB8AFBF,false);
        super.render(graphics,mouseX,mouseY,delta);
    }

    @Override public boolean mouseClicked(double mouseX,double mouseY,int button) {
        if(button!=0)return super.mouseClicked(mouseX,mouseY,button);
        if(mouseX>=width-104&&mouseX<=width-12&&mouseY>=12&&mouseY<=39) {
            closeToParent();
            return true;
        }
        int[] size=bounds();
        int x=OrchestraConfig.hudX,y=OrchestraConfig.hudY;
        if(size[0]>0&&size[1]>0&&mouseX>=x&&mouseX<=x+size[0]&&mouseY>=y&&mouseY<=y+size[1]) {
            dragging=true;
            dragOffsetX=mouseX-x;
            dragOffsetY=mouseY-y;
            return true;
        }
        return true;
    }

    @Override public boolean mouseDragged(double mouseX,double mouseY,int button,double dragX,double dragY) {
        if(dragging&&button==0) {
            int[] size=bounds();
            OrchestraConfig.hudX=clamp((int)Math.round(mouseX-dragOffsetX),0,Math.max(0,width-size[0]));
            OrchestraConfig.hudY=clamp((int)Math.round(mouseY-dragOffsetY),0,Math.max(0,height-size[1]));
            return true;
        }
        return super.mouseDragged(mouseX,mouseY,button,dragX,dragY);
    }

    @Override public boolean mouseReleased(double mouseX,double mouseY,int button) {
        if(button==0&&dragging) {
            dragging=false;
            OrchestraConfig.save();
            return true;
        }
        return super.mouseReleased(mouseX,mouseY,button);
    }

    private void closeToParent() {
        dragging=false;
        OrchestraConfig.save();
        Minecraft.getInstance().setScreen(parent);
    }

    @Override public boolean keyPressed(int key,int scanCode,int modifiers) {
        if(key==GLFW.GLFW_KEY_ESCAPE) {
            closeToParent();
            return true;
        }
        return super.keyPressed(key,scanCode,modifiers);
    }

    @Override public void onClose() {
        closeToParent();
    }
}
