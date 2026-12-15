package net.zharok01.coralinesystems.worldgen.feature;

/*
 * The crag profile and placement algorithm are adapted from Authentic Adventure:
 * https://github.com/BlueStaggo/AuthenticAdventure
 * Copyright (c) 2023-2026 BlueStaggo, MIT License.
 */

import com.mojang.serialization.Codec;
import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
@SuppressWarnings("null")
public class StoneSpikeFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SCAN_RADIUS = 10;
    private static final int CLUSTER_RADIUS = 6;
    private static final int MAX_SHORE_DISTANCE = 4;
    private static final int MIN_WATER_DEPTH = 0;
    private static final int MAX_WATER_DEPTH = 5;
    private static final int MIN_SPIKES = 3;
    private static final int MAX_SPIKES = 6;
    private static final int MIN_SPIKE_SPACING = 4;
    private static final int MIN_SPIKE_HEIGHT = 4;
    private static final int MAX_SPIKE_HEIGHT = 16;
    private static final int MIN_SPIKE_RADIUS = 2;
    private static final int MAX_SPIKE_RADIUS = 4;

    public StoneSpikeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(@Nonnull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        List<BlockPos> shoreSurfaces = this.coraline$collectShoreSurfaces(level, origin);
        if (shoreSurfaces.isEmpty()) {
            return false;
        }

        BlockPos anchor = shoreSurfaces.get(random.nextInt(shoreSurfaces.size()));
        List<BlockPos> clusterCandidates = new ArrayList<>();
        for (BlockPos candidate : shoreSurfaces) {
            if (Math.max(Math.abs(candidate.getX() - anchor.getX()), Math.abs(candidate.getZ() - anchor.getZ()))
                    <= CLUSTER_RADIUS) {
                clusterCandidates.add(candidate);
            }
        }

        int spikeCount = random.nextInt(MIN_SPIKES, MAX_SPIKES + 1);
        List<BlockPos> placedSpikeCenters = new ArrayList<>(spikeCount);
        boolean placedAny = false;

        while (placedSpikeCenters.size() < spikeCount && !clusterCandidates.isEmpty()) {
            BlockPos center = clusterCandidates.remove(random.nextInt(clusterCandidates.size()));
            boolean tooClose = false;
            for (BlockPos placedCenter : placedSpikeCenters) {
                int distanceX = center.getX() - placedCenter.getX();
                int distanceZ = center.getZ() - placedCenter.getZ();
                if (distanceX * distanceX + distanceZ * distanceZ < MIN_SPIKE_SPACING * MIN_SPIKE_SPACING) {
                    tooClose = true;
                    break;
                }
            }
            if (tooClose) {
                continue;
            }

            placedSpikeCenters.add(center);
            placedAny |= this.coraline$placeSpike(level, random, center);
        }

        return placedAny;
    }

    private List<BlockPos> coraline$collectShoreSurfaces(WorldGenLevel level, BlockPos origin) {
        List<BlockPos> result = new ArrayList<>();

        for (int xOffset = -SCAN_RADIUS; xOffset <= SCAN_RADIUS; xOffset++) {
            for (int zOffset = -SCAN_RADIUS; zOffset <= SCAN_RADIUS; zOffset++) {
                int x = origin.getX() + xOffset;
                int z = origin.getZ() + zOffset;
                int groundY = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                int waterDepth = surfaceY - groundY;

                if (groundY <= level.getMinBuildHeight()
                        || waterDepth < MIN_WATER_DEPTH
                        || waterDepth > MAX_WATER_DEPTH
                        || !this.coraline$isNearShore(level, x, z)) {
                    continue;
                }

                result.add(new BlockPos(x, groundY, z));
            }
        }

        return result;
    }

    private boolean coraline$isNearShore(WorldGenLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int xOffset = -MAX_SHORE_DISTANCE; xOffset <= MAX_SHORE_DISTANCE; xOffset++) {
            for (int zOffset = -MAX_SHORE_DISTANCE; zOffset <= MAX_SHORE_DISTANCE; zOffset++) {
                int shoreX = x + xOffset;
                int shoreZ = z + zOffset;
                int groundY = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, shoreX, shoreZ);
                int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, shoreX, shoreZ);
                if (surfaceY != groundY) {
                    continue;
                }

                pos.set(shoreX, surfaceY, shoreZ);
                if (level.getFluidState(pos).isEmpty()) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean coraline$placeSpike(WorldGenLevel level, RandomSource random, BlockPos center) {
        int height = random.nextInt(MIN_SPIKE_HEIGHT, MAX_SPIKE_HEIGHT + 1);
        int radius = random.nextInt(MIN_SPIKE_RADIUS, MAX_SPIKE_RADIUS + 1);
        float radiusSquared = radius * radius;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placedAny = false;

        for (int xOffset = -radius; xOffset <= radius; xOffset++) {
            for (int zOffset = -radius; zOffset <= radius; zOffset++) {
                float distanceSquared = xOffset * xOffset + zOffset * zOffset;
                float slope = 1.0F - distanceSquared / radiusSquared;
                if (slope < 0.0F) {
                    continue;
                }

                int columnHeight = (int) (slope * slope * height);
                if (columnHeight == 0) {
                    continue;
                }

                int x = center.getX() + xOffset;
                int z = center.getZ() + zOffset;
                int groundY = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                int waterDepth = surfaceY - groundY;
                if (groundY <= level.getMinBuildHeight()
                        || waterDepth < MIN_WATER_DEPTH
                        || waterDepth > MAX_WATER_DEPTH) {
                    continue;
                }

                pos.set(x, groundY - 1, z);
                if (level.getBlockState(pos).is(Blocks.GRASS_BLOCK)) {
                    level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
                }

                for (int yOffset = 0; yOffset < columnHeight; yOffset++) {
                    int y = groundY + yOffset;
                    if (y >= level.getMaxBuildHeight()) {
                        break;
                    }

                    pos.set(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (state.isCollisionShapeFullBlock(level, pos)) {
                        break;
                    }

                    level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
                    placedAny = true;
                }
            }
        }

        return placedAny;
    }
}
