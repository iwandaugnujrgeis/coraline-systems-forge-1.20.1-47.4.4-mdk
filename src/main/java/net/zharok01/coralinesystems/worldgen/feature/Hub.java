package net.zharok01.coralinesystems.worldgen.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.registries.ForgeRegistries;
import net.zharok01.coralinesystems.registry.CoralineBlocks;

import java.util.ArrayList;
import java.util.List;

public final class Hub {

    private static final int CELL_PITCH = 4;
    private static final int QUADRANT_CELLS = 3;
    private static final int RADIUS = 10;
    private static final int FLOOR_COUNT = 3;
    private static final int MIDDLE_FLOOR = 1;
    private static final int CLEAR_HEIGHT = 5;
    private static final int LEVEL_PITCH = CLEAR_HEIGHT + 1;
    private static final int PORTAL_HALF_WIDTH = 1;
    private static final int PORTAL_HEIGHT = 3;

    private static final int CENTER_CELL = QUADRANT_CELLS * QUADRANT_CELLS - 1;
    private static final int NO_DROP = -1;
    private static final int[] DROP_CELLS = {0, 1, 3, 4};
    private static final float BRANCH_CHANCE = 0.3F;

    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    @SuppressWarnings("removal")
    private static final ResourceLocation SMOOTH_STONE_BRICKS_ID = new ResourceLocation("kubejs", "smooth_stone_bricks");

    private final WorldGenLevel level;
    private final BlockPos center;
    private final RandomSource random;
    private final BlockState bricks;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    private Hub(WorldGenLevel level, BlockPos center) {
        this.level = level;
        this.center = center;
        BlockPos canonical = new BlockPos(
                center.getX() < 0 ? -1 - center.getX() : center.getX(),
                center.getY(),
                center.getZ() < 0 ? -1 - center.getZ() : center.getZ());
        this.random = RandomSource.create(level.getSeed() ^ canonical.asLong());
        Block brickBlock = ForgeRegistries.BLOCKS.getValue(SMOOTH_STONE_BRICKS_ID);
        this.bricks = brickBlock == Blocks.AIR
                ? Blocks.STONE_BRICKS.defaultBlockState()
                : brickBlock.defaultBlockState();
    }

    public static BlockPos coraline$reflect(BlockPos pos, Direction.Axis reflectionAxis) {
        return reflectionAxis == Direction.Axis.X
                ? new BlockPos(-1 - pos.getX(), pos.getY(), pos.getZ())
                : new BlockPos(pos.getX(), pos.getY(), -1 - pos.getZ());
    }

    public static void build(WorldGenLevel level, BlockPos center, Direction.Axis reflectionAxis) {
        new Hub(level, center).coraline$build(reflectionAxis);
    }

    private void coraline$build(Direction.Axis reflectionAxis) {
        int topIndex = this.random.nextInt(DROP_CELLS.length);
        int middleIndex = (topIndex + 1 + this.random.nextInt(DROP_CELLS.length - 1)) % DROP_CELLS.length;
        int[] dropCells = {NO_DROP, DROP_CELLS[middleIndex], DROP_CELLS[topIndex]};

        for (int floor = 0; floor < FLOOR_COUNT; floor++) {
            Plan plan = this.coraline$plan(dropCells[floor], reflectionAxis);
            this.coraline$buildFloor(plan, dropCells[floor], (floor - MIDDLE_FLOOR) * LEVEL_PITCH);
        }

        this.coraline$portal(reflectionAxis);
    }

    private Plan coraline$plan(int dropCell, Direction.Axis reflectionAxis) {
        Plan plan = new Plan(new boolean[QUADRANT_CELLS][QUADRANT_CELLS], new boolean[QUADRANT_CELLS][QUADRANT_CELLS]);
        boolean[] visited = new boolean[QUADRANT_CELLS * QUADRANT_CELLS];
        visited[CENTER_CELL] = true;
        if (dropCell != NO_DROP) {
            visited[dropCell] = true;
        }

        List<Integer> frontier = new ArrayList<>();
        frontier.add(2);
        visited[2] = true;
        while (!frontier.isEmpty()) {
            int index = this.random.nextFloat() < BRANCH_CHANCE ? this.random.nextInt(frontier.size()) : frontier.size() - 1;
            int cell = frontier.get(index);
            List<Direction> options = this.coraline$neighbors(cell, visited, false);
            if (options.isEmpty()) {
                frontier.remove(index);
                continue;
            }
            Direction direction = options.get(this.random.nextInt(options.size()));
            int next = this.coraline$link(plan, cell, direction);
            visited[next] = true;
            frontier.add(next);
        }

        if (dropCell != NO_DROP) {
            visited[CENTER_CELL] = false;
            List<Direction> options = this.coraline$neighbors(dropCell, visited, true);
            this.coraline$link(plan, dropCell, options.get(this.random.nextInt(options.size())));
        }

        if (reflectionAxis == Direction.Axis.X) {
            plan.eastOpen()[1][2] = true;
        } else {
            plan.southOpen()[2][1] = true;
        }
        return plan;
    }

