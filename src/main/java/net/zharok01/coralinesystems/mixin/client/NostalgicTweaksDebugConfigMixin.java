package net.zharok01.coralinesystems.mixin.client;

import mod.adrenix.nostalgic.client.gui.screen.config.widget.list.RowProvider;
import mod.adrenix.nostalgic.tweak.config.CandyTweak;
import mod.adrenix.nostalgic.tweak.factory.Tweak;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = RowProvider.class, remap = false)
public abstract class NostalgicTweaksDebugConfigMixin {

    @Inject(method = "test", at = @At("HEAD"), cancellable = true, remap = false)
    private void coraline$hideOldDebugMode(Tweak<?> tweak, CallbackInfoReturnable<Boolean> callback) {
        if (tweak == CandyTweak.OLD_DEBUG) {
            callback.setReturnValue(false);
        }
    }
}
