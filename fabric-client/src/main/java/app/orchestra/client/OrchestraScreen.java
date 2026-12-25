package app.orchestra.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** ORCHESTRA cyber/violet in-game ClickGUI. */
public final class OrchestraScreen extends Screen {
    private enum Page { MODULES, HUD, THEME }
    private enum ModuleFilter { ALL, HUD, INFO }
    private ModuleFilter moduleFilter = ModuleFilter.ALL;
    private Page page = Page.MODULES;
    private String search = "";
    private int left, top, ticks, slideOffset;
    private float uiScale = 1f;
    private double uiOffsetX, uiOffsetY;
    private float open = 0f;
    private boolean searchFocused, draggingHud;
    private double dragOffsetX, dragOffsetY;

    private static final int TEXT=0xFFF5F0FC, MUTED=0xFFB7ADC6;
    private static final int BG=0xFF100D19, CARD=0xFF1D1728, CARD_HOVER=0xFF292035;
    private static final String[] MODULES={"Watermark","Coordinates","FPS Counter","Sprint Status"};
    private static final String[] DESCRIPTIONS={
        "ORCHESTRA client branding","Player XYZ position","Live frames per second","Sprint activity indicator"
    };
    private static final String[] CATEGORIES={"HUD","INFO","INFO","HUD"};
    private boolean matchesFilter(int index) {
        return moduleFilter==ModuleFilter.ALL || CATEGORIES[index].equals(moduleFilter.name());
    }
    private int visibleIndexAt(int position) {
        int found=0;
        for(int i=0;i<MODULES.length;i++) if(matchesFilter(i)) {
            if(found==position) return i;
            found++;
        }
        return -1;
    }
    private int visibleCount() {
        int count=0;
        for(int i=0;i<MODULES.length;i++) if(matchesFilter(i)) count++;
        return count;
    }
    private static final String[] THEME_NAMES={"VIOLET","LAVENDER","MAGENTA"};
    private static final int[] THEME_COLORS={0xFF9B68FF,0xFFB36BFF,0xFFE06BFF};

    public OrchestraScreen() { super(Component.literal("ORCHESTRA ClickGUI")); }

    private void updateLayout() {
        // Keep the design in a stable 760x450 logical coordinate space and
        // scale it uniformly to the available Minecraft GUI viewport.
        uiScale = Math.min(1f, Math.min((width - 16f) / 760f, (height - 16f) / 450f));
        uiScale = Math.max(0.35f, uiScale);
        uiOffsetX = (width - 760f * uiScale) / 2.0;
        uiOffsetY = (height - 450f * uiScale) / 2.0;
        left = 0;
        top = 0;
    }

    private double uiX(double x) { return (x - uiOffsetX) / uiScale; }
    private double uiY(double y) { return (y - uiOffsetY) / uiScale; }
    private int logicalWidth() { return Math.max(1, Math.round(width / uiScale)); }
    private int logicalHeight() { return Math.max(1, Math.round(height / uiScale)); }

    @Override protected void init() {
        updateLayout();
        open=1f;
    }

    @Override public void tick() {
        // No frame-by-frame entrance animation: keep input and rendering immediate.
    }

