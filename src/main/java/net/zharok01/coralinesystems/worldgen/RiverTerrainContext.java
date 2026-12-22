package net.zharok01.coralinesystems.worldgen;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import mod.bluestaggo.modernerbeta.api.level.chunk.ChunkProviderForcedHeight;
import mod.bluestaggo.modernerbeta.api.level.chunk.ChunkProviderNoise;
import mod.bluestaggo.modernerbeta.api.level.chunk.noise.NoiseSampler;
import mod.bluestaggo.modernerbeta.util.noise.SimplexNoise;
import mod.bluestaggo.modernerbeta.level.biome.provider.fractal.ExtendedBiomeId;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.zharok01.coralinesystems.mixin.accessor.ChunkProviderNoiseAccessor;
import net.zharok01.coralinesystems.mixin.accessor.ChunkProviderSeedAccessor;
import net.zharok01.coralinesystems.mixin.accessor.NoiseSamplerAccessor;

public final class RiverTerrainContext {

    private static final int BIOME_QUART_SIZE = 4;
    private static final int DISTANCE_SEARCH_CELLS = 8;
    private static final int MAX_DETACHED_RIVER_COMPONENT_SIZE = 1024;
    private static final int[] DISTANCE_SAMPLE_OFFSETS = {-BIOME_QUART_SIZE, 0, BIOME_QUART_SIZE};
    private static final int[] DISTANCE_SAMPLE_WEIGHTS = {1, 2, 1};
    private static final double RIVER_BED_DEPTH = 1.0;
    private static final double BANK_FADE_DISTANCE = 32.0;
    private static final double BANK_RISE_PER_BLOCK = 1.0;
    private static final double BANK_EDGE_SMOOTHING = 4.0;
    private static final double DISTANCE_SMOOTHING_BIAS = 2.0;
    private static final double RIVERBED_DOWNCUT_BASE = 0.5;
    private static final double RIVERBED_DOWNCUT_AMPLITUDE = 4.0;
    private static final double RIVERBED_NOISE_SCALE = 0.03;
    private static final double RIVERBED_MID_NOISE_SCALE = 0.08;
    private static final double RIVERBED_DETAIL_NOISE_SCALE = 0.18;
    private static final double SHORE_ROUGHNESS_AMPLITUDE = 2.5;
    private static final double SHORE_NOISE_SCALE = 0.035;
    private static final double SHORE_DETAIL_NOISE_SCALE = 0.08;
    private static final double SHORE_ROUGHNESS_FADE_START = 2.0;
    private static final double SHORE_ROUGHNESS_FADE_END = 12.0;
    private static final double CHANNEL_WARP_SCALE = 0.01;
    private static final double CHANNEL_WARP_AMPLITUDE = 10.0;
    private static final double RIVER_WIDTH_BROAD_NOISE_SCALE = 0.012;
    private static final double RIVER_WIDTH_DETAIL_NOISE_SCALE = 0.035;
    private static final double RIVER_WIDTH_VARIATION_AMPLITUDE = 4.0;
    private static final double RIVER_BAY_THRESHOLD = 0.35;
    private static final double RIVER_BAY_AMPLITUDE = 4.0;
    private static final double RIVER_WIDTH_FADE_START = 16.0;
    private static final double GORGE_REGION_NOISE_SCALE = 0.0035;
    private static final double GORGE_REGION_THRESHOLD = 0.48;
    private static final double GORGE_REGION_FADE_END = 0.82;
    private static final double GORGE_CORE_FADE_START = -2.0;
    private static final double GORGE_CORE_FADE_END = 2.0;
    private static final double GORGE_WALL_NOISE_SCALE = 0.045;
    private static final double GORGE_WALL_JAGGEDNESS = 3.5;
    private static final double GORGE_DEPTH_BASE = 12.0;
    private static final double GORGE_BED_STEP_NOISE_SCALE = 0.035;
    private static final int GORGE_BED_STEP_LEVELS = 3;
    private static final double GORGE_BED_STEP_HEIGHT = 2.0;
    private static final double DENSITY_SCALE = 8.0;
    private static final long RIVERBED_NOISE_SEED_SALT = 0x6A09E667F3BCC909L;
    private static final long SHORE_NOISE_SEED_SALT = 0xBB67AE8584CAA73BL;
    private static final long CHANNEL_WARP_X_SEED_SALT = 0x3C6EF372FE94F82BL;
    private static final long CHANNEL_WARP_Z_SEED_SALT = 0xA54FF53A5F1D36F1L;
    private static final long RIVER_WIDTH_NOISE_SEED_SALT = 0x510E527FADE682D1L;
    private static final long GORGE_REGION_NOISE_SEED_SALT = 0x1F83D9ABFB41BD6BL;
    private static final long GORGE_WALL_NOISE_SEED_SALT = 0x5BE0CD19137E2179L;
    private static final long GORGE_BED_NOISE_SEED_SALT = 0xCBBB9D5DC1059ED8L;
    private static final ThreadLocal<SampleState> SAMPLE_STATE =
            ThreadLocal.withInitial(SampleState::new);

