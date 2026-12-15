package net.zharok01.coralinesystems.worldgen.feature;

/*
 * The crag profile and placement algorithm are adapted from Authentic Adventure:
 * https://github.com/BlueStaggo/AuthenticAdventure
 * Copyright (c) 2023-2026 BlueStaggo, MIT License.
 */

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jetbrains.annotations.NotNull;

public class StoneSpikeFeature extends Feature<NoneFeatureConfiguration> {

    private static final int MIN_SPIKE_HEIGHT = 4;
    private static final int MAX_SPIKE_HEIGHT = 21;
    private static final int MIN_SPIKE_RADIUS = 3;
    private static final int MAX_SPIKE_RADIUS = 8;

    public StoneSpikeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @SuppressWarnings({"deprecation", "null"})
    @Override
    public boolean place(@NotNull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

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

                slope *= slope;
                int columnHeight = (int) (slope * height);
                if (columnHeight == 0) {
                    continue;
                }

                int x = origin.getX() + xOffset;
                int z = origin.getZ() + zOffset;
                int groundY = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                if (groundY <= level.getMinBuildHeight()) {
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
                    if (state.isSolid()) {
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
