package net.zharok01.coralinesystems.mixin;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.CauldronBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CauldronBlock.class)
public abstract class CauldronBlockMixin {

    @Inject(
            method = "shouldHandlePrecipitation",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void coraline$disableSnowCauldronFilling(Level level, Biome.Precipitation precipitation, CallbackInfoReturnable<Boolean> callbackInfo) {
        if (precipitation == Biome.Precipitation.SNOW) {
            callbackInfo.setReturnValue(false);
        }
    }
}
