package app.orchestra.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Four-column ORCHESTRA ClickGUI, designed around a compact 1.9:1 glass panel. */
public final class OrchestraScreen extends Screen {
    private static final int W=760,H=400;
    private static final int BG=0xE9110E17, PANEL=0xD91B1723, PANEL2=0xD5221C2D;
    private static final int WHITE=0xFFF4F0F8, GREY=0xFF91899C, DIM=0xFF655D70;
    private static final String[] NAMES={"Watermark","Coordinates","FPS Counter","Sprint Status"};
    private static final String[] DESC={
        "Shows the ORCHESTRA client label on your HUD.",
        "Displays your current X, Y and Z coordinates.",
        "Shows the current frames per second.",
        "Displays a status label while sprinting."
    };
    private static final String[] GROUP={"Interface","Information","Information","Interface"};
    private static final String[] FILTERS={"All modules","Tools","Cosmetics","Interface","Configs"};
    private int selected=0, category=0;
    private String search="";
    private boolean searchFocused=false, draggingHud=false;
    private double dragOffsetX,dragOffsetY;
    private float scale=1f;
    private double ox,oy;

    public OrchestraScreen(){super(Component.literal("ORCHESTRA"));}
    @Override protected void init(){layout();}
    private void layout(){
        scale=Math.min(1f,Math.min((width-20f)/W,(height-20f)/H));
        scale=Math.max(.35f,scale);
        ox=(width-W*scale)/2.0; oy=(height-H*scale)/2.0;
    }
    private double lx(double x){return (x-ox)/scale;}
    private double ly(double y){return (y-oy)/scale;}
    private int logicalWidth(){return Math.max(1,Math.round(width/scale));}
    private int logicalHeight(){return Math.max(1,Math.round(height/scale));}
    private int px(int x){return (int)Math.round(ox+x*scale);}
    private int py(int y){return (int)Math.round(oy+y*scale);}
    private int ps(int n){return Math.max(1,(int)Math.round(n*scale));}
    private void rect(GuiGraphics g,int x,int y,int w,int h,int c){g.fill(px(x),py(y),px(x+w),py(y+h),c);}
    private void round(GuiGraphics g,int x,int y,int w,int h,int r,int c){OrchestraRender.roundedRect(g,px(x),py(y),ps(w),ps(h),ps(r),c);}
    private void outline(GuiGraphics g,int x,int y,int w,int h,int c){OrchestraRender.outline(g,px(x),py(y),ps(w),ps(h),c);}
    private void txt(GuiGraphics g,String s,int x,int y,int c){OrchestraRender.text(g,font,s,px(x),py(y),c);}
    private boolean hit(double x,double y,int bx,int by,int bw,int bh){return x>=bx&&x<=bx+bw&&y>=by&&y<=by+bh;}
    private int accent(){return OrchestraConfig.accentColor();}
    private boolean enabled(int i){return switch(i){case 0->OrchestraConfig.watermark;case 1->OrchestraConfig.coordinates;case 2->OrchestraConfig.fps;default->OrchestraConfig.sprintStatus;};}
    private void toggle(int i){
        switch(i){case 0->OrchestraConfig.watermark=!OrchestraConfig.watermark;case 1->OrchestraConfig.coordinates=!OrchestraConfig.coordinates;case 2->OrchestraConfig.fps=!OrchestraConfig.fps;default->OrchestraConfig.sprintStatus=!OrchestraConfig.sprintStatus;}
        OrchestraConfig.save();
    }
    private boolean visible(int i){
        if(!search.isBlank()&&!NAMES[i].toLowerCase().contains(search.toLowerCase()))return false;
        if(category==3)return GROUP[i].equals("Interface");
        if(category==0)return true;
        if(category==1||category==2||category==4)return false;
        return true;
    }
    private int countVisible(){int n=0;for(int i=0;i<4;i++)if(visible(i))n++;return n;}
    private int enabledCount(){int n=0;for(int i=0;i<4;i++)if(enabled(i))n++;return n;}
    private int clamp(int value,int min,int max){return Math.max(min,Math.min(max,value));}
    private int hudPreviewX(){return clamp(620+(int)(OrchestraConfig.hudX*21.0/Math.max(1,logicalWidth())),620,641);}
    private int hudPreviewY(){return clamp(83+(int)(OrchestraConfig.hudY*221.0/Math.max(1,logicalHeight())),83,304);}
    private String username(){Minecraft mc=Minecraft.getInstance();return mc.getUser()!=null?mc.getUser().getName():"Player";}

    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float delta){
        layout();
        double mx=lx(mouseX),my=ly(mouseY);
        int a=accent();
        g.fill(0,0,width,height,0x7706040B);
        // Floating identity capsule.
        int capsuleY=(int)(oy<12?4:-18);
        round(g,286,capsuleY,188,25,12,0xE91A1522);
        outline(g,286,capsuleY,188,25,0x805B496B);
        round(g,299,capsuleY+8,7,7,4,a);
        txt(g,"ORCHESTRA",312,capsuleY+6,WHITE);
        txt(g,username(),418,capsuleY+6,GREY);

        round(g,0,0,W,H,11,BG);
        outline(g,0,0,W,H,0xA65C4A70);
        rect(g,0,0,W,2,a);
        // Column separators: 17 / 39 / 23 / 21 percent.
        rect(g,129,12,1,376,0x665B5068);
        rect(g,425,12,1,376,0x665B5068);
        rect(g,600,12,1,376,0x665B5068);

        // 1. Categories and profile.
        txt(g,"LIBRARY",15,17,DIM);
        txt(g,"CATEGORIES",15,35,GREY);
        String[] cat={"All modules","Tools","Cosmetics","Interface","Configs"};
        String[] icons={"◈","⌘","✧","▣","▤"};
        for(int i=0;i<cat.length;i++){
            int y=57+i*34;
            boolean active=category==i;
            if(active){round(g,9,y-5,111,28,5,0xFF30243D);round(g,9,y-1,2,20,1,a);}
            txt(g,icons[i],17,y+3,active?a:GREY);
            txt(g,cat[i],34,y+3,active?WHITE:GREY);
            if(i==0)txt(g,"4",108,y+3,active?a:DIM);
            if(i==3)txt(g,"2",108,y+3,active?a:DIM);
            if(i==1||i==2||i==4)txt(g,"SOON",78,y+3,DIM);
        }
        rect(g,14,245,101,1,0x554F455A);
        txt(g,"PROFILE",15,259,DIM);
        round(g,15,282,29,29,15,0xFF392B4B);
        txt(g,username().isEmpty()?"?":username().substring(0,1).toUpperCase(),25,292,WHITE);
        txt(g,username(),51,285,WHITE);
        txt(g,"CLIENT ACTIVE",51,299,0xFF9B83B9);
        txt(g,"1.21.1  /  FABRIC",15,365,DIM);

        // 2. Compact module list.
        txt(g,"MODULES",143,17,WHITE);
        txt(g,enabledCount()+" ENABLED",350,18,a);
        round(g,142,38,270,27,5,0xFF211B29);
        outline(g,142,38,270,27,0x665B4C6C);
        txt(g,searchFocused?"| "+search:(search.isEmpty()?"⌕  Search modules":search),152,47,search.isEmpty()?GREY:WHITE);
        int row=0;
        for(int i=0;i<4;i++)if(visible(i)){
            int y=78+row*40;
            boolean active=selected==i,on=enabled(i);
            if(active)round(g,140,y-5,273,35,5,0xFF292133);
            round(g,150,y+4,10,10,3,on?a:0xFF595262);
            txt(g,NAMES[i],169,y+3,on?WHITE:GREY);
            txt(g,on?"ON":"OFF",365,y+4,on?a:DIM);
            row++;
        }
        if(row==0)txt(g,"No modules in this category",151,90,GREY);
        txt(g,"ONLY IMPLEMENTED MODULES ARE LISTED",143,365,DIM);

        // 3. Selected module settings. Every shown setting is real; future controls are not faked.
        txt(g,"SETTINGS",439,17,WHITE);
        txt(g,"MODULE / "+NAMES[selected].toUpperCase(),439,39,GREY);
        rect(g,439,59,147,1,0x665B5068);
        txt(g,"◉  Enabled",439,76,WHITE);
        boolean on=enabled(selected);
        round(g,552,70,29,15,8,on?a:0xFF514A5B);
        round(g,on?567:554,72,11,11,6,0xFFF8F5FA);
        txt(g,"◈  Category",439,111,GREY);
        txt(g,GROUP[selected],523,111,WHITE);
        rect(g,439,132,147,1,0x554F455A);
        txt(g,"ACCENT COLOR",439,148,DIM);
        int[] colors={0xFF9B68FF,0xFFB36BFF,0xFFE06BFF};
        String[] colorNames={"VIOLET","LAVENDER","MAGENTA"};
        for(int i=0;i<3;i++){
            int bx=439+i*49;
            round(g,bx,169,39,23,5,OrchestraConfig.accent==i?0xFF382A49:0xFF211B29);
            round(g,bx+13,176,13,9,4,colors[i]);
            if(OrchestraConfig.accent==i)outline(g,bx,169,39,23,0xFFB69AD8);
        }
        txt(g,"HUD POSITION",439,211,DIM);
        round(g,439,230,147,25,5,0xFF282033);
        txt(g,"RESET POSITION",455,238,WHITE);
        txt(g,"X "+OrchestraConfig.hudX+"   Y "+OrchestraConfig.hudY,439,267,GREY);
        rect(g,439,283,147,1,0x554F455A);
        txt(g,"DESCRIPTION",439,297,DIM);
        String[] words=wrap(DESC[selected],25);
        for(int i=0;i<words.length&&i<3;i++)txt(g,words[i],439,314+i*13,GREY);

        // 4. HUD preview. Drag the chip to move the real HUD anchor.
        txt(g,"PREVIEW",614,17,WHITE);
        txt(g,"DRAG HUD CHIP",614,37,DIM);
        round(g,612,57,137,281,8,0xA91A1522);
        outline(g,612,57,137,281,0x554F456A);
        for(int i=0;i<8;i++){
            int ax=620+(i*17)%120, ay=67+(i*37)%258;
            round(g,ax,ay,2,2,2,(i%2==0)?a:0xFF76618E);
        }
        double hudScaleX=21.0/Math.max(1,logicalWidth());
        double hudScaleY=221.0/Math.max(1,logicalHeight());
        int chipX=clamp(620+(int)(OrchestraConfig.hudX*hudScaleX),620,641);
        int chipY=clamp(83+(int)(OrchestraConfig.hudY*hudScaleY),83,304);
        round(g,chipX,chipY,100,27,6,draggingHud?a:0xFF342744);
        round(g,chipX,chipY,3,27,1,a);
        txt(g,"ORCHESTRA",chipX+10,chipY+9,WHITE);
        txt(g,"X "+OrchestraConfig.hudX+"  Y "+OrchestraConfig.hudY,621,321,GREY);
        super.render(g,mouseX,mouseY,delta);
    }

    private String[] wrap(String s,int max){
        java.util.List<String> out=new java.util.ArrayList<>();
        StringBuilder line=new StringBuilder();
        for(String word:s.split(" ")){
            if(line.length()+word.length()+1>max&&!line.isEmpty()){out.add(line.toString());line.setLength(0);}
            if(!line.isEmpty())line.append(' ');
            line.append(word);
        }
        if(!line.isEmpty())out.add(line.toString());
        return out.toArray(new String[0]);
    }

    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0)return super.mouseClicked(x,y,button);
        x=lx(x);y=ly(y);
        if(hit(x,y,142,38,270,27)){searchFocused=true;return true;}
        searchFocused=false;
        for(int i=0;i<FILTERS.length;i++)if(hit(x,y,9,52+i*34,111,28)){category=i;return true;}
        int row=0;
        for(int i=0;i<4;i++)if(visible(i)){
            if(hit(x,y,140,73+row*40,273,35)){selected=i;return true;}
            row++;
        }
        if(hit(x,y,548,66,37,23)){toggle(selected);return true;}
        for(int i=0;i<3;i++)if(hit(x,y,439+i*49,169,39,23)){OrchestraConfig.accent=i;OrchestraConfig.save();return true;}
        if(hit(x,y,439,230,147,25)){OrchestraConfig.hudX=12;OrchestraConfig.hudY=12;OrchestraConfig.save();return true;}
        if(hit(x,y,612,57,137,281)){int hx=hudPreviewX(),hy=hudPreviewY();if(hit(x,y,hx,hy,100,27)){draggingHud=true;dragOffsetX=x-hx;dragOffsetY=y-hy;}return true;}
        return true;
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dragX,double dragY){
        x=lx(x);y=ly(y);
        if(draggingHud&&button==0){
            int chipX=clamp((int)(x-dragOffsetX),620,641);
            int chipY=clamp((int)(y-dragOffsetY),83,304);
            OrchestraConfig.hudX=clamp((int)((chipX-620)*Math.max(1,logicalWidth())/21.0),0,5000);
            OrchestraConfig.hudY=clamp((int)((chipY-83)*Math.max(1,logicalHeight())/221.0),0,5000);
            return true;
        }
        return super.mouseDragged(x,y,button,dragX,dragY);
    }
    @Override public boolean mouseReleased(double x,double y,int button){
        if(button==0&&draggingHud){draggingHud=false;OrchestraConfig.save();return true;}
        return super.mouseReleased(x,y,button);
    }
    @Override public boolean charTyped(char c,int modifiers){
        if(searchFocused&&!Character.isISOControl(c)&&search.length()<28){search+=c;return true;}
        return super.charTyped(c,modifiers);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if(key==GLFW.GLFW_KEY_ESCAPE){onClose();return true;}
        if(searchFocused&&key==GLFW.GLFW_KEY_BACKSPACE&&!search.isEmpty()){search=search.substring(0,search.length()-1);return true;}
        return super.keyPressed(key,scan,modifiers);
    }
    @Override public void onClose(){draggingHud=false;OrchestraConfig.save();Minecraft.getInstance().setScreen(null);}
}