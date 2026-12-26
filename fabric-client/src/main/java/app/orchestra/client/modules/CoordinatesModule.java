package app.orchestra.client.modules;
import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraClient;
import app.orchestra.client.OrchestraConfig;
public final class CoordinatesModule extends Module {
    public CoordinatesModule() {
        super("Coordinates","Displays your current X, Y and Z coordinates.","Information",()->OrchestraConfig.coordinates,v->OrchestraConfig.coordinates=v,()->OrchestraConfig.coordinatesScale,v->OrchestraConfig.coordinatesScale=v,()->OrchestraConfig.coordinatesOpacity,v->OrchestraConfig.coordinatesOpacity=v,
        (g,mc,x,y,a,p)-> {
        String s=String.format("X %d   Y %d   Z %d",mc.player.getBlockX(),mc.player.getBlockY(),mc.player.getBlockZ());OrchestraClient.panel(g,x,y,mc.font.width(s)+16,20,a,OrchestraConfig.coordinatesOpacity);g.drawString(mc.font,s,x+8,y+6,0xFFE9E2F2,false);},
        mc->mc.player==null?0:mc.font.width(String.format("X %d   Y %d   Z %d",mc.player.getBlockX(),mc.player.getBlockY(),mc.player.getBlockZ()))+16,20,(mc,p)->mc.player!=null);
    }
}
