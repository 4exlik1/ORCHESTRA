package app.orchestra.client.modules;
import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraClient;
import app.orchestra.client.OrchestraConfig;
public final class WatermarkModule extends Module {
    public WatermarkModule() {
        super("Watermark","Shows the ORCHESTRA client label on your HUD.","Interface",()->OrchestraConfig.watermark,v->OrchestraConfig.watermark=v,()->OrchestraConfig.watermarkScale,v->OrchestraConfig.watermarkScale=v,()->OrchestraConfig.watermarkOpacity,v->OrchestraConfig.watermarkOpacity=v,
        (g,mc,x,y,a,p)-> {
        OrchestraClient.panel(g,x,y,132,22,a,OrchestraConfig.watermarkOpacity);g.drawString(mc.font,"ORCHESTRA",x+8,y+7,0xFFF4E9FF,false);g.drawString(mc.font,"CLIENT",x+91,y+7,a,false);},mc->132,22,(mc,p)->true);
    }
}
