package app.orchestra.client.modules;
import app.orchestra.client.Module;
import app.orchestra.client.ModuleSetting;
import app.orchestra.client.OrchestraClient;
import app.orchestra.client.OrchestraConfig;
public final class SprintStatusModule extends Module {
    public SprintStatusModule() {
        super("Sprint Status","Displays a status label while sprinting.","Interface",()->OrchestraConfig.sprintStatus,v->OrchestraConfig.sprintStatus=v,()->OrchestraConfig.sprintScale,v->OrchestraConfig.sprintScale=v,()->OrchestraConfig.sprintOpacity,v->OrchestraConfig.sprintOpacity=v,
        (g,mc,x,y,a,p)-> {
        String s="SPRINT  ACTIVE";OrchestraClient.panel(g,x,y,mc.font.width(s)+16,20,a,OrchestraConfig.sprintOpacity);g.drawString(mc.font,s,x+8,y+6,0xFFE9E2F2,false);},
        mc->mc.font.width("SPRINT  ACTIVE")+16,20,(mc,p)->p||(mc.player!=null&&mc.player.isSprinting()));
    }
}
