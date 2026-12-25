package app.orchestra.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Animated, searchable ORCHESTRA ClickGUI. */
public final class OrchestraScreen extends Screen {
    private enum Page { MODULES, HUD, VISUALS }
    private Page page = Page.MODULES;
    private String search = "";
    private int left, top;
    private float open = 0f;
    private boolean searchFocused = false, draggingHud = false;
    private double dragOffsetX, dragOffsetY;
    private int selectedAccent = 0;
    private static final int TEXT=0xFFF4EFFA, MUTED=0xFFB8ADC8, BG=0xF5100D19, CARD=0xE91D1729;

    public OrchestraScreen() { super(Component.literal("ORCHESTRA ClickGUI")); }

    @Override protected void init() {
        left=Math.max(8,(width-610)/2);
        top=Math.max(8,(height-390)/2);
        open=0f;
    }

    @Override public void tick() { if(open<1f) open=Math.min(1f,open+0.12f); }

    private int accent() { return OrchestraConfig.accentColor(); }
    private void save(Runnable r) { r.run(); OrchestraConfig.save(); }
    private boolean inside(double mx,double my,int x,int y,int w,int h) {
        return mx>=x && mx<=x+w && my>=y && my<=y+h;
    }
    private void panel(GuiGraphics g,int x,int y,int w,int h,int color) {
        OrchestraRender.shadow(g,x,y,w,h,5,0x88000000);
        OrchestraRender.roundedRect(g,x,y,w,h,7,color);
        OrchestraRender.outline(g,x,y,w,h,0x805B496F);
    }
    private void text(GuiGraphics g,String s,int x,int y,int color) {
        OrchestraRender.text(g,font,s,x,y,color);
    }

    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        int a=accent();
        g.fill(0,0,width,height,0xB9080710);
        int slide=(int)((1f-open)*24);
        int x=left, y=top+slide;
        OrchestraRender.shadow(g,x,y,610,390,12,0xCC000000);
        OrchestraRender.roundedRect(g,x,y,610,390,10,BG);
        OrchestraRender.outline(g,x,y,610,390,0xFF59436E);
        OrchestraRender.horizontalGradient(g,x,y,610,3,0xFF7950D8,a);
        g.fill(x,y+3,x+150,y+390,0xF4191423);
        text(g,"ORCHESTRA",x+18,y+15,TEXT);
        text(g,"1.21.1  /  CLIENT",x+475,y+16,MUTED);
        text(g,"CLICKGUI",x+18,y+43,a);

        String[] nav={"MODULES","HUD EDITOR","VISUALS"};
        Page[] pages=Page.values();
        for(int i=0;i<nav.length;i++){
            int ny=y+75+i*39;
            boolean active=page==pages[i];
            OrchestraRender.roundedRect(g,x+9,ny,132,30,5,active?0xFF302341:0x70221B2D);
            if(active) g.fill(x+9,ny,x+12,ny+30,a);
            text(g,nav[i],x+21,ny+11,active?TEXT:MUTED);
        }
        text(g,"RIGHT SHIFT",x+19,y+346,MUTED);
        text(g,"ORCHESTRA CLIENT",x+18,y+370,0xFF766B82);

