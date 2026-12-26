package app.orchestra.client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2f;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
/** A client module with persisted state, typed settings and an optional HUD renderer. */
public class Module {
    @FunctionalInterface public interface HudRenderer {
        void render(GuiGraphics g,Minecraft mc,int x,int y,int accent,boolean preview);
    }
    private final String name,description,category;
    private final Supplier<Boolean> stateReader;
    private final Consumer<Boolean> stateWriter;
    private final HudRenderer hudRenderer;
    private final ToIntFunction<Minecraft> hudWidth;
    private final int hudHeight;
    private final BiPredicate<Minecraft,Boolean> hudVisibility;
    private final Supplier<Float> scaleReader,opacityReader;
    private final List<ModuleSetting> settings=new ArrayList<>();
    public Module(String n,String d,String c,Supplier<Boolean> sr,Consumer<Boolean> sw,Supplier<Float> scale,Consumer<Float> scaleSet,Supplier<Float> opacity,Consumer<Float> opacitySet,HudRenderer renderer,ToIntFunction<Minecraft> width,int height,BiPredicate<Minecraft,Boolean> visibility) {
        this(n,d,c,sr,sw,scale,scaleSet,opacity,opacitySet,renderer,width,height,visibility,true);
    }
    protected Module(String n,String d,String c,Supplier<Boolean> sr,Consumer<Boolean> sw,Supplier<Float> scale,Consumer<Float> scaleSet,Supplier<Float> opacity,Consumer<Float> opacitySet,HudRenderer renderer,ToIntFunction<Minecraft> width,int height,BiPredicate<Minecraft,Boolean> visibility,boolean hudSettings) {
        this(n,d,c,sr,sw,scale,scaleSet,opacity,opacitySet,renderer,width,height,visibility,hudSettings,true);
    }
    protected Module(String n,String d,String c,Supplier<Boolean> sr,Consumer<Boolean> sw,Supplier<Float> scale,Consumer<Float> scaleSet,Supplier<Float> opacity,Consumer<Float> opacitySet,HudRenderer renderer,ToIntFunction<Minecraft> width,int height,BiPredicate<Minecraft,Boolean> visibility,boolean hudSettings,boolean accentSetting) {
        name=n;
        description=d;
        category=c;
        stateReader=sr;
        stateWriter=sw;
        scaleReader=scale;
        opacityReader=opacity;
        hudRenderer=renderer;
        hudWidth=width;
        hudHeight=height;
        hudVisibility=visibility;
        settings.add(ModuleSetting.toggle("Enabled",this::enabled,this::setEnabled));
        if (hudSettings) {
            settings.add(ModuleSetting.slider("Scale",.5,2,scaleReader,scaleSet));
            settings.add(ModuleSetting.slider("Background",.1,1,opacityReader,opacitySet));
        }
        if (accentSetting) {
            settings.add(ModuleSetting.color("Accent",()->OrchestraConfig.accent,v->OrchestraConfig.accent=v));
        }
    }
    protected final void addSetting(ModuleSetting setting) {
        settings.add(setting);
    }
    public String name() {
        return name;
    }
    public String description() {
        return description;
    }
    public String category() {
        return category;
    }
    public boolean enabled() {
        return stateReader.get();
    }
    public void setEnabled(boolean v) {
        stateWriter.accept(v);
    }
    public void toggle() {
        setEnabled(!enabled());
    }
    public List<ModuleSetting> settings() {
        return List.copyOf(settings);
    }
    public float hudScale() {
        return scaleReader.get();
    }
    int hudWidth(Minecraft mc) {
        return hudWidth==null?0:Math.round(hudWidth.applyAsInt(mc)*hudScale());
    }
    int hudHeight() {
        return Math.round(hudHeight*hudScale());
    }
    boolean shouldRenderHud(Minecraft mc,boolean preview) {
        return hudRenderer!=null&&enabled()&&hudVisibility.test(mc,preview);
    }
    void renderHud(GuiGraphics g,Minecraft mc,int x,int y,int accent,boolean preview) {
        if(!shouldRenderHud(mc,preview))return;
        g.pose().pushMatrix();
        g.pose().translate((float)x,(float)y);
        g.pose().scale(new Matrix3x2f().scaling(hudScale(),hudScale()));
        hudRenderer.render(g,mc,0,0,accent,preview);
        g.pose().popMatrix();
    }
}
