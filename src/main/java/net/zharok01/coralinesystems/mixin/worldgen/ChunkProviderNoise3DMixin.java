package net.zharok01.coralinesystems.mixin.worldgen;

import mod.bluestaggo.modernerbeta.api.level.chunk.ChunkProviderForcedHeight;
import mod.bluestaggo.modernerbeta.level.biome.provider.fractal.ExtendedBiomeId;
import mod.bluestaggo.modernerbeta.level.chunk.provider.ChunkProviderNoise3D;
import net.zharok01.coralinesystems.mixin.accessor.ChunkProviderNoiseAccessor;
import net.zharok01.coralinesystems.mixin.accessor.ChunkProviderSeedAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkProviderNoise3D.class, remap = false)
public abstract class ChunkProviderNoise3DMixin {

    @Unique private static final int RIVER_SEARCH_RADIUS = 6;
    @Unique private static final double BASE_RIVER_HALF_WIDTH = 3.0;
    @Unique private static final double MAX_RIVER_HALF_WIDTH = 12.0;
    @Unique private static final double RIVER_BANK_WIDTH = 16.0;
    @Unique private static final double MAX_RIVER_INFLUENCE_RADIUS = MAX_RIVER_HALF_WIDTH + RIVER_BANK_WIDTH;
    @Unique private static final double RIVER_BED_NOISE_SCALE = 48.0;
    @Unique private static final double RIVER_WIDTH_NOISE_SCALE = 128.0;
    @Unique private static final double RIVER_WARP_LARGE_SCALE = 192.0;
    @Unique private static final double RIVER_WARP_SMALL_SCALE = 64.0;
    @Unique private static final double RIVER_WARP_LARGE_STRENGTH = 24.0;
    @Unique private static final double RIVER_WARP_SMALL_STRENGTH = 8.0;
    @Unique private static final long RIVER_BED_NOISE_SALT = 0x4CF5AD432745937FL;
    @Unique private static final long RIVER_WIDTH_NOISE_SALT = 0x7A3B19D65E2C840FL;
    @Unique private static final long RIVER_WARP_X_SALT = 0x6A09E667F3BCC909L;
    @Unique private static final long RIVER_WARP_Z_SALT = 0xBB67AE8584CAA73BL;

    @Inject(method = "sampleNoiseColumn", at = @At("RETURN"))
    private void coraline$shapeRiverTerrain(
            double[] primaryBuffer,
            double[] heightmapBuffer,
            int startNoiseX,
            int startNoiseZ,
            int localNoiseX,
            int localNoiseZ,
            CallbackInfo ci
    ) {
        ChunkProviderForcedHeight provider = (ChunkProviderForcedHeight) (Object) this;
        ChunkProviderNoiseAccessor noiseAccessor = (ChunkProviderNoiseAccessor) (Object) this;
        long worldSeed = ((ChunkProviderSeedAccessor) (Object) this).coraline$getSeed();
        int noiseX = startNoiseX + localNoiseX;
        int noiseZ = startNoiseZ + localNoiseZ;
        double sampleX = noiseX * 4.0;
        double sampleZ = noiseZ * 4.0;
        double warpedX = coraline$warpRiverCoordinate(worldSeed, sampleX, sampleZ, RIVER_WARP_X_SALT);
        double warpedZ = coraline$warpRiverCoordinate(worldSeed, sampleZ, sampleX, RIVER_WARP_Z_SALT);
        int warpedNoiseX = (int) Math.floor(warpedX / 4.0);
        int warpedNoiseZ = (int) Math.floor(warpedZ / 4.0);
        double riverInfluence = 0.0;
        double riverBedY = 0.0;
        int seaLevel = provider.getSeaLevel();

        for (int offsetX = -RIVER_SEARCH_RADIUS; offsetX <= RIVER_SEARCH_RADIUS; offsetX++) {
            for (int offsetZ = -RIVER_SEARCH_RADIUS; offsetZ <= RIVER_SEARCH_RADIUS; offsetZ++) {
                int riverNoiseX = warpedNoiseX + offsetX;
                int riverNoiseZ = warpedNoiseZ + offsetZ;
                double riverCenterX = (riverNoiseX + 0.5) * 4.0;
                double riverCenterZ = (riverNoiseZ + 0.5) * 4.0;
                double distanceX = warpedX - riverCenterX;
                double distanceZ = warpedZ - riverCenterZ;
                double distanceSquared = distanceX * distanceX + distanceZ * distanceZ;
                if (distanceSquared >= MAX_RIVER_INFLUENCE_RADIUS * MAX_RIVER_INFLUENCE_RADIUS) {
                    continue;
                }

                ExtendedBiomeId biome = provider.getExtendedBiomeId(riverNoiseX, riverNoiseZ);
                if (!biome.isOf(ExtendedBiomeId.RIVER.baseId())
                        && !biome.isOf(ExtendedBiomeId.FROZEN_RIVER.baseId())) {
                    continue;
                }

                double distance = Math.sqrt(distanceSquared);
                double widening = coraline$smoothstep(
                        0.62,
                        0.84,
                        coraline$valueNoise(
                                worldSeed ^ RIVER_WIDTH_NOISE_SALT,
                                riverCenterX / RIVER_WIDTH_NOISE_SCALE,
                                riverCenterZ / RIVER_WIDTH_NOISE_SCALE
                        )
                );
                double halfWidth = BASE_RIVER_HALF_WIDTH
                        + (MAX_RIVER_HALF_WIDTH - BASE_RIVER_HALF_WIDTH) * widening;
                double influence = 1.0 - coraline$smoothstep(
                        halfWidth,
                        halfWidth + RIVER_BANK_WIDTH,
                        distance
                );

                if (influence > riverInfluence) {
                    riverInfluence = influence;
                    double bedDepth = 2.5 + coraline$valueNoise(
                            worldSeed ^ RIVER_BED_NOISE_SALT,
                            riverCenterX / RIVER_BED_NOISE_SCALE,
                            riverCenterZ / RIVER_BED_NOISE_SCALE
                    ) * 1.5;
                    riverBedY = seaLevel - bedDepth;
                }

            }
        }

        if (riverInfluence == 0.0) {
            return;
        }

        for (int index = 0; index < primaryBuffer.length; index++) {
            int blockY = (index + noiseAccessor.coraline$getNoiseMinY())
                    * noiseAccessor.coraline$getNoiseResolutionVertical();
            double cutDensity = (riverBedY - blockY) / 8.0;
            primaryBuffer[index] = coraline$blendRiverDensity(primaryBuffer[index], cutDensity, riverInfluence);
            heightmapBuffer[index] = coraline$blendRiverDensity(heightmapBuffer[index], cutDensity, riverInfluence);
        }
    }

