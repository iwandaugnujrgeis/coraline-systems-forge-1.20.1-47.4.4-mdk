package net.zharok01.coralinesystems.mixin.accessor;

import mod.bluestaggo.modernerbeta.api.level.chunk.ChunkProviderNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ChunkProviderNoise.class, remap = false)
public interface ChunkProviderNoiseAccessor {

    @Accessor("noiseMinY")
    int coraline$getNoiseMinY();

    @Accessor("noiseResolutionVertical")
    int coraline$getNoiseResolutionVertical();

    @Accessor("noiseResolutionHorizontal")
    int coraline$getNoiseResolutionHorizontal();
}
