package net.zharok01.coralinesystems.mixin.compat.nostalgic_tweaks;

import mod.adrenix.nostalgic.util.common.CalendarUtil;
import net.zharok01.coralinesystems.client.FestiveSeason;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CalendarUtil.class, remap = false)
public abstract class FestiveSeasonMixin {

    @Inject(method = "isChristmasTime", at = @At("HEAD"), cancellable = true)
    private static void coraline$extendNostalgicChestFestiveTextures(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(FestiveSeason.coraline$isActive());
    }
}
