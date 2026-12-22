package net.zharok01.coralinesystems.mixin.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.SimpleStateProvider;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LakeFeature.class)
@SuppressWarnings({"deprecation", "null"})
public abstract class LakeFeatureMixin {

    private static final int HORIZONTAL_SIZE = 16;
    private static final int VERTICAL_SIZE = 8;
    private static final int WATER_SURFACE_LAYER = 4;

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void coraline$placeLegacyWaterLake(
            FeaturePlaceContext<LakeFeature.Configuration> context,
            CallbackInfoReturnable<Boolean> callback) {
        LakeFeature.Configuration configuration = context.config();
        if (!(configuration.fluid() instanceof SimpleStateProvider)) {
            return;
        }

        BlockState configuredFluid = configuration.fluid().getState(context.random(), context.origin());
        if (!configuredFluid.getFluidState().is(FluidTags.WATER)) {
            return;
        }

        callback.setReturnValue(coraline$generateLegacyWaterLake(context, configuration));
    }

    private boolean coraline$generateLegacyWaterLake(
            FeaturePlaceContext<LakeFeature.Configuration> context,
            LakeFeature.Configuration configuration) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Structure structure : level.getChunk(origin).getAllStarts().keySet()) {
            if (structures.getHolder(structures.getId(structure))
                    .map(holder -> holder.is(StructureTags.VILLAGE))
                    .orElse(false)) {
                return false;
            }
        }

        int originY = origin.getY();
        while (originY > 5 && level.getBlockState(origin.atY(originY)).isAir()) {
            --originY;
        }
        if (originY <= 4) {
            return false;
        }

        BlockPos basePos = origin.atY(originY - 4);
        boolean[] shape = new boolean[HORIZONTAL_SIZE * HORIZONTAL_SIZE * VERTICAL_SIZE];
        int ellipsoidCount = random.nextInt(4) + 4;

        for (int ellipsoid = 0; ellipsoid < ellipsoidCount; ++ellipsoid) {
            double sizeX = random.nextDouble() * 6.0 + 3.0;
            double sizeY = random.nextDouble() * 4.0 + 2.0;
            double sizeZ = random.nextDouble() * 6.0 + 3.0;
            double centerX = random.nextDouble() * (HORIZONTAL_SIZE - sizeX - 2.0) + 1.0 + sizeX / 2.0;
            double centerY = random.nextDouble() * (VERTICAL_SIZE - sizeY - 4.0) + 2.0 + sizeY / 2.0;
            double centerZ = random.nextDouble() * (HORIZONTAL_SIZE - sizeZ - 2.0) + 1.0 + sizeZ / 2.0;

            for (int x = 1; x < HORIZONTAL_SIZE - 1; ++x) {
                for (int z = 1; z < HORIZONTAL_SIZE - 1; ++z) {
                    for (int y = 1; y < VERTICAL_SIZE - 1; ++y) {
                        double normalizedX = (x - centerX) / (sizeX / 2.0);
                        double normalizedY = (y - centerY) / (sizeY / 2.0);
                        double normalizedZ = (z - centerZ) / (sizeZ / 2.0);
                        if (normalizedX * normalizedX + normalizedY * normalizedY
                                + normalizedZ * normalizedZ < 1.0) {
                            shape[(x * HORIZONTAL_SIZE + z) * VERTICAL_SIZE + y] = true;
                        }
                    }
                }
            }
        }

        BlockState fluidState = configuration.fluid().getState(random, basePos);
        if (!fluidState.getFluidState().is(FluidTags.WATER)) {
            return false;
        }

        for (int x = 0; x < HORIZONTAL_SIZE; ++x) {
            for (int z = 0; z < HORIZONTAL_SIZE; ++z) {
                for (int y = 0; y < VERTICAL_SIZE; ++y) {
                    if (coraline$isBoundary(shape, x, z, y)) {
                        BlockState boundaryState = level.getBlockState(basePos.offset(x, y, z));
                        if (y >= WATER_SURFACE_LAYER && !boundaryState.getFluidState().isEmpty()) {
                            return false;
                        }
                        if (y < WATER_SURFACE_LAYER && !boundaryState.isSolid()
                                && !boundaryState.equals(fluidState)) {
                            return false;
                        }
                    }
                }
            }
        }

        BlockState airState = Blocks.CAVE_AIR.defaultBlockState();
        for (int x = 0; x < HORIZONTAL_SIZE; ++x) {
            for (int z = 0; z < HORIZONTAL_SIZE; ++z) {
                for (int y = 0; y < VERTICAL_SIZE; ++y) {
                    if (shape[(x * HORIZONTAL_SIZE + z) * VERTICAL_SIZE + y]) {
                        BlockPos pos = basePos.offset(x, y, z);
                        if (!level.getBlockState(pos).is(BlockTags.FEATURES_CANNOT_REPLACE)) {
                            boolean isAir = y >= WATER_SURFACE_LAYER;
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

        for (int x = 0; x < HORIZONTAL_SIZE; ++x) {
            for (int z = 0; z < HORIZONTAL_SIZE; ++z) {
                for (int y = WATER_SURFACE_LAYER; y < VERTICAL_SIZE; ++y) {
                    if (shape[(x * HORIZONTAL_SIZE + z) * VERTICAL_SIZE + y]) {
                        BlockPos airPos = basePos.offset(x, y, z);
                        BlockPos floorPos = airPos.below();
                        if (level.getBlockState(floorPos).is(Blocks.DIRT)
                                && level.getBrightness(LightLayer.SKY, airPos) > 0) {
                            BlockState surfaceState = level.getBiome(airPos).is(Biomes.MUSHROOM_FIELDS)
                                    ? Blocks.MYCELIUM.defaultBlockState()
                                    : Blocks.GRASS_BLOCK.defaultBlockState();
                            level.setBlock(floorPos, surfaceState, 2);
                        }
                    }
                }
            }
        }

        BlockState barrierState = configuration.barrier().getState(random, basePos);
        if (!barrierState.isAir()) {
            for (int x = 0; x < HORIZONTAL_SIZE; ++x) {
                for (int z = 0; z < HORIZONTAL_SIZE; ++z) {
                    for (int y = 0; y < VERTICAL_SIZE; ++y) {
                        if (coraline$isBoundary(shape, x, z, y)
                                && (y < WATER_SURFACE_LAYER || random.nextInt(2) != 0)) {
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

        for (int x = 0; x < HORIZONTAL_SIZE; ++x) {
            for (int z = 0; z < HORIZONTAL_SIZE; ++z) {
                BlockPos surfacePos = basePos.offset(x, WATER_SURFACE_LAYER, z);
                if (level.getBiome(surfacePos).value().shouldFreeze(level, surfacePos, false)
                        && !level.getBlockState(surfacePos).is(BlockTags.FEATURES_CANNOT_REPLACE)) {
                    level.setBlock(surfacePos, Blocks.ICE.defaultBlockState(), 2);
                }
            }
        }

        return true;
    }

    private void coraline$markAboveForPostProcessing(WorldGenLevel level, BlockPos basePos) {
        BlockPos.MutableBlockPos pos = basePos.mutable();
        for (int step = 0; step < 2; ++step) {
            pos.move(0, 1, 0);
            if (level.getBlockState(pos).isAir()) {
                return;
            }

            level.getChunk(pos).markPosForPostprocessing(pos);
        }
    }

    private static boolean coraline$isBoundary(boolean[] shape, int x, int z, int y) {
        int index = (x * HORIZONTAL_SIZE + z) * VERTICAL_SIZE + y;
        return !shape[index]
                && ((x < HORIZONTAL_SIZE - 1 && shape[((x + 1) * HORIZONTAL_SIZE + z) * VERTICAL_SIZE + y])
                || (x > 0 && shape[((x - 1) * HORIZONTAL_SIZE + z) * VERTICAL_SIZE + y])
                || (z < HORIZONTAL_SIZE - 1 && shape[(x * HORIZONTAL_SIZE + z + 1) * VERTICAL_SIZE + y])
                || (z > 0 && shape[(x * HORIZONTAL_SIZE + z - 1) * VERTICAL_SIZE + y])
                || (y < VERTICAL_SIZE - 1 && shape[index + 1])
                || (y > 0 && shape[index - 1]));
    }
}