    private int accent() { return OrchestraConfig.accentColor(); }
    private void save(Runnable action) { action.run(); OrchestraConfig.save(); }
    private boolean inside(double mx,double my,int x,int y,int w,int h) {
        return mx>=x && mx<=x+w && my>=y && my<=y+h;
    }
    private int sx(int x) { return (int)Math.round(uiOffsetX + x * uiScale); }
    private int sy(int y) { return (int)Math.round(uiOffsetY + y * uiScale); }
    private int sw(int value) { return Math.max(1, (int)Math.round(value * uiScale)); }
    private void fill(GuiGraphics g,int x1,int y1,int x2,int y2,int color) {
        g.fill(sx(x1),sy(y1),sx(x2),sy(y2),color);
    }
    private void rr(GuiGraphics g,int x,int y,int w,int h,int radius,int color) {
        OrchestraRender.roundedRect(g,sx(x),sy(y),sw(w),sw(h),Math.max(1,sw(radius)),color);
    }
    private void ol(GuiGraphics g,int x,int y,int w,int h,int color) {
        OrchestraRender.outline(g,sx(x),sy(y),sw(w),sw(h),color);
    }
    private void hg(GuiGraphics g,int x,int y,int w,int h,int left,int right) {
        // A crisp, inexpensive two-tone accent instead of hundreds of per-pixel fills.
        int split = Math.max(1, sw(w) / 2);
        g.fill(sx(x),sy(y),sx(x)+split,sy(y+h),left);
        g.fill(sx(x)+split,sy(y),sx(x+w),sy(y+h),right);
    }
    private void shadow(GuiGraphics g,int x,int y,int w,int h) {
        // Intentionally omitted: large multi-layer shadows were redrawn every frame.
    }
    private void panel(GuiGraphics g,int x,int y,int w,int h,int color) {
        rr(g,x,y,w,h,8,color);
        ol(g,x,y,w,h,0x805B496F);
    }
    private void text(GuiGraphics g,String value,int x,int y,int color) {
        OrchestraRender.text(g,font,value,sx(x),sy(y),color);
    }
    private boolean enabled(int index) {
        return switch(index) {
            case 0 -> OrchestraConfig.watermark;
            case 1 -> OrchestraConfig.coordinates;
            case 2 -> OrchestraConfig.fps;
            default -> OrchestraConfig.sprintStatus;
        };
    }
    private void toggle(int index) {
        switch(index) {
            case 0 -> OrchestraConfig.watermark=!OrchestraConfig.watermark;
            case 1 -> OrchestraConfig.coordinates=!OrchestraConfig.coordinates;
            case 2 -> OrchestraConfig.fps=!OrchestraConfig.fps;
            case 3 -> OrchestraConfig.sprintStatus=!OrchestraConfig.sprintStatus;
        }
        OrchestraConfig.save();
    }
    private int enabledCount() {
        int count=0;
        for(int i=0;i<MODULES.length;i++) if(enabled(i)) count++;
        return count;
    }

    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        int a=accent();
        updateLayout();
        int screenMx=mx, screenMy=my;
        g.fill(0,0,width,height,0x88080710);
        mx=(int)uiX(mx);
        my=(int)uiY(my);
        slideOffset=0;
        int x=left, y=top+slideOffset;
        OrchestraRender.shadow(g,x,y,760,450,6,0x88000000);
        OrchestraRender.roundedRect(g,x,y,760,450,12,BG);
        OrchestraRender.outline(g,x,y,760,450,0xFF59436E);
        OrchestraRender.horizontalGradient(g,x,y,760,3,0xFF7950D8,a);

        // Sidebar
        g.fill(x+1,y+3,x+174,y+449,0xF4161220);
        text(g,"ORCHESTRA",x+20,y+19,TEXT);
        text(g,"CLIENT  /  1.21.1",x+20,y+39,MUTED);
        g.fill(x+18,y+59,x+155,y+60,0xFF453650);
        text(g,"WORKSPACE",x+20,y+76,0xFF897D99);

        String[] nav={"MODULES","HUD EDITOR","APPEARANCE"};
        Page[] pages=Page.values();
        for(int i=0;i<nav.length;i++) {
            int ny=y+98+i*43;
            boolean active=page==pages[i];
            boolean hover=inside(mx,my,x+12,ny,150,34);
            OrchestraRender.roundedRect(g,x+12,ny,150,34,6,
                active?0xFF352544:(hover?0xFF241D30:0x70221B2D));
            if(active) {
                OrchestraRender.roundedRect(g,x+12,ny+5,3,24,1,a);
                OrchestraRender.horizontalGradient(g,x+18,ny+1,140,32,0x303D2A56,0x083D2A56);
            }
            text(g,nav[i],x+27,ny+13,active?TEXT:MUTED);
            if(i==0) text(g,""+enabledCount()+"/4",x+132,ny+13,active?a:MUTED);
        }

