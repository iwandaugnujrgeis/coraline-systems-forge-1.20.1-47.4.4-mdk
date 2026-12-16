package net.zharok01.coralinesystems.mixin.worldgen;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mod.bluestaggo.modernerbeta.api.level.chunk.ChunkProviderForcedHeight;
import mod.bluestaggo.modernerbeta.level.biome.HeightConfig;
import mod.bluestaggo.modernerbeta.level.biome.provider.fractal.ExtendedBiomeId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ChunkProviderForcedHeight.class, remap = false)
public abstract class ChunkProviderForcedHeightMixin {

    private static final HeightConfig CORALINE_NEUTRAL_RIVER_HEIGHT = new HeightConfig(0.0F, 0.0F);

    @ModifyReturnValue(method = "getHeightConfigOfBiome", at = @At("RETURN"))
    private HeightConfig coraline$removeDefaultRiverDepth(
            HeightConfig heightConfig,
            ExtendedBiomeId biome
    ) {
        boolean river = biome.isOf(ExtendedBiomeId.RIVER.baseId())
                || biome.isOf(ExtendedBiomeId.FROZEN_RIVER.baseId());
        boolean betaDefault = heightConfig.depth() == HeightConfig.RIVER.depth()
                && heightConfig.scale() == HeightConfig.RIVER.scale();
        return river && betaDefault ? CORALINE_NEUTRAL_RIVER_HEIGHT : heightConfig;
    }
}