    private RiverTerrainContext() {
    }

    public static void coraline$begin(
            NoiseSampler noiseSampler,
            ChunkProviderNoise provider,
            int chunkStartX,
            int chunkStartZ,
            int subChunkX,
            int subChunkY,
            int subChunkZ,
            int noiseMinY
    ) {
        SampleState state = SAMPLE_STATE.get();
        long worldSeed = ((ChunkProviderSeedAccessor) (Object) provider).coraline$getSeed();
        int chunkX = chunkStartX >> 4;
        int chunkZ = chunkStartZ >> 4;
        if (state.provider != provider || state.chunkX != chunkX || state.chunkZ != chunkZ
                || state.worldSeed != worldSeed) {
            Arrays.fill(state.calculated, false);
            state.riverCells.clear();
            state.signedDistances.clear();
            state.provider = provider;
            state.chunkX = chunkX;
            state.chunkZ = chunkZ;
            state.worldSeed = worldSeed;
            state.riverbedNoise = new SimplexNoise(new Random(worldSeed ^ RIVERBED_NOISE_SEED_SALT));
            state.shoreNoise = new SimplexNoise(new Random(worldSeed ^ SHORE_NOISE_SEED_SALT));
            state.channelWarpXNoise = new SimplexNoise(new Random(worldSeed ^ CHANNEL_WARP_X_SEED_SALT));
            state.channelWarpZNoise = new SimplexNoise(new Random(worldSeed ^ CHANNEL_WARP_Z_SEED_SALT));
            state.riverWidthNoise = new SimplexNoise(new Random(worldSeed ^ RIVER_WIDTH_NOISE_SEED_SALT));
            state.gorgeRegionNoise = new SimplexNoise(new Random(worldSeed ^ GORGE_REGION_NOISE_SEED_SALT));
            state.gorgeWallNoise = new SimplexNoise(new Random(worldSeed ^ GORGE_WALL_NOISE_SEED_SALT));
            state.gorgeBedNoise = new SimplexNoise(new Random(worldSeed ^ GORGE_BED_NOISE_SEED_SALT));
        }

        state.noiseSampler = noiseSampler;
        state.chunkProvider = provider instanceof ChunkProviderForcedHeight forcedHeightProvider
                ? forcedHeightProvider
                : null;
        state.chunkStartX = chunkStartX;
        state.chunkStartZ = chunkStartZ;
        state.subChunkX = subChunkX;
        state.subChunkY = subChunkY;
        state.subChunkZ = subChunkZ;
        state.noiseMinY = noiseMinY;
    }

    public static void coraline$clear() {
        SAMPLE_STATE.remove();
    }

