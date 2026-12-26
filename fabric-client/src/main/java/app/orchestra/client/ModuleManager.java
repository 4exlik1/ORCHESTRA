package app.orchestra.client;
import app.orchestra.client.Module;
import app.orchestra.client.modules.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import java.util.List;
/** Single registry used by ClickGUI and the HUD render event. */
public final class ModuleManager {
    private static final List<Module> MODULES=List.of(new WatermarkModule(),new CoordinatesModule(),new FpsCounterModule(),new SprintStatusModule());
    private ModuleManager() {
    }
    public static List<Module> modules() {
        return MODULES;
    }
    public static int[] hudBounds(Minecraft mc,boolean preview) {
        int width=0,height=0;
        boolean first=true;
        for(Module m:MODULES)if(m.shouldRenderHud(mc,preview)) {
            width=Math.max(width,m.hudWidth(mc));
            height+=(first?0:5)+m.hudHeight();
            first=false;
        }
        return new int[] {
        width,height};
    }
    public static void renderHud(GuiGraphics g,Minecraft mc,boolean preview) {
        if(mc.player==null)return;
        int x=OrchestraConfig.hudX,y=OrchestraConfig.hudY,a=OrchestraConfig.accentColor();
        boolean first=true;
        for(Module m:MODULES)if(m.shouldRenderHud(mc,preview)) {
            if(!first)y+=5;
            m.renderHud(g,mc,x,y,a,preview);
            y+=m.hudHeight();
            first=false;
        }
    }
}
