package net.zharok01.coralinesystems.worldgen.feature;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

@SuppressWarnings("null")
public class LegacyFancyOakFeature extends Feature<NoneFeatureConfiguration> {
    private static final int HEIGHT_LIMIT_BASE = 5;
    private static final int HEIGHT_LIMIT_RANDOM = 12;
    private static final int LEAF_DISTANCE_LIMIT = 4;
    private static final double HEIGHT_ATTENUATION = 0.618D;
    private static final double BRANCH_SLOPE = 0.381D;
    private static final double BRANCH_LENGTH_FACTOR = 0.328D;
    private static final double LEAF_NODE_DENSITY_FACTOR = 1.382D;
    private static final double LEAF_LAYER_CIRCLE_THRESHOLD = 0.618D;
    private static final double LEAF_LAYER_PI = 3.14159D;
    private static final int[] X_MAJOR_OTHER_AXES = {2, 1};
    private static final int[] Y_MAJOR_OTHER_AXES = {0, 2};
    private static final int[] Z_MAJOR_OTHER_AXES = {0, 1};

    public LegacyFancyOakFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        Random random = new Random(context.random().nextLong());
        int heightLimit = HEIGHT_LIMIT_BASE + random.nextInt(HEIGHT_LIMIT_RANDOM);

        if (origin.getY() <= level.getMinBuildHeight()) {
            return false;
        }

        BlockState groundState = level.getBlockState(origin.below());
        if (!groundState.is(Blocks.GRASS_BLOCK) && !groundState.is(Blocks.DIRT)) {
            return false;
        }

        heightLimit = Math.min(heightLimit, level.getMaxBuildHeight() - origin.getY());
        if (heightLimit < HEIGHT_LIMIT_BASE) {
            return false;
        }

        int obstructedHeight = this.coraline$checkBlockLine(
                level,
                origin,
                origin.above(heightLimit - 1)
        );
        if (obstructedHeight != -1) {
            if (obstructedHeight < 6) {
                return false;
            }
            heightLimit = obstructedHeight;
        }

        int trunkHeight = (int) (heightLimit * HEIGHT_ATTENUATION);
        List<LeafNode> leafNodes = this.coraline$generateLeafNodeList(level, origin, heightLimit, trunkHeight, random);
        Set<BlockPos> leafPositions = new HashSet<>();
        Set<BlockPos> logPositions = new HashSet<>();
        BlockState leavesState = Blocks.OAK_LEAVES.defaultBlockState();
        BlockState logState = Blocks.OAK_LOG.defaultBlockState();

        for (LeafNode leafNode : leafNodes) {
            for (int layer = 0; layer < LEAF_DISTANCE_LIMIT; layer++) {
                int radius = layer == 0 || layer == LEAF_DISTANCE_LIMIT - 1 ? 2 : 3;
                this.coraline$generateTreeLayer(
                        level,
                        leafNode.foliagePos().above(layer),
                        radius,
                        leavesState,
                        leafPositions
                );
            }
        }

        this.coraline$placeBlockLine(level, origin, origin.above(trunkHeight), logState, leafPositions, logPositions);
        for (LeafNode leafNode : leafNodes) {
            int branchHeight = leafNode.branchBaseY() - origin.getY();
            if ((double) branchHeight >= (double) heightLimit * 0.2D) {
                this.coraline$placeBlockLine(
                        level,
                        new BlockPos(origin.getX(), leafNode.branchBaseY(), origin.getZ()),
                        leafNode.foliagePos(),
                        logState,
                        leafPositions,
                        logPositions
                );
            }
        }

