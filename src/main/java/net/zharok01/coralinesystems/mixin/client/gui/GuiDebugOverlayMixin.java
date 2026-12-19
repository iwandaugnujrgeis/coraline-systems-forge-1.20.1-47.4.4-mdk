package net.zharok01.coralinesystems.mixin.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Gui.class, priority = 1500)
public abstract class GuiDebugOverlayMixin {

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void coraline$hideCrosshairWhileDebugIsShown(CallbackInfo callback) {
        if (Minecraft.getInstance().options.renderDebug) {
            callback.cancel();
        }
    }
}
