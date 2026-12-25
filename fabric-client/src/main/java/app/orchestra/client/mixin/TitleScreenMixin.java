package app.orchestra.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin(Component title) { super(title); }

    @Shadow protected abstract void clearWidgets();
    @Shadow protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);

    @Inject(method = "init", at = @At("TAIL"))
    private void orchestra$replaceTitleButtons(CallbackInfo ci) {
        clearWidgets();
        Minecraft client = Minecraft.getInstance();
        Screen self = (Screen) (Object) this;
        int center = width / 2;
        int y = height / 4 + 42;
        addRenderableWidget(Button.builder(Component.literal("ОДИНОЧНАЯ ИГРА"), b -> client.setScreen(new SelectWorldScreen(self)))
            .bounds(center - 105, y, 210, 24).build());
        addRenderableWidget(Button.builder(Component.literal("СЕТЕВАЯ ИГРА"), b -> client.setScreen(new JoinMultiplayerScreen(self)))
            .bounds(center - 105, y + 31, 210, 24).build());
        addRenderableWidget(Button.builder(Component.literal("НАСТРОЙКИ"), b -> client.setScreen(new OptionsScreen(self, client.options)))
            .bounds(center - 105, y + 62, 210, 24).build());
        addRenderableWidget(Button.builder(Component.literal("ВЫХОД"), b -> client.stop())
            .bounds(center - 105, y + 93, 210, 24).build());
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void orchestra$drawBrand(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        graphics.drawCenteredString(font, Component.literal("ORCHESTRA"), width / 2, 24, 0xFFE5D4FF);
        graphics.drawCenteredString(font, Component.literal("PURPLE COSMIC CLIENT"), width / 2, 38, 0xFFB78CFF);
    }
}