        this.coraline$updateLeafDistances(level, leafPositions, logPositions);
        return true;
    }

    private List<LeafNode> coraline$generateLeafNodeList(
            WorldGenLevel level,
            BlockPos origin,
            int heightLimit,
            int trunkHeight,
            Random random
    ) {
        int nodesPerLayer = Math.max(
                1,
                (int) (LEAF_NODE_DENSITY_FACTOR + Math.pow((double) heightLimit / 13.0D, 2.0D))
        );
        int firstLeafY = heightLimit - LEAF_DISTANCE_LIMIT;
        int trunkTopY = origin.getY() + trunkHeight;
        List<LeafNode> leafNodes = new ArrayList<>();
        leafNodes.add(new LeafNode(origin.above(firstLeafY), trunkTopY));

        for (int relativeY = heightLimit - LEAF_DISTANCE_LIMIT; relativeY >= 0; relativeY--) {
            float layerRadius = this.coraline$layerSize(heightLimit, relativeY);
            if (layerRadius < 0.0F) {
                continue;
            }

            int candidateY = origin.getY() + relativeY - 1;
            for (int nodeIndex = 0; nodeIndex < nodesPerLayer; nodeIndex++) {
                double branchRadius = (double) layerRadius * ((double) random.nextFloat() + BRANCH_LENGTH_FACTOR);
                double angle = (double) random.nextFloat() * 2.0D * LEAF_LAYER_PI;
                int leafX = Mth.floor(branchRadius * Math.sin(angle) + (double) origin.getX() + 0.5D);
                int leafZ = Mth.floor(branchRadius * Math.cos(angle) + (double) origin.getZ() + 0.5D);
                BlockPos foliagePos = new BlockPos(leafX, candidateY, leafZ);

                if (this.coraline$checkBlockLine(level, foliagePos, foliagePos.above(LEAF_DISTANCE_LIMIT)) != -1) {
                    continue;
                }

                double horizontalDistance = Math.sqrt(
                        Math.pow((double) Math.abs(origin.getX() - leafX), 2.0D)
                                + Math.pow((double) Math.abs(origin.getZ() - leafZ), 2.0D)
                );
                double branchBase = (double) candidateY - horizontalDistance * BRANCH_SLOPE;
                int branchBaseY = branchBase > (double) trunkTopY ? trunkTopY : (int) branchBase;
                BlockPos branchBasePos = new BlockPos(origin.getX(), branchBaseY, origin.getZ());

                if (this.coraline$checkBlockLine(level, branchBasePos, foliagePos) == -1) {
                    leafNodes.add(new LeafNode(foliagePos, branchBaseY));
                }
            }
        }

        return leafNodes;
    }

    private float coraline$layerSize(int heightLimit, int relativeY) {
        if ((double) relativeY < (double) ((float) heightLimit) * 0.3D) {
            return -1.618F;
        }

        float halfHeight = (float) heightLimit / 2.0F;
        float verticalOffset = halfHeight - (float) relativeY;
        float radius;
        if (verticalOffset == 0.0F) {
            radius = halfHeight;
        } else if (Math.abs(verticalOffset) >= halfHeight) {
            radius = 0.0F;
        } else {
            radius = (float) Math.sqrt(
                    Math.pow((double) Math.abs(halfHeight), 2.0D)
                            - Math.pow((double) Math.abs(verticalOffset), 2.0D)
            );
        }

        return radius * 0.5F;
    }

    private int coraline$checkBlockLine(WorldGenLevel level, BlockPos start, BlockPos end) {
        int[] startCoordinates = {start.getX(), start.getY(), start.getZ()};
        int[] delta = {
                end.getX() - start.getX(),
                end.getY() - start.getY(),
                end.getZ() - start.getZ()
        };
        int majorAxis = this.coraline$majorAxis(delta);
        int majorDelta = delta[majorAxis];
        if (majorDelta == 0) {
            return -1;
        }

        int[] otherAxes = this.coraline$otherAxes(majorAxis);
        int step = majorDelta > 0 ? 1 : -1;
        double firstRatio = (double) delta[otherAxes[0]] / (double) majorDelta;
        double secondRatio = (double) delta[otherAxes[1]] / (double) majorDelta;

        for (int offset = 0; offset != majorDelta + step; offset += step) {
            int[] coordinates = startCoordinates.clone();
            coordinates[majorAxis] += offset;
            coordinates[otherAxes[0]] = Mth.floor((double) startCoordinates[otherAxes[0]] + (double) offset * firstRatio);
            coordinates[otherAxes[1]] = Mth.floor((double) startCoordinates[otherAxes[1]] + (double) offset * secondRatio);
            BlockState state = level.getBlockState(new BlockPos(coordinates[0], coordinates[1], coordinates[2]));
            if (!state.isAir() && !state.is(Blocks.OAK_LEAVES)) {
                return Math.abs(offset);
            }
        }

        return -1;
    }

    private void coraline$placeBlockLine(
            WorldGenLevel level,
            BlockPos start,
            BlockPos end,
            BlockState state,
            Set<BlockPos> leafPositions,
            Set<BlockPos> logPositions
    ) {
        int[] startCoordinates = {start.getX(), start.getY(), start.getZ()};
        int[] delta = {
                end.getX() - start.getX(),
                end.getY() - start.getY(),
                end.getZ() - start.getZ()
        };
        int majorAxis = this.coraline$majorAxis(delta);
        int majorDelta = delta[majorAxis];
        if (majorDelta == 0) {
            return;
        }

        int[] otherAxes = this.coraline$otherAxes(majorAxis);
        int step = majorDelta > 0 ? 1 : -1;
        double firstRatio = (double) delta[otherAxes[0]] / (double) majorDelta;
        double secondRatio = (double) delta[otherAxes[1]] / (double) majorDelta;

        for (int offset = 0; offset != majorDelta + step; offset += step) {
            int[] coordinates = startCoordinates.clone();
            coordinates[majorAxis] += offset;
            coordinates[otherAxes[0]] = Mth.floor((double) startCoordinates[otherAxes[0]] + (double) offset * firstRatio + 0.5D);
            coordinates[otherAxes[1]] = Mth.floor((double) startCoordinates[otherAxes[1]] + (double) offset * secondRatio + 0.5D);
            BlockPos pos = new BlockPos(coordinates[0], coordinates[1], coordinates[2]);
            level.setBlock(pos, state, 2);
            leafPositions.remove(pos);
            logPositions.add(pos);
        }
    }

    private void coraline$generateTreeLayer(
            WorldGenLevel level,
            BlockPos center,
            int radius,
            BlockState leavesState,
            Set<BlockPos> leafPositions
    ) {
        int bound = (int) ((double) radius + LEAF_LAYER_CIRCLE_THRESHOLD);
        for (int localX = -bound; localX <= bound; localX++) {
            for (int localZ = -bound; localZ <= bound; localZ++) {
                double distance = Math.sqrt(
                        Math.pow((double) Math.abs(localX) + 0.5D, 2.0D)
                                + Math.pow((double) Math.abs(localZ) + 0.5D, 2.0D)
                );
                if (distance > (double) radius) {
                    continue;
                }

                BlockPos pos = center.offset(localX, 0, localZ);
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || state.is(Blocks.OAK_LEAVES)) {
                    level.setBlock(pos, leavesState, 2);
                    leafPositions.add(pos);
                }
            }
        }
    }

    private void coraline$updateLeafDistances(
            WorldGenLevel level,
            Set<BlockPos> leafPositions,
            Set<BlockPos> logPositions
    ) {
        Map<BlockPos, Integer> distances = new HashMap<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        for (BlockPos logPos : logPositions) {
            for (Direction direction : Direction.values()) {
                BlockPos leafPos = logPos.relative(direction);
                if (leafPositions.contains(leafPos) && distances.putIfAbsent(leafPos, 1) == null) {
                    queue.add(leafPos);
                }
            }
        }

        while (!queue.isEmpty()) {
            BlockPos currentPos = queue.remove();
            int nextDistance = distances.get(currentPos) + 1;
            if (nextDistance > 6) {
                continue;
            }

            for (Direction direction : Direction.values()) {
                BlockPos neighbor = currentPos.relative(direction);
                if (leafPositions.contains(neighbor)
                        && distances.putIfAbsent(neighbor, nextDistance) == null) {
                    queue.add(neighbor);
                }
            }
        }

        for (BlockPos leafPos : leafPositions) {
            int distance = distances.getOrDefault(leafPos, 7);
            BlockState leavesState = Blocks.OAK_LEAVES.defaultBlockState()
                    .setValue(BlockStateProperties.DISTANCE, distance);
            level.setBlock(leafPos, leavesState, 2);
        }
    }

    private int coraline$majorAxis(int[] delta) {
        int majorAxis = 0;
        for (int axis = 1; axis < delta.length; axis++) {
            if (Math.abs(delta[axis]) > Math.abs(delta[majorAxis])) {
                majorAxis = axis;
            }
        }
        return majorAxis;
    }

    private int[] coraline$otherAxes(int majorAxis) {
        return switch (majorAxis) {
            case 0 -> X_MAJOR_OTHER_AXES;
            case 1 -> Y_MAJOR_OTHER_AXES;
            default -> Z_MAJOR_OTHER_AXES;
        };
    }

    private record LeafNode(BlockPos foliagePos, int branchBaseY) {
    }
}
