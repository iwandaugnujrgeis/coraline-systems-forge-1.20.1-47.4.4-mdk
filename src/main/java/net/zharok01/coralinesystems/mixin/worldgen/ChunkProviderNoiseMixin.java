package net.zharok01.coralinesystems.mixin.worldgen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.sugar.Local;
import mod.bluestaggo.modernerbeta.api.level.chunk.ChunkProviderNoise;
import mod.bluestaggo.modernerbeta.api.level.chunk.noise.NoiseSampler;
import mod.bluestaggo.modernerbeta.util.chunk.ChunkHeightmap;
import net.zharok01.coralinesystems.mixin.accessor.ChunkProviderNoiseAccessor;
import net.zharok01.coralinesystems.worldgen.RiverTerrainContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ChunkProviderNoise.class, remap = false)
public abstract class ChunkProviderNoiseMixin {

    @WrapMethod(method = "generateTerrain")
    private void coraline$clearTerrainContext(
            ChunkAccess chunk,
            StructureManager structureAccessor,
            RandomState noiseConfig,
            int minimumCellY,
            int cellHeight,
            Operation<Void> original
    ) {
        try {
            original.call(chunk, structureAccessor, noiseConfig, minimumCellY, cellHeight);
            RiverTerrainContext.coraline$removeDetachedRiverTerrain(chunk);
        } finally {
            RiverTerrainContext.coraline$clear();
        }
    }

    @WrapMethod(method = "sampleHeightmap")
    private ChunkHeightmap coraline$clearHeightmapContext(
            LevelHeightAccessor level,
            int chunkX,
            int chunkZ,
            Operation<ChunkHeightmap> original
    ) {
        try {
            return original.call(level, chunkX, chunkZ);
        } finally {
            RiverTerrainContext.coraline$clear();
        }
    }

    @WrapOperation(
            method = "generateTerrain",
            at = @At(
                    value = "INVOKE",
                    target = "Lmod/bluestaggo/modernerbeta/api/level/chunk/noise/NoiseSampler;sampleNoiseCorners(III)V"
            )
    )
    private void coraline$bindTerrainContext(
            NoiseSampler noiseSampler,
            int subChunkX,
            int subChunkY,
            int subChunkZ,
            Operation<Void> original,
            @Local(argsOnly = true) ChunkAccess chunk
    ) {
        ChunkProviderNoise provider = (ChunkProviderNoise) (Object) this;
        ChunkProviderNoiseAccessor noiseAccessor = (ChunkProviderNoiseAccessor) (Object) provider;
        ChunkPos chunkPos = chunk.getPos();
        RiverTerrainContext.coraline$begin(
                noiseSampler,
                provider,
                chunkPos.getMinBlockX(),
                chunkPos.getMinBlockZ(),
                subChunkX,
                subChunkY,
                subChunkZ,
                noiseAccessor.coraline$getNoiseMinY()
        );
        original.call(noiseSampler, subChunkX, subChunkY, subChunkZ);
    }

    @WrapOperation(
            method = "sampleHeightmap",
            at = @At(
                    value = "INVOKE",
                    target = "Lmod/bluestaggo/modernerbeta/api/level/chunk/noise/NoiseSampler;sampleNoiseCorners(III)V"
            )
    )
    private void coraline$bindHeightmapContext(
            NoiseSampler noiseSampler,
            int subChunkX,
            int subChunkY,
            int subChunkZ,
            Operation<Void> original,
            @Local(argsOnly = true, ordinal = 0) int chunkX,
            @Local(argsOnly = true, ordinal = 1) int chunkZ
    ) {
        ChunkProviderNoise provider = (ChunkProviderNoise) (Object) this;
        ChunkProviderNoiseAccessor noiseAccessor = (ChunkProviderNoiseAccessor) (Object) provider;
        RiverTerrainContext.coraline$begin(
                noiseSampler,
                provider,
                chunkX << 4,
                chunkZ << 4,
                subChunkX,
                subChunkY,
                subChunkZ,
                noiseAccessor.coraline$getNoiseMinY()
        );
        original.call(noiseSampler, subChunkX, subChunkY, subChunkZ);
    }
}
