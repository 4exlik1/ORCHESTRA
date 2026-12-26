package app.orchestra.client.mixin;

import app.orchestra.client.OrchestraConfig;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
public abstract class ImprovedChatMixin {
    private static final DateTimeFormatter ORCHESTRA$TIME = DateTimeFormatter.ofPattern("HH:mm");

    @ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true)
    private Component orchestra$addTimestamp(Component message) {
        if (!OrchestraConfig.betterMinecraft || !OrchestraConfig.betterMinecraftImprovedChat) {
            return message;
        }
        String timestamp = "[" + LocalTime.now().format(ORCHESTRA$TIME) + "] ";
        return Component.literal(timestamp).withStyle(ChatFormatting.DARK_GRAY).append(message);
    }
}
