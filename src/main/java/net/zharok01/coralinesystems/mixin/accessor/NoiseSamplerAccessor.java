package net.zharok01.coralinesystems.mixin.accessor;

import mod.bluestaggo.modernerbeta.api.level.chunk.noise.NoiseSampler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = NoiseSampler.class, remap = false)
public interface NoiseSamplerAccessor {

    @Accessor("density")
    double coraline$getDensity();

    @Accessor("density")
    void coraline$setDensity(double density);
}
