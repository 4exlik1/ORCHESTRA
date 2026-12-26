package app.orchestra.client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.List;
/** Four-column ORCHESTRA ClickGUI, designed around a compact 1.9:1 glass panel. */
public final class OrchestraScreen extends Screen {
    private static final int W=760,H=400;
    private static final int BG=0xE9110E17, PANEL=0xD91B1723, PANEL2=0xD5221C2D;
    private static final int WHITE=0xFFF4F0F8, GREY=0xFF91899C, DIM=0xFF655D70;
    private static final List<Module> MODULES=ModuleManager.modules();
    private Module selected=MODULES.get(0);
    private int category=0;
    private String search="";
    private boolean searchFocused=false;
    private float scale=1f;
    private double ox,oy;
    private int moduleScroll;
    private record Hit(int x,int y,int w,int h,Runnable action) {}
    private final List<Hit> hits=new java.util.ArrayList<>();
    private ModuleSetting draggingSlider;
    public OrchestraScreen() {
        super(Component.literal("ORCHESTRA"));
    }
    @Override protected void init() {
        layout();
    }
    private void layout() {
        scale=Math.min(1f,Math.min((width*0.60f)/W,(height*0.60f)/H));
        ox=(width-W*scale)/2.0;
        oy=(height-H*scale)/2.0;
    }
    private double lx(double x) {
        return (x-ox)/scale;
    }
    private double ly(double y) {
        return (y-oy)/scale;
    }
    private void rect(GuiGraphics g,int x,int y,int w,int h,int c) {
        g.fill(x,y,x+w,y+h,c);
    }
    private void round(GuiGraphics g,int x,int y,int w,int h,int r,int c) {
        OrchestraRender.roundedRect(g,x,y,w,h,r,c);
    }
    private void outline(GuiGraphics g,int x,int y,int w,int h,int c) {
        OrchestraRender.outline(g,x,y,w,h,c);
    }
    private void txt(GuiGraphics g,String s,int x,int y,int c) {
        OrchestraRender.text(g,font,s,x,y,c);
    }
    private boolean hit(double x,double y,int bx,int by,int bw,int bh) {
        return x>=bx&&x<=bx+bw&&y>=by&&y<=by+bh;
    }
    private void registerHit(int x,int y,int w,int h,Runnable action) {
        hits.add(new Hit(x,y,w,h,action));
    }
    private void updateSlider(ModuleSetting setting,double x) {
        double ratio=Math.max(0,Math.min(1,(x-439.0)/143.0));
        setting.set((float)(setting.min()+ratio*(setting.max()-setting.min())));
    }
    private int categoryCount(int categoryIndex) {
        int count=0;
        for(Module module:MODULES) {
            if(categoryIndex==0||categoryIndex==3&&module.category().equals("Interface")
                ||categoryIndex==1&&module.category().equals("Tools")
                ||categoryIndex==2&&module.category().equals("Cosmetics"))count++;
        }
        return count;
    }
    private int accent() {
        return OrchestraConfig.accentColor();
    }
    private boolean visible(Module module) {
        if(!search.isBlank()&&!module.name().toLowerCase().contains(search.toLowerCase()))return false;
        if(category==3)return module.category().equals("Interface");
        return category==0;
    }
    private int enabledCount() {
        int count=0;
        for(Module module:MODULES)if(module.enabled())count++;
        return count;
    }
    private String username() {
        Minecraft mc=Minecraft.getInstance();
        return mc.getUser()!=null?mc.getUser().getName():"Player";
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float delta) {
        layout();
        int a=accent();
        hits.clear();
        g.fill(0,0,width,height,0x7706040B);
        g.pose().pushPose();
        g.pose().translate(ox,oy,0.0);
        g.pose().scale(scale,scale,1.0f);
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
        String[] cat= {
        "All modules","Tools","Cosmetics","Interface","Configs"};
        String[] icons= {
        "◈","⌘","✧","▣","▤"};
        for(int i=0;i<cat.length;i++) {
            int y=57+i*34;
            boolean active=category==i;
            if(active) {
                round(g,9,y-5,111,28,5,0xFF30243D);
                round(g,9,y-1,2,20,1,a);
            }
            txt(g,icons[i],17,y+3,active?a:GREY);
            txt(g,cat[i],34,y+3,active?WHITE:GREY);
            if(i==0||i==1||i==2||i==3)txt(g,String.valueOf(categoryCount(i)),108,y+3,active?a:DIM);
            if(i==4)txt(g,"SOON",78,y+3,DIM);
            final int selectedCategory=i;
            registerHit(9,y-5,111,28,()-> {
                category=selectedCategory;
                moduleScroll=0;
            });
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
        registerHit(142,38,270,27,()->searchFocused=true);
        int row=0;
        for(Module module:MODULES)if(visible(module)) {
            int y=78+(row-moduleScroll)*40;
            if(y>=73&&y<=350) {
                boolean active=selected==module,on=module.enabled();
                if(active)round(g,140,y-5,273,35,5,0xFF292133);
                round(g,150,y+4,10,10,3,on?a:0xFF595262);
                txt(g,module.name(),169,y+3,on?WHITE:GREY);
                txt(g,on?"ON":"OFF",365,y+4,on?a:DIM);
                registerHit(140,y-5,273,35,()->selected=module);
            }
            row++;
        }
        if(row==0)txt(g,"No modules in this category",151,90,GREY);
        txt(g,"ONLY IMPLEMENTED MODULES ARE LISTED",143,365,DIM);
        // 3. Module settings are generated from typed descriptors.
        txt(g,"SETTINGS",439,17,WHITE);
        txt(g,"MODULE / "+selected.name().toUpperCase(),439,39,GREY);
        rect(g,439,59,147,1,0x665B5068);
        int settingY=70;
        for(ModuleSetting setting:selected.settings()) {
            txt(g,setting.name().toUpperCase(),439,settingY,DIM);
            switch(setting.type()) {
                case TOGGLE-> {
                    boolean value=(Boolean)setting.value();
                    round(g,552,settingY-5,29,15,8,value?a:0xFF514A5B);
                    round(g,value?567:554,settingY-3,11,11,6,0xFFF8F5FA);
                    registerHit(548,settingY-5,37,17,()-> {
                        setting.set(!(Boolean)setting.value());
                        OrchestraConfig.save();
                    });
                    settingY+=27;
                }
                case SLIDER-> {
                    double value=((Number)setting.value()).doubleValue();
                    int left=439,right=582,barY=settingY+13;
                    round(g,left,barY,right-left,4,2,0xFF302A38);
                    int knob=left+(int)Math.round((value-setting.min())/(setting.max()-setting.min())*(right-left));
                    round(g,left,barY,Math.max(1,knob-left),4,2,a);
                    round(g,knob-4,barY-3,8,10,4,0xFFF4F0F8);
                    txt(g,String.format(java.util.Locale.ROOT,"%.2f",value),545,settingY-1,WHITE);
                    registerHit(left,barY-5,right-left,14,()->draggingSlider=setting);
                    settingY+=39;
                }
                case MODE-> {
                    txt(g,String.valueOf(setting.value()),439,settingY+13,WHITE);
                    txt(g,"‹       ›",548,settingY+13,a);
                    registerHit(439,settingY,147,25,()-> {
                        List<String> modes=setting.modes();
                        if(!modes.isEmpty()) {
                            int modeIndex=modes.indexOf(setting.value());
                            setting.set(modes.get((modeIndex+1)%modes.size()));
                            OrchestraConfig.save();
                        }
                    });
                    settingY+=30;
                }
                case COLOR-> {
                    int value=((Number)setting.value()).intValue();
                    int[] colors= {
                    0xFF9B68FF,0xFFB36BFF,0xFFE06BFF};
                    for(int i=0;i<3;i++) {
                        int bx=439+i*49;
                        round(g,bx,settingY+5,39,19,5,value==i?0xFF382A49:0xFF211B29);
                        round(g,bx+13,settingY+10,13,9,4,colors[i]);
                        if(value==i)outline(g,bx,settingY+5,39,19,0xFFB69AD8);
                        final int colorIndex=i;
                        registerHit(bx,settingY+5,39,19,()-> {
                            setting.set(colorIndex);
                            OrchestraConfig.save();
                        });
                    }
                    settingY+=31;
                }
            }
        }
        rect(g,439,230,147,1,0x554F455A);
        round(g,439,240,147,25,5,0xFF282033);
        txt(g,"OPEN HUD EDITOR",451,248,WHITE);
        registerHit(439,240,147,25,()->Minecraft.getInstance().setScreen(new HudEditorScreen(this)));
        round(g,439,271,147,23,5,0xFF211B29);
        txt(g,"RESET POSITION",455,277,GREY);
        registerHit(439,271,147,23,()-> {
            OrchestraConfig.hudX=12;
            OrchestraConfig.hudY=12;
            OrchestraConfig.save();
        });
        txt(g,"X "+OrchestraConfig.hudX+"   Y "+OrchestraConfig.hudY,439,306,GREY);
        txt(g,"DESCRIPTION",439,323,DIM);
        String[] words=wrap(selected.description(),25);
        for(int i=0;i<words.length&&i<3;i++)txt(g,words[i],439,340+i*13,GREY);
        // 4. Full-screen editor instructions. The old mini-preview drag control is removed.
        txt(g,"HUD EDITOR",614,17,WHITE);
        txt(g,"FULL-SCREEN MODE",614,37,DIM);
        round(g,612,57,137,281,8,0xA91A1522);
        outline(g,612,57,137,281,0x554F456A);
        txt(g,"MOVE HUD",625,82,a);
        txt(g,"Drag the real HUD",625,105,WHITE);
        txt(g,"directly over the",625,120,GREY);
        txt(g,"game world.",625,135,GREY);
        rect(g,625,158,109,1,0x554F455A);
        txt(g,"POSITION",625,177,DIM);
        txt(g,"X  "+OrchestraConfig.hudX,625,197,WHITE);
        txt(g,"Y  "+OrchestraConfig.hudY,625,215,WHITE);
        rect(g,625,239,109,1,0x554F455A);
        txt(g,"ESC  BACK",625,259,GREY);
        g.pose().popPose();
    }
    private String[] wrap(String s,int max) {
        java.util.List<String> out=new java.util.ArrayList<>();
        StringBuilder line=new StringBuilder();
        for(String word:s.split(" ")) {
            if(line.length()+word.length()+1>max&&!line.isEmpty()) {
                out.add(line.toString());
                line.setLength(0);
            }
            if(!line.isEmpty())line.append(' ');
            line.append(word);
        }
        if(!line.isEmpty())out.add(line.toString());
        return out.toArray(new String[0]);
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        layout();
        if(button!=0)return super.mouseClicked(x,y,button);
        x=lx(x);
        y=ly(y);
        searchFocused=false;
        for(Hit area:hits)if(hit(x,y,area.x(),area.y(),area.w(),area.h())) {
            area.action().run();
            if(draggingSlider!=null)updateSlider(draggingSlider,x);
            return true;
        }
        searchFocused=false;
        return true;
    }
    @Override public boolean mouseDragged(double mouseX,double mouseY,int button,double dragX,double dragY) {
        if(button==0&&draggingSlider!=null) {
            updateSlider(draggingSlider,lx(mouseX));
            return true;
        }
        return super.mouseDragged(mouseX,mouseY,button,dragX,dragY);
    }
    @Override public boolean mouseReleased(double mouseX,double mouseY,int button) {
        if(button==0&&draggingSlider!=null) {
            updateSlider(draggingSlider,lx(mouseX));
            draggingSlider=null;
            OrchestraConfig.save();
            return true;
        }
        return super.mouseReleased(mouseX,mouseY,button);
    }
    @Override public boolean mouseScrolled(double mouseX,double mouseY,double horizontalAmount,double verticalAmount) {
        layout();
        double x=lx(mouseX),y=ly(mouseY);
        if(hit(x,y,140,70,273,282)) {
            int count=0;
            for(Module module:MODULES)if(visible(module))count++;
            int maxScroll=Math.max(0,count-7);
            moduleScroll=Math.max(0,Math.min(maxScroll,moduleScroll-(int)Math.signum(verticalAmount)));
            return true;
        }
        return super.mouseScrolled(mouseX,mouseY,horizontalAmount,verticalAmount);
    }
    @Override public boolean charTyped(char c,int modifiers) {
        if(searchFocused&&!Character.isISOControl(c)&&search.length()<28) {
            search+=c;
            moduleScroll=0;
            return true;
        }
        return super.charTyped(c,modifiers);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if(key==GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if(searchFocused&&key==GLFW.GLFW_KEY_BACKSPACE&&!search.isEmpty()) {
            search=search.substring(0,search.length()-1);
            moduleScroll=0;
            return true;
        }
        return super.keyPressed(key,scan,modifiers);
    }
    @Override public void onClose() {
        OrchestraConfig.save();
        Minecraft.getInstance().setScreen(null);
    }
}