    @Unique
    private static double coraline$warpRiverCoordinate(long worldSeed, double x, double z, long salt) {
        double largeWarp = coraline$valueNoise(
                worldSeed ^ salt,
                x / RIVER_WARP_LARGE_SCALE,
                z / RIVER_WARP_LARGE_SCALE
        ) - 0.5;
        double smallWarp = coraline$valueNoise(
                worldSeed ^ Long.rotateLeft(salt, 23),
                x / RIVER_WARP_SMALL_SCALE,
                z / RIVER_WARP_SMALL_SCALE
        ) - 0.5;
        return x + largeWarp * RIVER_WARP_LARGE_STRENGTH + smallWarp * RIVER_WARP_SMALL_STRENGTH;
    }

    @Unique
    private static double coraline$blendRiverDensity(double density, double cutDensity, double influence) {
        return density + (cutDensity - density) * influence;
    }

    @Unique
    private static double coraline$smoothstep(double edge0, double edge1, double value) {
        double amount = Math.max(0.0, Math.min(1.0, (value - edge0) / (edge1 - edge0)));
        return amount * amount * (3.0 - 2.0 * amount);
    }

    @Unique
    private static double coraline$valueNoise(long noiseSeed, double x, double z) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        int x1 = x0 + 1;
        int z1 = z0 + 1;
        double blendX = x - x0;
        double blendZ = z - z0;
        blendX = blendX * blendX * (3.0 - 2.0 * blendX);
        blendZ = blendZ * blendZ * (3.0 - 2.0 * blendZ);

        double north = coraline$lerp(
                coraline$hashNoise(noiseSeed, x0, z0),
                coraline$hashNoise(noiseSeed, x1, z0),
                blendX
        );
        double south = coraline$lerp(
                coraline$hashNoise(noiseSeed, x0, z1),
                coraline$hashNoise(noiseSeed, x1, z1),
                blendX
        );
        return coraline$lerp(north, south, blendZ);
    }

    @Unique
    private static double coraline$hashNoise(long noiseSeed, int x, int z) {
        long value = noiseSeed
                ^ ((long) x * 0x9E3779B97F4A7C15L)
                ^ ((long) z * 0xC2B2AE3D27D4EB4FL);
        value = (value ^ value >>> 30) * 0xBF58476D1CE4E5B9L;
        value = (value ^ value >>> 27) * 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return (value >>> 11) * 0x1.0p-53;
    }

    @Unique
    private static double coraline$lerp(double start, double end, double amount) {
        return start + (end - start) * amount;
    }
}