    @SuppressWarnings("null")
    public static void coraline$removeDetachedRiverTerrain(ChunkAccess chunk) {
        SampleState state = SAMPLE_STATE.get();
        ChunkProviderNoise provider = state.provider;
        if (state.chunkProvider == null || provider == null
                || chunk.getPos().x != state.chunkX || chunk.getPos().z != state.chunkZ) {
            return;
        }

        boolean hasRiverInfluence = false;
        for (int column = 0; column < state.influence.length; column++) {
            if (state.calculated[column] && state.influence[column] > 0.0) {
                hasRiverInfluence = true;
                break;
            }
        }
        if (!hasRiverInfluence) {
            return;
        }

        int minY = chunk.getMinBuildHeight();
        int height = chunk.getHeight();
        int chunkStartX = chunk.getPos().getMinBlockX();
        int chunkStartZ = chunk.getPos().getMinBlockZ();
        int volume = height * 256;
        boolean[] visited = new boolean[volume];
        int[] component = new int[volume];
        BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
        boolean removedTerrain = false;

        for (int index = 0; index < volume; index++) {
            if (visited[index]) {
                continue;
            }

            int yIndex = index >>> 8;
            int x = index >>> 4 & 15;
            int z = index & 15;
            blockPos.set(chunkStartX + x, minY + yIndex, chunkStartZ + z);
            if (!coraline$isTerrainBlock(chunk.getBlockState(blockPos))) {
                visited[index] = true;
                continue;
            }

            visited[index] = true;
            component[0] = index;
            int componentSize = 1;
            boolean touchesChunkBoundary = false;
            boolean intersectsRiverInfluence = false;

            for (int next = 0; next < componentSize; next++) {
                int componentIndex = component[next];
                int componentYIndex = componentIndex >>> 8;
                int componentX = componentIndex >>> 4 & 15;
                int componentZ = componentIndex & 15;
                int worldY = minY + componentYIndex;

                if (componentX == 0 || componentX == 15 || componentZ == 0 || componentZ == 15
                        || componentYIndex == 0 || componentYIndex == height - 1) {
                    touchesChunkBoundary = true;
                }
                int columnIndex = componentX | componentZ << 4;
                intersectsRiverInfluence |= state.calculated[columnIndex]
                        && state.influence[columnIndex] > 0.0;

                componentSize = coraline$enqueueTerrainBlock(
                        chunk, visited, component, componentSize, blockPos,
                        componentX - 1, worldY, componentZ, chunkStartX, chunkStartZ, minY, height
                );
                componentSize = coraline$enqueueTerrainBlock(
                        chunk, visited, component, componentSize, blockPos,
                        componentX + 1, worldY, componentZ, chunkStartX, chunkStartZ, minY, height
                );
                componentSize = coraline$enqueueTerrainBlock(
                        chunk, visited, component, componentSize, blockPos,
                        componentX, worldY - 1, componentZ, chunkStartX, chunkStartZ, minY, height
                );
                componentSize = coraline$enqueueTerrainBlock(
                        chunk, visited, component, componentSize, blockPos,
                        componentX, worldY + 1, componentZ, chunkStartX, chunkStartZ, minY, height
                );
                componentSize = coraline$enqueueTerrainBlock(
                        chunk, visited, component, componentSize, blockPos,
                        componentX, worldY, componentZ - 1, chunkStartX, chunkStartZ, minY, height
                );
                componentSize = coraline$enqueueTerrainBlock(
                        chunk, visited, component, componentSize, blockPos,
                        componentX, worldY, componentZ + 1, chunkStartX, chunkStartZ, minY, height
                );
            }

            if (!touchesChunkBoundary && intersectsRiverInfluence
                    && componentSize <= MAX_DETACHED_RIVER_COMPONENT_SIZE) {
                for (int componentIndex = 0; componentIndex < componentSize; componentIndex++) {
                    int blockIndex = component[componentIndex];
                    blockPos.set(
                            chunkStartX + (blockIndex >>> 4 & 15),
                            minY + (blockIndex >>> 8),
                            chunkStartZ + (blockIndex & 15)
                    );
                    chunk.setBlockState(blockPos, Blocks.AIR.defaultBlockState(), false);
                }
                removedTerrain = true;
            }
        }

        if (removedTerrain) {
            Heightmap.primeHeightmaps(
                    chunk,
                    EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG)
            );
        }
    }

    private static int coraline$enqueueTerrainBlock(
            ChunkAccess chunk,
            boolean[] visited,
            int[] component,
            int componentSize,
            BlockPos.MutableBlockPos blockPos,
            int x,
            int y,
            int z,
            int chunkStartX,
            int chunkStartZ,
            int minY,
            int height
    ) {
        if (x < 0 || x >= 16 || z < 0 || z >= 16 || y < minY || y >= minY + height) {
            return componentSize;
        }

        int index = (y - minY << 8) | (x << 4) | z;
        if (visited[index]) {
            return componentSize;
        }

        visited[index] = true;
        blockPos.set(chunkStartX + x, y, chunkStartZ + z);
        if (!coraline$isTerrainBlock(chunk.getBlockState(blockPos))) {
            return componentSize;
        }

        component[componentSize] = index;
        return componentSize + 1;
    }

    private static boolean coraline$isTerrainBlock(BlockState blockState) {
        return !blockState.isAir() && blockState.getFluidState().isEmpty();
    }

    public static void coraline$setY(NoiseSampler noiseSampler, double deltaY) {
        SampleState state = SAMPLE_STATE.get();
        if (state.noiseSampler != noiseSampler || state.chunkProvider == null) {
            return;
        }

        ChunkProviderNoiseAccessor noiseAccessor =
                (ChunkProviderNoiseAccessor) (Object) state.chunkProvider;
        state.blockY = (state.subChunkY + state.noiseMinY + deltaY)
                * noiseAccessor.coraline$getNoiseResolutionVertical();
    }

    public static void coraline$setX(NoiseSampler noiseSampler, double deltaX) {
        SampleState state = SAMPLE_STATE.get();
        if (state.noiseSampler != noiseSampler || state.chunkProvider == null) {
            return;
        }

        ChunkProviderNoiseAccessor noiseAccessor =
                (ChunkProviderNoiseAccessor) (Object) state.chunkProvider;
        state.blockX = state.chunkStartX
                + (state.subChunkX + deltaX) * noiseAccessor.coraline$getNoiseResolutionHorizontal();
    }

    public static void coraline$apply(NoiseSampler noiseSampler, double deltaZ) {
        SampleState state = SAMPLE_STATE.get();
        if (state.noiseSampler != noiseSampler || state.chunkProvider == null) {
            return;
        }

        ChunkProviderNoiseAccessor noiseAccessor =
                (ChunkProviderNoiseAccessor) (Object) state.chunkProvider;
        int blockX = (int) Math.round(state.blockX);
        int blockY = (int) Math.round(state.blockY);
        int blockZ = (int) Math.round(state.chunkStartZ
                + (state.subChunkZ + deltaZ) * noiseAccessor.coraline$getNoiseResolutionHorizontal());
        int bedY = state.chunkProvider.getSeaLevel() - (int) RIVER_BED_DEPTH;

        int cacheIndex = (blockX & 15) | ((blockZ & 15) << 4);
        if (!state.calculated[cacheIndex]) {
            coraline$calculateRiverProfile(
                    state,
                    blockX,
                    blockZ,
                    cacheIndex,
                    bedY
            );
        }

        double influence = state.influence[cacheIndex];
        if (influence == 0.0) {
            return;
        }

        double targetSurfaceY = state.targetSurfaceY[cacheIndex]
                + DENSITY_SCALE * (1.0 - influence);
        if (blockY < targetSurfaceY) {
            return;
        }

        NoiseSamplerAccessor samplerAccessor = (NoiseSamplerAccessor) (Object) noiseSampler;
        double density = samplerAccessor.coraline$getDensity();
        double targetDensity = (targetSurfaceY - blockY) / DENSITY_SCALE;
        samplerAccessor.coraline$setDensity(Math.min(density, targetDensity));
    }

    private static void coraline$calculateRiverProfile(
            SampleState state,
            int blockX,
            int blockZ,
            int cacheIndex,
            int bedY
    ) {
        double signedDistance = coraline$smoothSignedRiverDistance(state, blockX, blockZ);
        double outsideDistance = Math.max(0.0, -signedDistance);
        state.influence[cacheIndex] = 1.0
                - coraline$smootherstep(0.0, BANK_FADE_DISTANCE, outsideDistance);
        double smoothedRise = outsideDistance
                * coraline$smootherstep(0.0, BANK_EDGE_SMOOTHING, outsideDistance);
        double bedNoiseWeight = coraline$smootherstep(-2.0, 2.0, signedDistance);
        double bedDowncut = coraline$riverbedDowncut(state, blockX, blockZ);
        double gorgeDowncut = coraline$gorgeDowncut(state, blockX, blockZ, signedDistance);
        state.targetSurfaceY[cacheIndex] = bedY
                + smoothedRise * BANK_RISE_PER_BLOCK
                - bedDowncut * bedNoiseWeight
                - gorgeDowncut;
        state.calculated[cacheIndex] = true;
    }

    private static double coraline$gorgeDowncut(
            SampleState state,
            int blockX,
            int blockZ,
            double signedDistance
    ) {
        double regionNoise = state.gorgeRegionNoise.sample(
                blockX,
                blockZ,
                GORGE_REGION_NOISE_SCALE,
                GORGE_REGION_NOISE_SCALE
        );
        double regionWeight = coraline$smootherstep(
                GORGE_REGION_THRESHOLD,
                GORGE_REGION_FADE_END,
                regionNoise
        );
        if (regionWeight == 0.0) {
            return 0.0;
        }

        double wallNoise = state.gorgeWallNoise.sample(
                blockX,
                blockZ,
                GORGE_WALL_NOISE_SCALE,
                GORGE_WALL_NOISE_SCALE
        );
        double gorgeCoreWeight = coraline$smootherstep(
                GORGE_CORE_FADE_START,
                GORGE_CORE_FADE_END,
                signedDistance + wallNoise * GORGE_WALL_JAGGEDNESS
        );
        if (gorgeCoreWeight == 0.0) {
            return 0.0;
        }

        double bedNoise = state.gorgeBedNoise.sample(
                blockX,
                blockZ,
                GORGE_BED_STEP_NOISE_SCALE,
                GORGE_BED_STEP_NOISE_SCALE
        );
        double normalizedBedNoise = (Math.max(-1.0, Math.min(1.0, bedNoise)) + 1.0) * 0.5;
        int bedStep = Math.min(
                GORGE_BED_STEP_LEVELS,
                (int) (normalizedBedNoise * (GORGE_BED_STEP_LEVELS + 1))
        );
        double steppedDepth = GORGE_DEPTH_BASE + bedStep * GORGE_BED_STEP_HEIGHT;
        return steppedDepth * regionWeight * gorgeCoreWeight;
    }

    private static double coraline$riverbedDowncut(SampleState state, int blockX, int blockZ) {
        double broadNoise = state.riverbedNoise.sample(
                blockX,
                blockZ,
                RIVERBED_NOISE_SCALE,
                RIVERBED_NOISE_SCALE
        );
        double midNoise = state.riverbedNoise.sample(
                blockX,
                blockZ,
                RIVERBED_MID_NOISE_SCALE,
                RIVERBED_MID_NOISE_SCALE
        );
        double detailNoise = state.riverbedNoise.sample(
                blockX,
                blockZ,
                RIVERBED_DETAIL_NOISE_SCALE,
                RIVERBED_DETAIL_NOISE_SCALE
        );
        double variation = broadNoise * 0.45 + midNoise * 0.35 + detailNoise * 0.2;
        double normalizedNoise = (Math.max(-1.0, Math.min(1.0, variation)) + 1.0) * 0.5;
        return RIVERBED_DOWNCUT_BASE + normalizedNoise * RIVERBED_DOWNCUT_AMPLITUDE;
    }

    private static double coraline$smoothSignedRiverDistance(
            SampleState state,
            int blockX,
            int blockZ
    ) {
        double weightedDistance = 0.0;
        int totalWeight = 0;
        boolean noRiverInRange = true;
        for (int offsetX = 0; offsetX < DISTANCE_SAMPLE_OFFSETS.length; offsetX++) {
            for (int offsetZ = 0; offsetZ < DISTANCE_SAMPLE_OFFSETS.length; offsetZ++) {
                int sampleX = blockX + DISTANCE_SAMPLE_OFFSETS[offsetX];
                int sampleZ = blockZ + DISTANCE_SAMPLE_OFFSETS[offsetZ];
                long sampleKey = coraline$coordinateKey(sampleX, sampleZ);
                Double signedDistance = state.signedDistances.get(sampleKey);
                if (signedDistance == null) {
                    signedDistance = coraline$signedRiverDistance(state, sampleX, sampleZ);
                    state.signedDistances.put(sampleKey, signedDistance);
                }

                noRiverInRange &= signedDistance <= -BANK_FADE_DISTANCE;
                int weight = DISTANCE_SAMPLE_WEIGHTS[offsetX] * DISTANCE_SAMPLE_WEIGHTS[offsetZ];
                weightedDistance += signedDistance * weight;
                totalWeight += weight;
            }
        }

        if (noRiverInRange) {
            return -BANK_FADE_DISTANCE;
        }

        double smoothedDistance = Math.max(
                -BANK_FADE_DISTANCE,
                weightedDistance / totalWeight + DISTANCE_SMOOTHING_BIAS
        );
        double variableWidthDistance = coraline$varyRiverWidth(state, blockX, blockZ, smoothedDistance);
        return coraline$roughenShoreline(state, blockX, blockZ, variableWidthDistance);
    }

    private static double coraline$varyRiverWidth(
            SampleState state,
            int blockX,
            int blockZ,
            double signedDistance
    ) {
        double widthWeight = 1.0 - coraline$smootherstep(
                RIVER_WIDTH_FADE_START,
                BANK_FADE_DISTANCE,
                Math.abs(signedDistance)
        );
        if (widthWeight == 0.0) {
            return signedDistance;
        }

        double broadNoise = state.riverWidthNoise.sample(
                blockX,
                blockZ,
                RIVER_WIDTH_BROAD_NOISE_SCALE,
                RIVER_WIDTH_BROAD_NOISE_SCALE
        );
        double detailNoise = state.riverWidthNoise.sample(
                blockX,
                blockZ,
                RIVER_WIDTH_DETAIL_NOISE_SCALE,
                RIVER_WIDTH_DETAIL_NOISE_SCALE
        );
        double variation = Math.max(-1.0, Math.min(1.0, broadNoise * 0.75 + detailNoise * 0.25));
        double bayWeight = coraline$smootherstep(RIVER_BAY_THRESHOLD, 0.8, broadNoise);
        double widthOffset = variation * RIVER_WIDTH_VARIATION_AMPLITUDE
                + bayWeight * RIVER_BAY_AMPLITUDE;
        return signedDistance + widthOffset * widthWeight;
    }

    private static double coraline$roughenShoreline(
            SampleState state,
            int blockX,
            int blockZ,
            double signedDistance
    ) {
        double shoreWeight = 1.0 - coraline$smootherstep(
                SHORE_ROUGHNESS_FADE_START,
                SHORE_ROUGHNESS_FADE_END,
                Math.abs(signedDistance)
        );
        if (shoreWeight == 0.0) {
            return signedDistance;
        }

        double broadNoise = state.shoreNoise.sample(
                blockX,
                blockZ,
                SHORE_NOISE_SCALE,
                SHORE_NOISE_SCALE
        );
        double detailNoise = state.shoreNoise.sample(
                blockX,
                blockZ,
                SHORE_DETAIL_NOISE_SCALE,
                SHORE_DETAIL_NOISE_SCALE
        );
        double variation = Math.max(-1.0, Math.min(1.0, broadNoise * 0.75 + detailNoise * 0.25));
        return signedDistance + variation * SHORE_ROUGHNESS_AMPLITUDE * shoreWeight;
    }

    private static double coraline$signedRiverDistance(
            SampleState state,
            int blockX,
            int blockZ
    ) {
        double warpedX = blockX + state.channelWarpXNoise.sample(
                blockX,
                blockZ,
                CHANNEL_WARP_SCALE,
                CHANNEL_WARP_SCALE
        ) * CHANNEL_WARP_AMPLITUDE;
        double warpedZ = blockZ + state.channelWarpZNoise.sample(
                blockX,
                blockZ,
                CHANNEL_WARP_SCALE,
                CHANNEL_WARP_SCALE
        ) * CHANNEL_WARP_AMPLITUDE;
        double sampleX = warpedX + 0.5;
        double sampleZ = warpedZ + 0.5;
        int quartX = (int) Math.floor(sampleX / BIOME_QUART_SIZE);
        int quartZ = (int) Math.floor(sampleZ / BIOME_QUART_SIZE);
        double nearestRiverSquared = Double.POSITIVE_INFINITY;
        double nearestNonRiverSquared = Double.POSITIVE_INFINITY;

        for (int offsetX = -DISTANCE_SEARCH_CELLS; offsetX <= DISTANCE_SEARCH_CELLS; offsetX++) {
            int cellX = quartX + offsetX;
            double minX = cellX * (double) BIOME_QUART_SIZE;
            double distanceX = Math.max(Math.max(minX - sampleX, 0.0), sampleX - minX - BIOME_QUART_SIZE);
            for (int offsetZ = -DISTANCE_SEARCH_CELLS; offsetZ <= DISTANCE_SEARCH_CELLS; offsetZ++) {
                int cellZ = quartZ + offsetZ;
                double minZ = cellZ * (double) BIOME_QUART_SIZE;
                double distanceZ = Math.max(Math.max(minZ - sampleZ, 0.0), sampleZ - minZ - BIOME_QUART_SIZE);
                double distanceSquared = distanceX * distanceX + distanceZ * distanceZ;
                if (coraline$isRiverCell(state, cellX, cellZ)) {
                    nearestRiverSquared = Math.min(nearestRiverSquared, distanceSquared);
                } else {
                    nearestNonRiverSquared = Math.min(nearestNonRiverSquared, distanceSquared);
                }
            }
        }

        if (nearestRiverSquared == Double.POSITIVE_INFINITY) {
            return -BANK_FADE_DISTANCE;
        }
        if (nearestNonRiverSquared == Double.POSITIVE_INFINITY) {
            return BANK_FADE_DISTANCE;
        }

        return Math.sqrt(nearestNonRiverSquared) - Math.sqrt(nearestRiverSquared);
    }

    private static boolean coraline$isRiverCell(SampleState state, int cellX, int cellZ) {
        long cellKey = coraline$coordinateKey(cellX, cellZ);
        Boolean isRiver = state.riverCells.get(cellKey);
        if (isRiver == null) {
            ExtendedBiomeId biome = state.chunkProvider.getExtendedBiomeId(cellX, cellZ);
            isRiver = biome.isOf(ExtendedBiomeId.RIVER.baseId())
                    || biome.isOf(ExtendedBiomeId.FROZEN_RIVER.baseId());
            state.riverCells.put(cellKey, isRiver);
        }

        return isRiver;
    }

    private static long coraline$coordinateKey(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    private static double coraline$smootherstep(double edge0, double edge1, double value) {
        double amount = Math.max(0.0, Math.min(1.0, (value - edge0) / (edge1 - edge0)));
        return amount * amount * amount * (amount * (amount * 6.0 - 15.0) + 10.0);
    }

    private static final class SampleState {
        private final double[] influence = new double[256];
        private final double[] targetSurfaceY = new double[256];
        private final boolean[] calculated = new boolean[256];
        private final Map<Long, Boolean> riverCells = new HashMap<>();
        private final Map<Long, Double> signedDistances = new HashMap<>();
        private SimplexNoise riverbedNoise;
        private SimplexNoise shoreNoise;
        private SimplexNoise channelWarpXNoise;
        private SimplexNoise channelWarpZNoise;
        private SimplexNoise riverWidthNoise;
        private SimplexNoise gorgeRegionNoise;
        private SimplexNoise gorgeWallNoise;
        private SimplexNoise gorgeBedNoise;
        private ChunkProviderNoise provider;
        private ChunkProviderForcedHeight chunkProvider;
        private NoiseSampler noiseSampler;
        private int chunkX;
        private int chunkZ;
        private long worldSeed;
        private int chunkStartX;
        private int chunkStartZ;
        private int subChunkX;
        private int subChunkY;
        private int subChunkZ;
        private int noiseMinY;
        private double blockX;
        private double blockY;
    }
}
