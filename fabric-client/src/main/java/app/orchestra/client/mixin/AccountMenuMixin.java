package app.orchestra.client.mixin;

import app.orchestra.client.accounts.LocalAccountScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class AccountMenuMixin extends Screen {
    protected AccountMenuMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void orchestra$addAccountButton(CallbackInfo ci) {
        Screen parent = (Screen) (Object) this;
        addRenderableWidget(Button.builder(Component.literal("Аккаунты"), button ->
                Minecraft.getInstance().setScreen(new LocalAccountScreen(parent)))
                .bounds(8, 8, 104, 20)
                .build());
    }
}