    private List<Direction> coraline$neighbors(int cell, boolean[] visited, boolean wantVisited) {
        List<Direction> directions = new ArrayList<>(4);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int x = cell % QUADRANT_CELLS + direction.getStepX();
            int z = cell / QUADRANT_CELLS + direction.getStepZ();
            if (x >= 0 && x < QUADRANT_CELLS && z >= 0 && z < QUADRANT_CELLS
                    && z * QUADRANT_CELLS + x != CENTER_CELL && visited[z * QUADRANT_CELLS + x] == wantVisited) {
                directions.add(direction);
            }
        }
        return directions;
    }

    private int coraline$link(Plan plan, int cell, Direction direction) {
        int x = cell % QUADRANT_CELLS;
        int z = cell / QUADRANT_CELLS;
        int nextX = x + direction.getStepX();
        int nextZ = z + direction.getStepZ();
        if (direction.getAxis() == Direction.Axis.X) {
            plan.eastOpen()[Math.min(x, nextX)][z] = true;
        } else {
            plan.southOpen()[x][Math.min(z, nextZ)] = true;
        }
        return nextZ * QUADRANT_CELLS + nextX;
    }

    private void coraline$buildFloor(Plan plan, int dropCell, int walkY) {
        BlockState baseCourse = Blocks.SMOOTH_STONE_SLAB.defaultBlockState()
                .setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE);
        BlockState wall = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState air = Blocks.CAVE_AIR.defaultBlockState();

        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                int x = RADIUS - Math.abs(dx);
                int z = RADIUS - Math.abs(dz);
                boolean lineX = x % CELL_PITCH == 0;
                boolean lineZ = z % CELL_PITCH == 0;
                boolean open;
                if (lineX && lineZ) {
                    open = false;
                } else if (lineX) {
                    open = x > 0 && plan.eastOpen()[x / CELL_PITCH - 1][z / CELL_PITCH];
                } else if (lineZ) {
                    open = z > 0 && plan.southOpen()[x / CELL_PITCH][z / CELL_PITCH - 1];
                } else {
                    open = true;
                }
                boolean drop = !lineX && !lineZ && z / CELL_PITCH * QUADRANT_CELLS + x / CELL_PITCH == dropCell;

                this.coraline$set(dx, walkY - 1, dz, drop ? air : this.bricks, !drop);
                for (int dy = 0; dy < CLEAR_HEIGHT; dy++) {
                    this.coraline$set(dx, walkY + dy, dz, open ? air : dy == 0 ? baseCourse : wall, !open);
                }
                this.coraline$set(dx, walkY + CLEAR_HEIGHT, dz, this.bricks, true);
            }
        }
    }

    private void coraline$portal(Direction.Axis reflectionAxis) {
        boolean reflectX = reflectionAxis == Direction.Axis.X;
        BlockState portal = CoralineBlocks.MIRROR.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, reflectX ? Direction.Axis.Z : Direction.Axis.X);

        int frameHalfWidth = PORTAL_HALF_WIDTH + 1;
        for (int lateral = -frameHalfWidth; lateral <= frameHalfWidth; lateral++) {
            int dx = reflectX ? 0 : lateral;
            int dz = reflectX ? lateral : 0;
            this.coraline$set(dx, -1, dz, this.bricks, false);
            if (Math.abs(lateral) > PORTAL_HALF_WIDTH) {
                for (int dy = 0; dy < PORTAL_HEIGHT; dy++) {
                    this.coraline$set(dx, dy, dz, this.bricks, false);
                }
            }
            this.coraline$set(dx, PORTAL_HEIGHT, dz, this.bricks, false);
        }

        for (int lateral = -PORTAL_HALF_WIDTH; lateral <= PORTAL_HALF_WIDTH; lateral++) {
            int dx = reflectX ? 0 : lateral;
            int dz = reflectX ? lateral : 0;
            for (int dy = 0; dy < PORTAL_HEIGHT; dy++) {
                this.coraline$set(dx, dy, dz, portal, false);
            }
        }
    }

    private void coraline$set(int dx, int dy, int dz, BlockState state, boolean erodible) {
        this.pos.setWithOffset(this.center, dx, dy, dz);
        BlockState existing = this.level.getBlockState(this.pos);
        if (erodible && existing.isAir()) {
            return;
        }
        if (existing.hasBlockEntity() || existing.getDestroySpeed(this.level, this.pos) < 0.0F) {
            return;
        }
        this.level.setBlock(this.pos, state, PLACE_FLAGS);
    }

    private record Plan(boolean[][] eastOpen, boolean[][] southOpen) {}
}