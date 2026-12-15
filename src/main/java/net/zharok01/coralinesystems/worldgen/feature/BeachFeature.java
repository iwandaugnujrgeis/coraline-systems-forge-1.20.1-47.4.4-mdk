package net.zharok01.coralinesystems.worldgen.feature;

import com.mojang.serialization.Codec;
import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.zharok01.coralinesystems.worldgen.feature.config.BeachConfiguration;

import java.util.ArrayList;
import java.util.List;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
@SuppressWarnings("null")
public class BeachFeature extends Feature<BeachConfiguration> {

    private static final int SHORE_SCAN_RADIUS = 12;
    private static final int SHORE_WATER_REACH = 4;
    private static final int SHORE_WATER_VERTICAL_REACH = 3;
    private static final int MAX_ABOVE_SEA_LEVEL = 2;
    private static final int MAX_SURFACE_HEIGHT_DIFFERENCE = 5;
    private static final int MIN_LAYER_DEPTH = 2;
    private static final int MAX_LAYER_DEPTH = 4;
    private static final int PATCH_ATTEMPTS = 4;
    private static final float EDGE_WOBBLE = 0.25F;
    private static final @Nonnull TagKey<Block> REPLACEABLE_BLOCKS = BlockTags.OVERWORLD_CARVER_REPLACEABLES;
    private static final @Nonnull TagKey<Fluid> WATER_TAG = FluidTags.WATER;

    public BeachFeature(Codec<BeachConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(@Nonnull FeaturePlaceContext<BeachConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        BeachConfiguration config = context.config();
        int maxBeachSurfaceY = level.getLevel().getChunkSource().getGenerator().getSeaLevel() + MAX_ABOVE_SEA_LEVEL;

        List<BlockPos> shoreBlocks = new ArrayList<>();
        for (int offsetX = -SHORE_SCAN_RADIUS; offsetX <= SHORE_SCAN_RADIUS; offsetX++) {
            for (int offsetZ = -SHORE_SCAN_RADIUS; offsetZ <= SHORE_SCAN_RADIUS; offsetZ++) {
                int x = origin.getX() + offsetX;
                int z = origin.getZ() + offsetZ;
                int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                @Nonnull BlockPos surface = new BlockPos(x, surfaceY, z);
                if (surfaceY <= maxBeachSurfaceY
                        && Math.abs(surfaceY - origin.getY()) <= SHORE_WATER_VERTICAL_REACH + 2
                        && this.coraline$isReplaceableSurface(level, surface)
                        && this.coraline$isNearWater(level, surface)) {
                    shoreBlocks.add(surface);
                }
            }
        }

        if (shoreBlocks.isEmpty()) {
            return false;
        }

        boolean placedAny = false;

        for (int attempt = 0; attempt < PATCH_ATTEMPTS; attempt++) {
            BlockPos center = shoreBlocks.get(random.nextInt(shoreBlocks.size()));
            int radius = config.radius().sample(random);

            for (int offsetX = -radius; offsetX <= radius; offsetX++) {
                for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
                    float distance = (offsetX * offsetX + offsetZ * offsetZ) / (float) (radius * radius);
                    float edge = 1.0F + (random.nextFloat() - 0.5F) * 2.0F * EDGE_WOBBLE;
                    if (distance > edge) {
                        continue;
                    }

                    int x = center.getX() + offsetX;
                    int z = center.getZ() + offsetZ;
                    int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                    @Nonnull BlockPos surface = new BlockPos(x, surfaceY, z);
                    if (surfaceY > maxBeachSurfaceY
                            || Math.abs(surfaceY - center.getY()) > MAX_SURFACE_HEIGHT_DIFFERENCE
                            || !this.coraline$isReplaceableSurface(level, surface)
                            || !this.coraline$isNearWater(level, surface)) {
                        continue;
                    }

                    int layerDepth = MIN_LAYER_DEPTH + random.nextInt(MAX_LAYER_DEPTH - MIN_LAYER_DEPTH + 1);
                    for (int depth = 0; depth < layerDepth; depth++) {
                        @Nonnull BlockPos target = surface.below(depth);
                        @Nonnull BlockState state = level.getBlockState(target);
                        if (!state.is(REPLACEABLE_BLOCKS)
                                || !state.getFluidState().isEmpty()) {
                            break;
                        }

                        @Nonnull BlockState beachBlock = config.block();
                        level.setBlock(target, beachBlock, 2);
                        placedAny = true;
                    }
                }
            }
        }

        return placedAny;
    }

    private boolean coraline$isReplaceableSurface(WorldGenLevel level, BlockPos pos) {
        @Nonnull BlockState state = level.getBlockState(pos);
        return state.is(REPLACEABLE_BLOCKS)
                && state.getFluidState().isEmpty()
                && level.getBlockState(pos.above()).isAir();
    }

    private boolean coraline$isNearWater(WorldGenLevel level, BlockPos pos) {
        for (int distance = 1; distance <= SHORE_WATER_REACH; distance++) {
            for (@Nonnull Direction direction : Direction.Plane.HORIZONTAL) {
                @Nonnull BlockPos column = pos.relative(direction, distance);
                for (int offsetY = -SHORE_WATER_VERTICAL_REACH; offsetY <= 1; offsetY++) {
                    @Nonnull BlockPos waterPos = column.offset(0, offsetY, 0);
                    @Nonnull FluidState fluid = level.getFluidState(waterPos);
                    if (fluid.is(WATER_TAG)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
