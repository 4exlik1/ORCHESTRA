package app.orchestra.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import java.util.List;

/** Single registry used by ClickGUI and the HUD render event. */
public final class ModuleManager {
    private static final List<Module> MODULES=List.of(
        new Module("Watermark","Shows the ORCHESTRA client label on your HUD.","Interface",
            ()->OrchestraConfig.watermark,v->OrchestraConfig.watermark=v,
            (g,mc,x,y,a,p)->{
                OrchestraClient.panel(g,x,y,132,22,a);
                g.drawString(mc.font,"ORCHESTRA",x+8,y+7,0xFFF4E9FF,false);
                g.drawString(mc.font,"CLIENT",x+91,y+7,a,false);
            },mc->132,22,(mc,preview)->true),
        new Module("Coordinates","Displays your current X, Y and Z coordinates.","Information",
            ()->OrchestraConfig.coordinates,v->OrchestraConfig.coordinates=v,
            (g,mc,x,y,a,p)->{
                String s=String.format("X %d   Y %d   Z %d",mc.player.getBlockX(),mc.player.getBlockY(),mc.player.getBlockZ());
                OrchestraClient.panel(g,x,y,mc.font.width(s)+16,20,a);
                g.drawString(mc.font,s,x+8,y+6,0xFFE9E2F2,false);
            },mc->mc.player==null?0:mc.font.width(String.format("X %d   Y %d   Z %d",mc.player.getBlockX(),mc.player.getBlockY(),mc.player.getBlockZ()))+16,20,(mc,preview)->mc.player!=null),
        new Module("FPS Counter","Shows the current frames per second.","Information",
            ()->OrchestraConfig.fps,v->OrchestraConfig.fps=v,
            (g,mc,x,y,a,p)->{
                String s="FPS  "+mc.getFps();
                OrchestraClient.panel(g,x,y,mc.font.width(s)+16,20,a);
                g.drawString(mc.font,s,x+8,y+6,0xFFE9E2F2,false);
            },mc->mc.font.width("FPS  "+mc.getFps())+16,20,(mc,preview)->true),
        new Module("Sprint Status","Displays a status label while sprinting.","Interface",
            ()->OrchestraConfig.sprintStatus,v->OrchestraConfig.sprintStatus=v,
            (g,mc,x,y,a,p)->{
                String s="SPRINT  ACTIVE";
                OrchestraClient.panel(g,x,y,mc.font.width(s)+16,20,a);
                g.drawString(mc.font,s,x+8,y+6,0xFFE9E2F2,false);
            },mc->mc.font.width("SPRINT  ACTIVE")+16,20,(mc,preview)->preview||(mc.player!=null&&mc.player.isSprinting()))
    );
    private ModuleManager(){}
    public static List<Module> modules(){return MODULES;}
    public static int[] hudBounds(Minecraft mc,boolean preview){
        int width=0,height=0,count=0;
        for(Module m:MODULES)if(m.shouldRenderHud(mc,preview)){
            width=Math.max(width,m.hudWidth(mc));
            count++;
            height=(count-1)*25+m.hudHeight();
        }
        return new int[]{width,height};
    }
    public static void renderHud(GuiGraphics g,Minecraft mc,boolean preview){
        if(mc.player==null)return;
        int x=OrchestraConfig.hudX,y=OrchestraConfig.hudY,a=OrchestraConfig.accentColor();
        for(Module m:MODULES)if(m.shouldRenderHud(mc,preview)){
            m.renderHud(g,mc,x,y,a,preview);
            y+=25;
        }
    }
}
