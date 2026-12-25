package app.orchestra.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class OrchestraScreen extends Screen {
    private enum Page { HOME, MODULES, HUD, VISUALS }
    private final Page page;
    private static final int PANEL=0xF014101F, ALT=0xE91D172A, TEXT=0xFFF1E9FA, MUTED=0xFFB6A8C8;
    public OrchestraScreen(){this(Page.HOME);}
    private OrchestraScreen(Page page){super(Component.literal("ORCHESTRA"));this.page=page;}
    private void go(Page p){Minecraft.getInstance().setScreen(new OrchestraScreen(p));}
    private void action(String label,int x,int y,int w,Runnable run){
        addRenderableWidget(Button.builder(Component.literal(label),b->run.run()).bounds(x,y,w,22).build());
    }
    private void toggle(String label,boolean on,int x,int y,Runnable run){
        action(label+(on?"    [ON]":"    [OFF]"),x,y,290,run);
    }
    private void update(Runnable change){change.run();OrchestraConfig.save();go(page);}
    @Override protected void init(){
        int l=Math.max(18,width/2-230),t=Math.max(24,height/2-145),cx=l+158;
        action("OVERVIEW",l+8,t+43,130,()->go(Page.HOME));
        action("MODULES",l+8,t+71,130,()->go(Page.MODULES));
        action("HUD EDITOR",l+8,t+99,130,()->go(Page.HUD));
        action("VISUALS",l+8,t+127,130,()->go(Page.VISUALS));
        action("CLOSE  [ESC]",l+8,t+184,130,this::onClose);
        switch(page){
            case HOME -> {
                action("OPEN MODULES",cx,t+77,290,()->go(Page.MODULES));
                action("CUSTOMIZE HUD",cx,t+107,290,()->go(Page.HUD));
                action("VISUAL SETTINGS",cx,t+137,290,()->go(Page.VISUALS));
            }
            case MODULES -> {
                toggle("Watermark",OrchestraConfig.watermark,cx,t+56,()->update(()->OrchestraConfig.watermark=!OrchestraConfig.watermark));
                toggle("Coordinates",OrchestraConfig.coordinates,cx,t+84,()->update(()->OrchestraConfig.coordinates=!OrchestraConfig.coordinates));
                toggle("FPS Counter",OrchestraConfig.fps,cx,t+112,()->update(()->OrchestraConfig.fps=!OrchestraConfig.fps));
                toggle("Sprint Status",OrchestraConfig.sprintStatus,cx,t+140,()->update(()->OrchestraConfig.sprintStatus=!OrchestraConfig.sprintStatus));
            }
            case HUD -> {
                action("MOVE LEFT",cx,t+58,140,()->update(()->OrchestraConfig.hudX=Math.max(0,OrchestraConfig.hudX-5)));
                action("MOVE RIGHT",cx+150,t+58,140,()->update(()->OrchestraConfig.hudX+=5));
                action("MOVE UP",cx,t+88,140,()->update(()->OrchestraConfig.hudY=Math.max(0,OrchestraConfig.hudY-5)));
                action("MOVE DOWN",cx+150,t+88,140,()->update(()->OrchestraConfig.hudY+=5));
                action("RESET POSITION",cx,t+118,290,()->update(()->{OrchestraConfig.hudX=12;OrchestraConfig.hudY=12;}));
            }
            case VISUALS -> {
                action("ACCENT: "+accentName(),cx,t+58,290,()->update(()->OrchestraConfig.accent=(OrchestraConfig.accent+1)%3));
                action("SAVE SETTINGS",cx,t+88,290,()->{OrchestraConfig.save();go(Page.VISUALS);});
            }
        }
    }
    private String accentName(){return switch(OrchestraConfig.accent){case 1->"LAVENDER";case 2->"MAGENTA";default->"VIOLET";};}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){
        int l=Math.max(18,width/2-230),t=Math.max(24,height/2-145),a=OrchestraConfig.accentColor();
        g.fill(0,0,width,height,0xB9080710);
        g.fill(l,t,l+470,t+290,PANEL);g.renderOutline(l,t,470,290,0xFF514064);g.fill(l,t,l+470,t+3,a);
        g.fill(l,t+32,l+145,t+290,ALT);g.fill(l+145,t+32,l+147,t+290,0xFF40334F);
        g.drawString(font,"ORCHESTRA",l+16,t+12,TEXT,false);
        g.drawString(font,"CLIENT  /  1.21.1",l+350,t+13,MUTED,false);
        g.drawString(font,"CONTROL CENTER",l+164,t+43,a,false);
        String heading=switch(page){case HOME->"WELCOME BACK";case MODULES->"CLIENT MODULES";case HUD->"HUD POSITION";case VISUALS->"VISUAL CONFIG";};
        g.drawString(font,heading,l+164,t+61,TEXT,false);
        if(page==Page.HOME){
            g.drawString(font,"A clean interface for your game.",l+174,t+177,MUTED,false);
            g.drawString(font,"Right Shift  /  Toggle menu",l+174,t+194,MUTED,false);
        }else if(page==Page.MODULES){
            g.drawString(font,"Enable only the HUD widgets you need.",l+174,t+178,MUTED,false);
        }else if(page==Page.HUD){
            g.drawString(font,"HUD X: "+OrchestraConfig.hudX+"    Y: "+OrchestraConfig.hudY,l+174,t+164,MUTED,false);
            g.drawString(font,"Changes save automatically.",l+174,t+181,MUTED,false);
        }else{
            g.drawString(font,"Accent: "+accentName(),l+174,t+132,MUTED,false);
            g.drawString(font,"Changes save automatically.",l+174,t+150,MUTED,false);
        }
        super.render(g,mx,my,delta);
    }
    @Override public void onClose(){OrchestraConfig.save();Minecraft.getInstance().setScreen(null);}
}