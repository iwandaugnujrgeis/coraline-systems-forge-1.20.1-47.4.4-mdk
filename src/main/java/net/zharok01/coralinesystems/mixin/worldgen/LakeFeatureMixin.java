package net.zharok01.coralinesystems.mixin.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.SimpleStateProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LakeFeature.class)
@SuppressWarnings({"deprecation", "null"})
public abstract class LakeFeatureMixin {

    private static final int VANILLA_HORIZONTAL_SIZE = 16;
    private static final int VERTICAL_SIZE = 8;
    private static final double MIN_WATER_LAKE_AREA_FACTOR = 3.0;
    private static final double MAX_WATER_LAKE_AREA_FACTOR = 5.0;

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void coraline$expandWaterLakes(
            FeaturePlaceContext<LakeFeature.Configuration> context,
            CallbackInfoReturnable<Boolean> callback) {
        LakeFeature.Configuration configuration = context.config();
        if (!(configuration.fluid() instanceof SimpleStateProvider)) {
            return;
        }

        BlockPos origin = context.origin();
        BlockState fluidState = configuration.fluid().getState(context.random(), origin.below(4));
        if (!fluidState.getFluidState().is(FluidTags.WATER)) {
            return;
        }

        callback.setReturnValue(coraline$placeExpandedWaterLake(context, fluidState));
    }

