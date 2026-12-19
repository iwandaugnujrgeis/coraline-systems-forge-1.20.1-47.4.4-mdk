package net.zharok01.coralinesystems.mixin.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.zharok01.coralinesystems.client.gui.CoralineDebugOverlay;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DebugScreenOverlay.class, priority = 1500)
public abstract class DebugScreenOverlayRenderMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void coraline$render(GuiGraphics graphics, CallbackInfo callback) {
        CoralineDebugOverlay.coraline$render(this.minecraft, graphics);
        callback.cancel();
    }
}
