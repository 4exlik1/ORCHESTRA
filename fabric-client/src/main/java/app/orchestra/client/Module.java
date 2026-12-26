package app.orchestra.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

/** A client module with persisted state and an optional HUD render event handler. */
public final class Module {
    @FunctionalInterface
    public interface HudRenderer {
        void render(GuiGraphics graphics, Minecraft client, int x, int y, int accent, boolean preview);
    }
    private final String name, description, category;
    private final Supplier<Boolean> stateReader;
    private final Consumer<Boolean> stateWriter;
    private final HudRenderer hudRenderer;
    private final ToIntFunction<Minecraft> hudWidth;
    private final int hudHeight;
    private final BiPredicate<Minecraft, Boolean> hudVisibility;

    public Module(String name, String description, String category,
                  Supplier<Boolean> stateReader, Consumer<Boolean> stateWriter,
                  HudRenderer hudRenderer, ToIntFunction<Minecraft> hudWidth,
                  int hudHeight, BiPredicate<Minecraft, Boolean> hudVisibility) {
        this.name=name; this.description=description; this.category=category;
        this.stateReader=stateReader; this.stateWriter=stateWriter;
        this.hudRenderer=hudRenderer; this.hudWidth=hudWidth;
        this.hudHeight=hudHeight; this.hudVisibility=hudVisibility;
    }
    public String name(){return name;}
    public String description(){return description;}
    public String category(){return category;}
    public boolean enabled(){return stateReader.get();}
    public void setEnabled(boolean enabled){stateWriter.accept(enabled);}
    public void toggle(){setEnabled(!enabled());}
    boolean shouldRenderHud(Minecraft client,boolean preview){
        return hudRenderer!=null&&enabled()&&hudVisibility.test(client,preview);
    }
    int hudWidth(Minecraft client){return hudWidth==null?0:hudWidth.applyAsInt(client);}
    int hudHeight(){return hudHeight;}
    void renderHud(GuiGraphics graphics,Minecraft client,int x,int y,int accent,boolean preview){
        if(shouldRenderHud(client,preview))hudRenderer.render(graphics,client,x,y,accent,preview);
    }
}
