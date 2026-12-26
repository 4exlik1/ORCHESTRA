package app.orchestra.client.modules;
import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraClient;
import app.orchestra.client.OrchestraConfig;
public final class FpsCounterModule extends Module {
    public FpsCounterModule() {
        super("FPS Counter","Shows the current frames per second.","Information",()->OrchestraConfig.fps,v->OrchestraConfig.fps=v,()->OrchestraConfig.fpsScale,v->OrchestraConfig.fpsScale=v,()->OrchestraConfig.fpsOpacity,v->OrchestraConfig.fpsOpacity=v,
        (g,mc,x,y,a,p)-> {
        String s="FPS  "+mc.getFps();OrchestraClient.panel(g,x,y,mc.font.width(s)+16,20,a,OrchestraConfig.fpsOpacity);g.drawString(mc.font,s,x+8,y+6,0xFFE9E2F2,false);},
        mc->mc.font.width("FPS  "+mc.getFps())+16,20,(mc,p)->true);
    }
}