        panel(g,x+12,y+300,150,76,0xC51E172A);
        text(g,"CLIENT STATUS",x+23,y+313,0xFF9588A8);
        OrchestraRender.roundedRect(g,x+23,y+336,7,7,3,0xFF70D99A);
        text(g,"RUNNING",x+36,y+335,0xFFBFEACD);
        text(g,"RIGHT SHIFT  ·  CLOSE",x+20,y+421,0xFF81758F);

        // Top bar
        int cx=x+190;
        text(g,"ORCHESTRA  /  "+(page==Page.MODULES?"MODULES":page==Page.HUD?"HUD EDITOR":"APPEARANCE"),cx,y+22,TEXT);
        text(g,"CYBER INTERFACE",x+610,y+22,a);
        g.fill(cx,y+45,x+738,y+46,0xFF352A43);

        if(page==Page.MODULES) {
            text(g,"Your visual toolkit",cx,y+69,TEXT);
            text(g,"Manage the client overlay and information widgets.",cx,y+88,MUTED);

            OrchestraRender.roundedRect(g,cx,y+108,548,31,7,0xFF211A2C);
            OrchestraRender.outline(g,cx,y+108,548,31,0xFF514064);
            text(g,(searchFocused?"▏ ":"⌕  ")+(search.isEmpty()?"Search modules":search),cx+12,y+119,
                search.isEmpty()?MUTED:TEXT);
            text(g,"ACTIVE  "+enabledCount()+" / 4",cx+442,y+119,a);

            String[] filters={"ALL","HUD","INFO"};
            for(int fi=0;fi<filters.length;fi++) {
                int fx=cx+fi*83;
                boolean selected=moduleFilter.name().equals(filters[fi]);
                OrchestraRender.roundedRect(g,fx,y+146,75,24,6,selected?0xFF3A2A50:0xFF211A2C);
                if(selected) OrchestraRender.roundedRect(g,fx,y+146,3,24,1,a);
                text(g,filters[fi],fx+12,y+154,selected?TEXT:MUTED);
            }
            int visible=0;
            for(int i=0;i<MODULES.length;i++) {
                if(!matchesFilter(i)||(!search.isEmpty()&&!MODULES[i].toLowerCase().contains(search.toLowerCase()))) continue;
                int col=visible%2,row=visible/2,bx=cx+col*280,by=y+180+row*119;
                visible++;
                boolean on=enabled(i),hover=inside(mx,my,bx,by,264,104);
                panel(g,bx,by,264,104,hover?CARD_HOVER:CARD);
                if(on) OrchestraRender.roundedRect(g,bx+1,by+12,2,80,1,a);
                OrchestraRender.roundedRect(g,bx+14,by+14,32,32,7,on?0x553F2B59:0xFF292231);
                // Abstract equalizer mark
                g.fill(bx+22,by+25,bx+25,by+34,on?a:0xFF81758F);
                g.fill(bx+28,by+20,bx+31,by+34,on?a:0xFF81758F);
                g.fill(bx+34,by+28,bx+37,by+34,on?a:0xFF81758F);
                text(g,MODULES[i],bx+57,by+19,TEXT);
                text(g,DESCRIPTIONS[i],bx+57,by+38,MUTED);
                g.fill(bx+14,by+61,bx+250,by+62,0xFF403449);
                text(g,on?"ENABLED":"DISABLED",bx+15,by+78,on?a:MUTED);
                int sx=bx+205,sy=by+72;
                OrchestraRender.roundedRect(g,sx,sy,42,20,10,on?a:0xFF51475B);
                OrchestraRender.roundedRect(g,sx+(on?23:2),sy+2,16,16,8,0xFFF8F4FC);
            }
            if(!search.isEmpty()) {
                boolean any=false;
                for(String name:MODULES) if(name.toLowerCase().contains(search.toLowerCase())) any=true;
                if(!any) text(g,"No matching modules",cx+4,y+190,MUTED);
            }
            text(g,"CLICK CARD TO TOGGLE  ·  "+visibleCount()+" MODULES IN CATEGORY",cx,y+427,MUTED);
        } else if(page==Page.HUD) {
            text(g,"Position your overlay",cx,y+69,TEXT);
            text(g,"Drag the preview widget. The position is saved when you release it.",cx,y+88,MUTED);
            int px=cx,py=y+112,pw=548,ph=235;
            panel(g,px,py,pw,ph,0xFF17121F);
            text(g,"GAME VIEW PREVIEW",px+14,py+12,0xFF9588A8);
            g.fill(px+14,py+34,px+pw-14,py+35,0xFF382D45);
            double sx=(pw-32)/(double)Math.max(1,logicalWidth());
            double sy=(ph-62)/(double)Math.max(1,logicalHeight());
            int hx=px+16+(int)(OrchestraConfig.hudX*sx);
            int hy=py+43+(int)(OrchestraConfig.hudY*sy);
            hx=Math.max(px+8,Math.min(px+pw-140,hx));
            hy=Math.max(py+39,Math.min(py+ph-40,hy));
            boolean hoverHud=inside(mx,my,hx,hy,124,27);
            OrchestraRender.roundedRect(g,hx,hy,124,27,6,hoverHud?a:0xFF342744);
            OrchestraRender.roundedRect(g,hx,hy,3,27,1,a);
            text(g,"ORCHESTRA HUD",hx+11,hy+10,TEXT);
            text(g,"X  "+OrchestraConfig.hudX+"     Y  "+OrchestraConfig.hudY,cx+3,y+371,TEXT);
            text(g,"RESET POSITION",cx+405,y+371,a);
            text(g,"Tip: move the chip inside the preview area.",cx+3,y+404,MUTED);
        } else {
            text(g,"Make it yours",cx,y+69,TEXT);
            text(g,"Select an accent used by the ClickGUI and HUD.",cx,y+88,MUTED);
            for(int i=0;i<THEME_NAMES.length;i++) {
                int bx=cx+i*185,by=y+126;
                boolean selected=OrchestraConfig.accent==i,hover=inside(mx,my,bx,by,169,126);
                panel(g,bx,by,169,126,selected?0xFF302341:(hover?CARD_HOVER:CARD));
                OrchestraRender.roundedRect(g,bx+13,by+13,143,8,4,0xFF30283A);
                OrchestraRender.horizontalGradient(g,bx+13,by+13,143,8,THEME_COLORS[i],0xFF392B4B);
                OrchestraRender.roundedRect(g,bx+13,by+35,143,43,6,0xFF1A1522);
                OrchestraRender.roundedRect(g,bx+22,by+45,80,5,2,THEME_COLORS[i]);
                OrchestraRender.roundedRect(g,bx+22,by+57,112,4,2,0xFF6D627A);
                text(g,THEME_NAMES[i],bx+14,by+91,TEXT);
                text(g,selected?"CURRENT THEME":"CLICK TO APPLY",bx+14,by+108,selected?THEME_COLORS[i]:MUTED);
            }
            panel(g,cx,y+284,548,86,0xC51E172A);
            text(g,"LIVE ACCENT PREVIEW",cx+16,y+300,0xFF9588A8);
            OrchestraRender.roundedRect(g,cx+16,y+324,516,28,6,0xFF211A2C);
            OrchestraRender.horizontalGradient(g,cx+16,y+324,516,3,a,0xFF514064);
            text(g,"ORCHESTRA  /  CLIENT",cx+28,y+336,TEXT);
            text(g,"ACTIVE",cx+468,y+336,a);
            text(g,"Theme selection is saved automatically.",cx,y+405,MUTED);
        }
        super.render(g,screenMx,screenMy,delta);
    }

    @Override public boolean mouseClicked(double mx,double my,int button) {
        mx=uiX(mx); my=uiY(my);
        if(button!=0) return super.mouseClicked(mx,my,button);
        int x=left,y=top+slideOffset;
        if(inside(mx,my,x+12,y+98,150,34)){page=Page.MODULES;searchFocused=false;return true;}
        if(inside(mx,my,x+12,y+141,150,34)){page=Page.HUD;searchFocused=false;return true;}
        if(inside(mx,my,x+12,y+184,150,34)){page=Page.THEME;searchFocused=false;return true;}
        int cx=x+190;
        if(page==Page.MODULES) {
            searchFocused=inside(mx,my,cx,y+108,548,31);
            if(searchFocused) return true;
            String[] filters={"ALL","HUD","INFO"};
            for(int fi=0;fi<filters.length;fi++) if(inside(mx,my,cx+fi*83,y+146,75,24)) {
                moduleFilter=ModuleFilter.valueOf(filters[fi]);return true;
            }
            int visible=0;
            for(int i=0;i<MODULES.length;i++) {
                if(!matchesFilter(i)||(!search.isEmpty()&&!MODULES[i].toLowerCase().contains(search.toLowerCase()))) continue;
                int bx=cx+(visible%2)*280,by=y+180+(visible/2)*119; visible++;
                if(inside(mx,my,bx,by,264,104)){toggle(i);return true;}
            }
        } else if(page==Page.HUD) {
            int px=cx,py=y+112,pw=548,ph=235;
            double sx=(pw-32)/(double)Math.max(1,logicalWidth()),sy=(ph-62)/(double)Math.max(1,logicalHeight());
            int hx=px+16+(int)(OrchestraConfig.hudX*sx),hy=py+43+(int)(OrchestraConfig.hudY*sy);
            hx=Math.max(px+8,Math.min(px+pw-140,hx));hy=Math.max(py+39,Math.min(py+ph-40,hy));
            if(inside(mx,my,hx,hy,124,27)){draggingHud=true;dragOffsetX=mx-hx;dragOffsetY=my-hy;return true;}
            if(inside(mx,my,cx+395,y+354,150,34)){save(()->{OrchestraConfig.hudX=12;OrchestraConfig.hudY=12;});return true;}
        } else {
            for(int i=0;i<THEME_NAMES.length;i++) if(inside(mx,my,cx+i*185,y+126,169,126)){
                final int choice=i;save(()->OrchestraConfig.accent=choice);return true;
            }
        }
        if(page==Page.MODULES) searchFocused=false;
        return true;
    }

    @Override public boolean charTyped(char c,int modifiers) {
        if(page==Page.MODULES&&searchFocused&&!Character.isISOControl(c)&&search.length()<24){search+=c;return true;}
        return super.charTyped(c,modifiers);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if(key==GLFW.GLFW_KEY_ESCAPE){onClose();return true;}
        if(page==Page.MODULES&&searchFocused&&key==GLFW.GLFW_KEY_BACKSPACE&&!search.isEmpty()){
            search=search.substring(0,search.length()-1);return true;
        }
        return super.keyPressed(key,scan,modifiers);
    }
    @Override public boolean mouseDragged(double mx,double my,int button,double dragX,double dragY) {
        mx=uiX(mx); my=uiY(my);
        if(draggingHud&&button==0) {
            int px=left+190,py=top+slideOffset+112,pw=548,ph=235;
            double sx=(pw-32)/(double)Math.max(1,logicalWidth()),sy=(ph-62)/(double)Math.max(1,logicalHeight());
            int previewX=(int)(mx-dragOffsetX),previewY=(int)(my-dragOffsetY);
            OrchestraConfig.hudX=Math.max(0,Math.min(5000,(int)((previewX-px-16)/Math.max(0.0001,sx))));
            OrchestraConfig.hudY=Math.max(0,Math.min(5000,(int)((previewY-py-43)/Math.max(0.0001,sy))));
            return true;
        }
        return super.mouseDragged(mx,my,button,dragX,dragY);
    }
    @Override public boolean mouseReleased(double mx,double my,int button) {
        mx=uiX(mx); my=uiY(my);
        if(button==0&&draggingHud){draggingHud=false;OrchestraConfig.save();return true;}
        return super.mouseReleased(mx,my,button);
    }
    @Override public void onClose() {
        draggingHud=false;
        OrchestraConfig.save();
        Minecraft.getInstance().setScreen(null);
    }
}
