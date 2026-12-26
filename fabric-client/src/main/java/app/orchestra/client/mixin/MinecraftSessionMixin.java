package app.orchestra.client.mixin;

import app.orchestra.client.accounts.MinecraftUserAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Minecraft.class)
public abstract class MinecraftSessionMixin implements MinecraftUserAccess {
    @Shadow @Final @Mutable private User user;

    @Override
    public void orchestra$setUser(User user) {
        this.user = user;
    }
}