    private boolean coraline$placeExpandedWaterLake(
            FeaturePlaceContext<LakeFeature.Configuration> context,
            BlockState fluidState) {
        BlockPos origin = context.origin();
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        LakeFeature.Configuration configuration = context.config();
        if (origin.getY() <= level.getMinBuildHeight() + 4) {
            return false;
        }

        double areaFactor = random.nextDouble()
                * (MAX_WATER_LAKE_AREA_FACTOR - MIN_WATER_LAKE_AREA_FACTOR)
                + MIN_WATER_LAKE_AREA_FACTOR;
        double horizontalScale = Math.sqrt(areaFactor);
        int horizontalSize = (int) Math.ceil(VANILLA_HORIZONTAL_SIZE * horizontalScale);
        BlockPos basePos = origin.offset(-horizontalSize / 2, -4, -horizontalSize / 2);
        boolean[] shape = new boolean[horizontalSize * horizontalSize * VERTICAL_SIZE];
        int ellipsoidCount = random.nextInt(4) + 4;

        for (int ellipsoid = 0; ellipsoid < ellipsoidCount; ++ellipsoid) {
            double sizeX = (random.nextDouble() * 6.0 + 3.0) * horizontalScale;
            double sizeY = random.nextDouble() * 4.0 + 2.0;
            double sizeZ = (random.nextDouble() * 6.0 + 3.0) * horizontalScale;
            double centerX = random.nextDouble()
                    * (horizontalSize - sizeX - 2.0 * horizontalScale)
                    + horizontalScale + sizeX / 2.0;
            double centerY = random.nextDouble() * (VERTICAL_SIZE - sizeY - 4.0)
                    + 2.0 + sizeY / 2.0;
            double centerZ = random.nextDouble()
                    * (horizontalSize - sizeZ - 2.0 * horizontalScale)
                    + horizontalScale + sizeZ / 2.0;

            for (int x = 1; x < horizontalSize - 1; ++x) {
                for (int z = 1; z < horizontalSize - 1; ++z) {
                    for (int y = 1; y < VERTICAL_SIZE - 1; ++y) {
                        double normalizedX = (x - centerX) / (sizeX / 2.0);
                        double normalizedY = (y - centerY) / (sizeY / 2.0);
                        double normalizedZ = (z - centerZ) / (sizeZ / 2.0);
                        if (normalizedX * normalizedX + normalizedY * normalizedY
                                + normalizedZ * normalizedZ < 1.0) {
                            shape[(x * horizontalSize + z) * VERTICAL_SIZE + y] = true;
                        }
                    }
                }
            }
        }

        for (int x = 0; x < horizontalSize; ++x) {
            for (int z = 0; z < horizontalSize; ++z) {
                for (int y = 0; y < VERTICAL_SIZE; ++y) {
                    if (coraline$isBoundary(shape, horizontalSize, x, z, y)) {
                        BlockState existingState = level.getBlockState(basePos.offset(x, y, z));
                        if (y >= 4 && existingState.liquid()) {
                            return false;
                        }

                        if (y < 4 && !existingState.isSolid() && existingState != fluidState) {
                            return false;
                        }
                    }
                }
            }
        }

        BlockState airState = Blocks.CAVE_AIR.defaultBlockState();
        for (int x = 0; x < horizontalSize; ++x) {
            for (int z = 0; z < horizontalSize; ++z) {
                for (int y = 0; y < VERTICAL_SIZE; ++y) {
                    if (shape[(x * horizontalSize + z) * VERTICAL_SIZE + y]) {
                        BlockPos pos = basePos.offset(x, y, z);
                        if (!level.getBlockState(pos).is(BlockTags.FEATURES_CANNOT_REPLACE)) {
                            boolean isAir = y >= 4;
                            level.setBlock(pos, isAir ? airState : fluidState, 2);
                            if (isAir) {
                                level.scheduleTick(pos, airState.getBlock(), 0);
                                coraline$markAboveForPostProcessing(level, pos);
                            }
                        }
                    }
                }
            }
        }

        BlockState barrierState = configuration.barrier().getState(random, basePos);
        if (!barrierState.isAir()) {
            for (int x = 0; x < horizontalSize; ++x) {
                for (int z = 0; z < horizontalSize; ++z) {
                    for (int y = 0; y < VERTICAL_SIZE; ++y) {
                        if (coraline$isBoundary(shape, horizontalSize, x, z, y)
                                && (y < 4 || random.nextInt(2) != 0)) {
                            BlockPos pos = basePos.offset(x, y, z);
                            BlockState existingState = level.getBlockState(pos);
                            if (existingState.isSolid()
                                    && !existingState.is(BlockTags.LAVA_POOL_STONE_CANNOT_REPLACE)) {
                                level.setBlock(pos, barrierState, 2);
                                coraline$markAboveForPostProcessing(level, pos);
                            }
                        }
                    }
                }
            }
        }

        if (fluidState.getFluidState().is(FluidTags.WATER)) {
            for (int x = 0; x < horizontalSize; ++x) {
                for (int z = 0; z < horizontalSize; ++z) {
                    BlockPos surfacePos = basePos.offset(x, 4, z);
                    Biome biome = level.getBiome(surfacePos).value();
                    if (biome.shouldFreeze(level, surfacePos, false)
                            && !level.getBlockState(surfacePos).is(BlockTags.FEATURES_CANNOT_REPLACE)) {
                        level.setBlock(surfacePos, Blocks.ICE.defaultBlockState(), 2);
                    }
                }
            }
        }

        return true;
    }

    private void coraline$markAboveForPostProcessing(WorldGenLevel level, BlockPos basePos) {
        BlockPos.MutableBlockPos pos = basePos.mutable();
        for (int step = 0; step < 2; ++step) {
            pos.move(Direction.UP);
            if (level.getBlockState(pos).isAir()) {
                return;
            }

            level.getChunk(pos).markPosForPostprocessing(pos);
        }
    }

    private static boolean coraline$isBoundary(boolean[] shape, int horizontalSize, int x, int z, int y) {
        int index = (x * horizontalSize + z) * VERTICAL_SIZE + y;
        return !shape[index]
                && ((x < horizontalSize - 1 && shape[((x + 1) * horizontalSize + z) * VERTICAL_SIZE + y])
                || (x > 0 && shape[((x - 1) * horizontalSize + z) * VERTICAL_SIZE + y])
                || (z < horizontalSize - 1 && shape[(x * horizontalSize + z + 1) * VERTICAL_SIZE + y])
                || (z > 0 && shape[(x * horizontalSize + z - 1) * VERTICAL_SIZE + y])
                || (y < VERTICAL_SIZE - 1 && shape[index + 1])
                || (y > 0 && shape[index - 1]));
    }
}
