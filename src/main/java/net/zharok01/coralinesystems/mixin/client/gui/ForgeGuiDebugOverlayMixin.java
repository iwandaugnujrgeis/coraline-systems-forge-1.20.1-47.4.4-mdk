package net.zharok01.coralinesystems.mixin.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.zharok01.coralinesystems.client.gui.CoralineDebugOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ForgeGui.class, priority = 1500, remap = false)
public abstract class ForgeGuiDebugOverlayMixin {

    @Inject(method = "renderHUDText", at = @At("HEAD"), cancellable = true, remap = false)
    private void coraline$renderDebugText(int width, int height, GuiGraphics graphics, CallbackInfo callback) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.renderDebug) {
            CoralineDebugOverlay.coraline$render(minecraft, graphics);
            callback.cancel();
        }
    }
}
