package net.zharok01.coralinesystems.worldgen.feature;

import com.mojang.serialization.Codec;
import javax.annotation.Nonnull;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.zharok01.coralinesystems.block.BloodstoneBlock;
import net.zharok01.coralinesystems.registry.CoralineBlocks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BloodstoneVeinFeature extends Feature<NoneFeatureConfiguration> {
    private static final Direction[] HORIZONTAL_DIRECTIONS = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
    };
    private static final int VEIN_LENGTH_MIN = 36;
    private static final int VEIN_LENGTH_MAX = 52;
    private static final int BRANCH_LENGTH_MIN = 10;
    private static final int BRANCH_LENGTH_MAX = 20;
    private static final int MAX_BRANCH_DEPTH = 2;
    private static final int MAX_REACH = 8;
    private static final int MAX_SURFACE_STEP = 4;
    private static final int MIN_VEIN_DEPTH = 1;
    private static final int MAX_VEIN_DEPTH = 4;
    private static final int MIN_BRANCH_STEPS = 4;
    private static final float BRANCH_CHANCE = 0.05F;
    private static final float TURN_CHANCE = 0.16F;

    public BloodstoneVeinFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(@Nonnull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        Block bloodstoneBlock = CoralineBlocks.BLOODSTONE.get();
        BlockState bloodstone = bloodstoneBlock.defaultBlockState();
        BlockPos start = coraline$surfacePosition(level, origin.getX(), origin.getZ(), bloodstoneBlock);
        if (start == null) {
            return false;
        }

        int placed = coraline$placeBloodstone(
                level, start, bloodstoneBlock, bloodstone, random.nextInt(MIN_VEIN_DEPTH, MAX_VEIN_DEPTH + 1)
        );
        if (placed < 0) {
            return false;
        }

        Direction direction = HORIZONTAL_DIRECTIONS[random.nextInt(HORIZONTAL_DIRECTIONS.length)];
        int length = random.nextInt(VEIN_LENGTH_MIN, VEIN_LENGTH_MAX + 1);
        placed += coraline$growVein(
                level, random, origin, start, direction, length, 0, bloodstoneBlock, bloodstone
        );
        return placed > 0;
    }

    private static int coraline$growVein(
            @NotNull WorldGenLevel level,
            @NotNull RandomSource random,
            @NotNull BlockPos origin,
            @NotNull BlockPos start,
            @NotNull Direction startDirection,
            int length,
            int depth,
            @NotNull Block bloodstoneBlock,
            @NotNull BlockState bloodstone
    ) {
        BlockPos current = start;
        Direction direction = startDirection;
        int placed = 0;
        for (int step = 0; step < length; step++) {
            if (depth < MAX_BRANCH_DEPTH && step >= MIN_BRANCH_STEPS && random.nextFloat() < BRANCH_CHANCE) {
                Direction branchDirection = random.nextBoolean()
                        ? direction.getClockWise()
                        : direction.getCounterClockWise();
                int branchLength = random.nextInt(BRANCH_LENGTH_MIN, BRANCH_LENGTH_MAX + 1);
                placed += coraline$growVein(
                        level, random, origin, current, branchDirection, branchLength, depth + 1,
                        bloodstoneBlock, bloodstone
                );
            }

            if (step > 0 && random.nextFloat() < TURN_CHANCE) {
                direction = random.nextBoolean()
                        ? direction.getClockWise()
                        : direction.getCounterClockWise();
            }

            int nextX = current.getX() + direction.getStepX();
            int nextZ = current.getZ() + direction.getStepZ();
            if (Math.abs(nextX - origin.getX()) > MAX_REACH
                    || Math.abs(nextZ - origin.getZ()) > MAX_REACH) {
                break;
            }

            BlockPos target = coraline$surfacePosition(level, nextX, nextZ, bloodstoneBlock);
            if (target == null) {
                break;
            }
            int stepPlaced = coraline$placeConnectedStep(
                    level, random, current, target, bloodstoneBlock, bloodstone
            );
            if (stepPlaced < 0) {
                break;
            }
            placed += stepPlaced;
            current = target;
        }
        return placed;
    }

    private static int coraline$placeConnectedStep(
            @NotNull WorldGenLevel level,
            @NotNull RandomSource random,
            @NotNull BlockPos current,
            @NotNull BlockPos target,
            @NotNull Block bloodstoneBlock,
            @NotNull BlockState bloodstone
    ) {
        int verticalStep = target.getY() - current.getY();
        if (Math.abs(verticalStep) > MAX_SURFACE_STEP) {
            return -1;
        }

        int placed = 0;
        if (verticalStep > 0) {
            for (int y = current.getY(); y < target.getY(); y++) {
                int stepPlaced = coraline$replaceBlock(
                        level, new BlockPos(target.getX(), y, target.getZ()), bloodstoneBlock, bloodstone
                );
                if (stepPlaced < 0) {
                    return -1;
                }
                placed += stepPlaced;
            }
        } else if (verticalStep < 0) {
            for (int y = current.getY() - 1; y >= target.getY(); y--) {
                int stepPlaced = coraline$replaceBlock(
                        level, new BlockPos(current.getX(), y, current.getZ()), bloodstoneBlock, bloodstone
                );
                if (stepPlaced < 0) {
                    return -1;
                }
                placed += stepPlaced;
            }
        }

        int targetPlaced = coraline$placeBloodstone(
                level, target, bloodstoneBlock, bloodstone,
                random.nextInt(MIN_VEIN_DEPTH, MAX_VEIN_DEPTH + 1)
        );
        return targetPlaced < 0 ? -1 : placed + targetPlaced;
    }

    @Nullable
    private static BlockPos coraline$surfacePosition(
            @NotNull WorldGenLevel level,
            int x,
            int z,
            @NotNull Block bloodstone
    ) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        if (y <= level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) {
            return null;
        }

        BlockPos surfacePos = new BlockPos(x, y - 1, z);
        if (!level.getBlockState(surfacePos).isSolidRender(level, surfacePos)) {
            return null;
        }

        return surfacePos;
    }

    private static int coraline$placeBloodstone(
            @NotNull WorldGenLevel level,
            @NotNull BlockPos surfacePos,
            @NotNull Block bloodstoneBlock,
            @NotNull BlockState bloodstone,
            int veinDepth
    ) {
        int placed = 0;
        for (int depth = 0; depth < veinDepth; depth++) {
            BlockPos pos = surfacePos.below(depth);
            int stepPlaced = coraline$replaceBlock(level, pos, bloodstoneBlock, bloodstone);
            if (stepPlaced < 0) {
                return -1;
            }
            placed += stepPlaced;
        }
        return placed;
    }

    private static int coraline$replaceBlock(
            @NotNull WorldGenLevel level,
            @NotNull BlockPos pos,
            @NotNull Block bloodstoneBlock,
            @NotNull BlockState bloodstone
    ) {
        BlockState current = level.getBlockState(pos);
        if (current.is(bloodstoneBlock)) {
            return 0;
        }
        if (!current.isSolidRender(level, pos)) {
            return -1;
        }

        level.setBlock(pos, bloodstone, Block.UPDATE_CLIENTS);
        BloodstoneBlock.coraline$scheduleAligned(
                level, pos, bloodstoneBlock, BloodstoneBlock.SETTLED_SCAN_TICKS
        );
        return 1;
    }
}