        int cx=x+166;
        if(page==Page.MODULES){
            text(g,"MODULES",cx,y+48,TEXT);
            text(g,"HUD / INFORMATION",cx+105,y+49,a);
            OrchestraRender.roundedRect(g,cx,y+70,428,28,6,0xFF211A2C);
            OrchestraRender.outline(g,cx,y+70,428,28,0xFF514064);
            text(g,(searchFocused?"| ":"⌕  ")+(search.isEmpty()?"Search modules...":search),cx+10,y+80,search.isEmpty()?MUTED:TEXT);
            String[] names={"Watermark","Coordinates","FPS Counter","Sprint Status"};
            String[] desc={"ORCHESTRA client branding","Player XYZ position","Live frames per second","Shows sprint state"};
            boolean[] enabled={OrchestraConfig.watermark,OrchestraConfig.coordinates,OrchestraConfig.fps,OrchestraConfig.sprintStatus};
            for(int i=0;i<4;i++){
                if(!search.isEmpty()&&!names[i].toLowerCase().contains(search.toLowerCase())) continue;
                int col=i%2,row=i/2, bx=cx+col*218,by=y+113+row*105;
                boolean hover=inside(mx,my,bx,by,204,88);
                panel(g,bx,by,204,88,hover?0xFF2C223A:CARD);
                g.fill(bx,by,bx+3,by+88,a);
                text(g,names[i],bx+13,by+15,TEXT);
                text(g,desc[i],bx+13,by+34,MUTED);
                int sx=bx+151,sy=by+58;
                g.fill(sx,sy,sx+40,sy+18,enabled[i]?a:0xFF51475B);
                g.fill(sx+(enabled[i]?23:2),sy+2,sx+(enabled[i]?37:16),sy+16,0xFFFFFFFF);
                text(g,enabled[i]?"ON":"OFF",bx+13,by+62,enabled[i]?a:MUTED);
            }
            text(g,"Click a card to toggle its HUD feature.",cx,y+334,MUTED);
        } else if(page==Page.HUD) {
            text(g,"HUD EDITOR",cx,y+48,TEXT);
            text(g,"Drag the preview to position the live HUD",cx,y+76,MUTED);
            int px=cx, py=y+94, pw=428, ph=172;
            panel(g,px,py,pw,ph,0xFF17121F);
            text(g,"SCREEN PREVIEW",px+10,py+9,0xFF8F829F);
            double sx=pw/(double)Math.max(1,width), sy=(ph-28)/(double)Math.max(1,height);
            int hx=px+8+(int)(OrchestraConfig.hudX*sx), hy=py+25+(int)(OrchestraConfig.hudY*sy);
            hx=Math.max(px+5,Math.min(px+pw-116,hx)); hy=Math.max(py+22,Math.min(py+ph-40,hy));
            boolean hoverHud=inside(mx,my,hx,hy,108,25);
            OrchestraRender.roundedRect(g,hx,hy,108,25,5,hoverHud?a:0xFF342744);
            OrchestraRender.rect(g,hx,hy,3,25,a);
            text(g,"ORCHESTRA HUD",hx+10,hy+9,TEXT);
            text(g,"X  "+OrchestraConfig.hudX+"     Y  "+OrchestraConfig.hudY,cx+8,y+282,TEXT);
            text(g,"Drag the preview; release to save.",cx+8,y+305,MUTED);
            text(g,"RESET POSITION",cx+8,y+337,a);
        } else {
            text(g,"VISUAL STYLE",cx,y+48,TEXT);
            text(g,"Choose the main interface accent",cx,y+76,MUTED);
            String[] names={"VIOLET","LAVENDER","MAGENTA"};
            int[] colors={0xFF9B68FF,0xFFB36BFF,0xFFE06BFF};
            for(int i=0;i<3;i++){
                int bx=cx+i*145,by=y+112;
                panel(g,bx,by,132,90,OrchestraConfig.accent==i?0xFF302341:CARD);
                g.fill(bx+12,by+13,bx+120,by+18,colors[i]);
                text(g,names[i],bx+12,by+39,TEXT);
                text(g,OrchestraConfig.accent==i?"SELECTED":"CLICK TO APPLY",bx+12,by+61,MUTED);
            }
            text(g,"Theme is applied to the menu and HUD.",cx,y+230,MUTED);
        }
        super.render(g,mx,my,delta);
    }

    @Override public boolean mouseClicked(double mx,double my,int button) {
        if(button!=0) return super.mouseClicked(mx,my,button);
        int x=left,y=top;
        if(inside(mx,my,x+9,y+75,132,30)){page=Page.MODULES;searchFocused=false;return true;}
        if(inside(mx,my,x+9,y+114,132,30)){page=Page.HUD;searchFocused=false;return true;}
        if(inside(mx,my,x+9,y+153,132,30)){page=Page.VISUALS;searchFocused=false;return true;}
        int cx=x+166;
        if(page==Page.MODULES){
            searchFocused=inside(mx,my,cx,y+70,428,28);
            if(searchFocused) return true;
            String[] names={"Watermark","Coordinates","FPS Counter","Sprint Status"};
            for(int i=0;i<4;i++){
                if(!search.isEmpty()&&!names[i].toLowerCase().contains(search.toLowerCase())) continue;
                int bx=cx+(i%2)*218,by=y+113+(i/2)*105;
                if(inside(mx,my,bx,by,204,88)){
                    final int n=i;
                    save(()->{switch(n){case 0->OrchestraConfig.watermark=!OrchestraConfig.watermark;case 1->OrchestraConfig.coordinates=!OrchestraConfig.coordinates;case 2->OrchestraConfig.fps=!OrchestraConfig.fps;case 3->OrchestraConfig.sprintStatus=!OrchestraConfig.sprintStatus;}});
                    return true;
                }
            }
        } else if(page==Page.HUD){
            int px=cx, py=y+94, pw=428, ph=172;
            double sx=pw/(double)Math.max(1,width), sy=(ph-28)/(double)Math.max(1,height);
            int hx=px+8+(int)(OrchestraConfig.hudX*sx), hy=py+25+(int)(OrchestraConfig.hudY*sy);
            hx=Math.max(px+5,Math.min(px+pw-116,hx)); hy=Math.max(py+22,Math.min(py+ph-40,hy));
            if(inside(mx,my,hx,hy,108,25)){draggingHud=true;dragOffsetX=mx-hx;dragOffsetY=my-hy;return true;}
            if(inside(mx,my,cx+8,y+325,150,28)){save(()->{OrchestraConfig.hudX=12;OrchestraConfig.hudY=12;});return true;}
        } else {
            for(int i=0;i<3;i++) if(inside(mx,my,cx+i*145,y+112,132,90)){
                final int n=i; save(()->OrchestraConfig.accent=n); return true;
            }
        }
        return true;
    }

    @Override public boolean charTyped(char c,int modifiers) {
        if(page==Page.MODULES && searchFocused && !Character.isISOControl(c) && search.length()<24){search+=c;return true;}
        return super.charTyped(c,modifiers);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if(key==GLFW.GLFW_KEY_ESCAPE){onClose();return true;}
        if(page==Page.MODULES && searchFocused && key==GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()){
            search=search.substring(0,search.length()-1);return true;
        }
        return super.keyPressed(key,scan,modifiers);
    }
    @Override public boolean mouseDragged(double mx,double my,int button,double dragX,double dragY) {
        if(draggingHud && button==0) {
            int px=left+166, py=top+94, pw=428, ph=172;
            double sx=pw/(double)Math.max(1,width), sy=(ph-28)/(double)Math.max(1,height);
            int previewX=(int)(mx-dragOffsetX), previewY=(int)(my-dragOffsetY);
            OrchestraConfig.hudX=Math.max(0,Math.min(5000,(int)((previewX-px-8)/Math.max(0.0001,sx))));
            OrchestraConfig.hudY=Math.max(0,Math.min(5000,(int)((previewY-py-25)/Math.max(0.0001,sy))));
            return true;
        }
        return super.mouseDragged(mx,my,button,dragX,dragY);
    }
    @Override public boolean mouseReleased(double mx,double my,int button) {
        if(button==0 && draggingHud){draggingHud=false;OrchestraConfig.save();return true;}
        return super.mouseReleased(mx,my,button);
    }
    @Override public void onClose(){draggingHud=false;OrchestraConfig.save();Minecraft.getInstance().setScreen(null);}
}