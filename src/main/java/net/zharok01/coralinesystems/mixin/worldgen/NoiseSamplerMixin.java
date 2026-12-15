package net.zharok01.coralinesystems.mixin.worldgen;

import mod.bluestaggo.modernerbeta.api.level.chunk.noise.NoiseSampler;
import net.zharok01.coralinesystems.worldgen.RiverTerrainContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = NoiseSampler.class, remap = false)
public abstract class NoiseSamplerMixin {

    @Inject(method = "sampleNoiseY", at = @At("HEAD"))
    private void coraline$trackRiverSampleY(double deltaY, CallbackInfo ci) {
        RiverTerrainContext.coraline$setY((NoiseSampler) (Object) this, deltaY);
    }

    @Inject(method = "sampleNoiseX", at = @At("HEAD"))
    private void coraline$trackRiverSampleX(double deltaX, CallbackInfo ci) {
        RiverTerrainContext.coraline$setX((NoiseSampler) (Object) this, deltaX);
    }

    @Inject(method = "sampleNoiseZ", at = @At("RETURN"))
    private void coraline$shapeRiverDensity(double deltaZ, CallbackInfo ci) {
        RiverTerrainContext.coraline$apply((NoiseSampler) (Object) this, deltaZ);
    }
}
