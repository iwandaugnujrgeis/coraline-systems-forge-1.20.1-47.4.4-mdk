package net.zharok01.coralinesystems.worldgen.feature;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.registries.ForgeRegistries;
import net.zharok01.coralinesystems.registry.CoralineBlocks;

@SuppressWarnings({"deprecation", "removal"})
public class BasaltTowerFeature extends Feature<NoneFeatureConfiguration> {

    private static final int GRID = 7;
    private static final int CELL_PITCH = 4;
    private static final int CELL_OPEN_WIDTH = CELL_PITCH - 1;
    private static final int SIZE = GRID * CELL_PITCH + 1;
    private static final int CENTER_OFFSET = SIZE / 2;
    private static final int CENTER_CELL = GRID / 2;
    private static final int CORE_MIN = CENTER_CELL - 1;
    private static final int CORE_MAX = CENTER_CELL + 1;

    private static final int SLAB_THICKNESS = 2;
    private static final int OPEN_HEIGHT = 4;
    private static final int LEVEL_PITCH = SLAB_THICKNESS + OPEN_HEIGHT;
    private static final int MIN_FLOORS = 6;
    private static final int MAX_FLOORS = 10;
    private static final int MIN_BUILT_FLOORS = 3;

    private static final int FOUNDATION_DEPTH = 24;
    private static final int MAX_TERRAIN_RELIEF = FOUNDATION_DEPTH;
    private static final int CEILING_MARGIN = 10;
    private static final int OBSTRUCTION_STEP = 3;
    private static final float MAX_OBSTRUCTION = 0.08F;

    private static final int MIN_BASE_CELLS = 34;
    private static final int MAX_BASE_CELLS = 44;
    private static final int WALKER_MIN_STEPS = 3;
    private static final int WALKER_MAX_STEPS = 8;
    private static final float WALKER_TURN_CHANCE = 0.35F;
    private static final float BASE_TAPER_CHANCE = 0.05F;
    private static final float TAPER_PER_FLOOR = 0.06F;
    private static final float MAX_TAPER = 0.55F;
    private static final int MAX_BRANCH_WALKERS = 2;
    private static final int BRANCH_MIN_STEPS = 2;
    private static final int BRANCH_MAX_STEPS = 4;

    private static final int ROOM_PLACEMENT_ATTEMPTS = 20;
    private static final int ROOM_CORNER_OFFSET = CELL_PITCH * 2 - 2;
    private static final int ROOM_CENTER_OFFSET = ROOM_CORNER_OFFSET / 2;
    private static final float ROOM_CHANCE = 0.55F;
    private static final float SPAWNER_ROOM_CHANCE = 0.35F;
    private static final float PIGMAN_SPAWNER_WEIGHT = 0.65F;

    private static final float RANDOM_PICK_CHANCE = 0.4F;
    private static final float BRAID_CHANCE = 0.04F;
    private static final float DECORATIVE_PILLAR_CHANCE = 0.3F;

    private static final float BASE_WALL_DECAY = 0.03F;
    private static final float WALL_DECAY_PER_FLOOR = 0.045F;
    private static final float MAX_WALL_DECAY = 0.5F;
    private static final float ROOF_DECAY_PER_FLOOR = 0.035F;
    private static final float MAX_ROOF_DECAY = 0.45F;
    private static final float TOP_FLOOR_EXTRA_ROOF_DECAY = 0.2F;

    private static final float SECOND_STAIR_CHANCE = 0.5F;
    private static final float LAVA_PIT_CHANCE = 0.5F;
    private static final float DROP_PIT_CHANCE = 0.6F;
    private static final int MIN_ENTRANCES = 2;
    private static final int MAX_ENTRANCES = 3;

    private static final int TILE_NONE = -1;
    private static final int TILE_OPEN = 0;
    private static final int TILE_WALL = 1;
    private static final int TILE_PILLAR = 2;
    private static final int TILE_EDGE_WALL = 3;

    private static final int PIT_NONE = 0;
    private static final int PIT_DROP = 1;
    private static final int PIT_LAVA = 2;

    private static final int[][] RING = {{0, 0}, {1, 0}, {2, 0}, {2, 1}, {2, 2}, {1, 2}};
    private static final Direction[] RING_FACING = {Direction.EAST, Direction.EAST, Direction.SOUTH, Direction.SOUTH, Direction.WEST, Direction.WEST};
    private static final Direction[] HORIZONTALS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private static final ResourceLocation ZOMBIE_PIGMAN_ID = new ResourceLocation("rediscovered", "zombie_pigman");
    private static final ResourceLocation ROOM_LOOT = BuiltInLootTables.NETHER_BRIDGE;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    public BasaltTowerFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        int minX = (origin.getX() & ~15) + 8 - CENTER_OFFSET;
        int minZ = (origin.getZ() & ~15) + 8 - CENTER_OFFSET;
        int maxX = minX + SIZE - 1;
        int maxZ = minZ + SIZE - 1;

        int groundY = Integer.MIN_VALUE;
        int lowestGroundY = Integer.MAX_VALUE;
        for (int x = minX; x <= maxX; x += OBSTRUCTION_STEP) {
            for (int z = minZ; z <= maxZ; z += OBSTRUCTION_STEP) {
                int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                groundY = Math.max(groundY, surfaceY);
                lowestGroundY = Math.min(lowestGroundY, surfaceY);
            }
        }
        if (groundY <= level.getMinBuildHeight() || groundY - lowestGroundY > MAX_TERRAIN_RELIEF) {
            return false;
        }

        int slabY0 = groundY - 1;
        int floors = random.nextInt(MIN_FLOORS, MAX_FLOORS + 1);
        while (floors > MIN_FLOORS && this.coraline$roofTop(slabY0, floors) + CEILING_MARGIN >= level.getMaxBuildHeight()) {
            floors--;
        }
        int roofTop = this.coraline$roofTop(slabY0, floors);
        if (roofTop + CEILING_MARGIN >= level.getMaxBuildHeight()) {
            return false;
        }

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int solid = 0;
        int total = 0;
        for (int x = minX; x <= maxX; x += OBSTRUCTION_STEP) {
            for (int z = minZ; z <= maxZ; z += OBSTRUCTION_STEP) {
                for (int y = groundY + 2; y <= roofTop; y += OBSTRUCTION_STEP) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (!state.getFluidState().isEmpty() || state.is(Blocks.POLISHED_BASALT) || state.is(Blocks.SPAWNER)) {
                        return false;
                    }
                    if (!state.isAir()) {
                        solid++;
                    }
                    total++;
                }
            }
        }
        if (solid > total * MAX_OBSTRUCTION) {
            return false;
        }

        List<Maze> mazes = new ArrayList<>();
        for (int floor = 0; floor < floors; floor++) {
            mazes.add(this.coraline$planFloor(random, floor == 0 ? null : mazes.get(floor - 1), floor));
        }
        this.coraline$planStairs(random, mazes);
        if (mazes.size() < MIN_BUILT_FLOORS) {
            return false;
        }
        this.coraline$planPits(random, mazes);
        this.coraline$planEntrances(random, mazes.get(0));

        List<Room> allRooms = new ArrayList<>();
        for (Maze maze : mazes) {
            allRooms.addAll(maze.rooms);
        }
        if (!allRooms.isEmpty() && allRooms.stream().noneMatch(room -> room.spawner)) {
            allRooms.get(random.nextInt(allRooms.size())).spawner = true;
        }

        Predicate<BlockState> replaceable = Feature.isReplaceable(BlockTags.FEATURES_CANNOT_REPLACE);
        Ctx c = new Ctx(level, random, replaceable, minX, minZ, slabY0, mazes);

        for (int floor = 0; floor < mazes.size(); floor++) {
            this.coraline$buildFloor(c, floor);
            this.coraline$carvePits(c, floor);
            this.coraline$ruinFloor(c, floor);
        }
        this.coraline$buildFoundation(c);
        for (int floor = 0; floor < mazes.size() - 1; floor++) {
            this.coraline$placeStairs(c, floor);
        }
        this.coraline$placeEntranceSteps(c);
        for (int floor = 0; floor < mazes.size(); floor++) {
            for (Room room : mazes.get(floor).rooms) {
                this.coraline$furnishRoom(c, room, c.slabY(floor) + SLAB_THICKNESS);
            }
        }
        return true;
    }

    private int coraline$roofTop(int slabY0, int floors) {
        return slabY0 + (floors - 1) * LEVEL_PITCH + SLAB_THICKNESS + OPEN_HEIGHT;
    }

    private Maze coraline$planFloor(RandomSource random, Maze lower, int floor) {
        Maze maze = new Maze();

        if (lower == null) {
            for (int cellX = CORE_MIN; cellX <= CORE_MAX; cellX++) {
                for (int cellZ = CORE_MIN; cellZ <= CORE_MAX; cellZ++) {
                    this.coraline$activate(maze, cellX, cellZ);
                }
            }
            int target = random.nextInt(MIN_BASE_CELLS, MAX_BASE_CELLS + 1);
            while (maze.cells.size() < target) {
                this.coraline$walk(random, maze, random.nextInt(WALKER_MIN_STEPS, WALKER_MAX_STEPS + 1));
            }
        } else {
            float taper = Math.min(MAX_TAPER, BASE_TAPER_CHANCE + TAPER_PER_FLOOR * floor);
            for (int[] cell : lower.cells) {
                boolean core = cell[0] >= CORE_MIN && cell[0] <= CORE_MAX && cell[1] >= CORE_MIN && cell[1] <= CORE_MAX;
                boolean outer = this.coraline$neighborCount(lower, cell[0], cell[1]) <= 3;
                if (core || !outer || random.nextFloat() >= taper) {
                    this.coraline$activate(maze, cell[0], cell[1]);
                }
            }
            maze = this.coraline$prune(maze);
            int branches = random.nextInt(MAX_BRANCH_WALKERS + 1);
            for (int i = 0; i < branches; i++) {
                this.coraline$walk(random, maze, random.nextInt(BRANCH_MIN_STEPS, BRANCH_MAX_STEPS + 1));
            }
        }

        int roomCount = floor == 0 ? 1 : (random.nextFloat() < ROOM_CHANCE ? 1 : 0);
        for (int i = 0; i < roomCount; i++) {
            for (int attempt = 0; attempt < ROOM_PLACEMENT_ATTEMPTS; attempt++) {
                int[] anchor = maze.cells.get(random.nextInt(maze.cells.size()));
                int cellX = Mth.clamp(anchor[0] - random.nextInt(2), 0, GRID - 2);
                int cellZ = Mth.clamp(anchor[1] - random.nextInt(2), 0, GRID - 2);
                if (maze.roomCell[cellX][cellZ] || maze.roomCell[cellX + 1][cellZ]
                        || maze.roomCell[cellX][cellZ + 1] || maze.roomCell[cellX + 1][cellZ + 1]) {
                    continue;
                }
                for (int offsetX = 0; offsetX <= 1; offsetX++) {
                    for (int offsetZ = 0; offsetZ <= 1; offsetZ++) {
                        maze.roomCell[cellX + offsetX][cellZ + offsetZ] = true;
                        this.coraline$activate(maze, cellX + offsetX, cellZ + offsetZ);
                    }
                }
                this.coraline$link(maze, cellX, cellZ, Direction.EAST);
                this.coraline$link(maze, cellX, cellZ + 1, Direction.EAST);
                this.coraline$link(maze, cellX, cellZ, Direction.SOUTH);
                this.coraline$link(maze, cellX + 1, cellZ, Direction.SOUTH);
                maze.rooms.add(new Room(cellX, cellZ, random.nextFloat() < SPAWNER_ROOM_CHANCE));
                break;
            }
        }

        boolean[] visited = new boolean[GRID * GRID];
        List<Integer> frontier = new ArrayList<>();
        int startCell = CENTER_CELL * GRID + CENTER_CELL;
        visited[startCell] = true;
        frontier.add(startCell);
        while (!frontier.isEmpty()) {
            int index = random.nextFloat() < RANDOM_PICK_CHANCE ? random.nextInt(frontier.size()) : frontier.size() - 1;
            int cell = frontier.get(index);
            int cellX = cell % GRID;
            int cellZ = cell / GRID;

            List<Direction> options = new ArrayList<>(4);
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                int neighborX = cellX + direction.getStepX();
                int neighborZ = cellZ + direction.getStepZ();
                if (this.coraline$isActive(maze, neighborX, neighborZ) && !visited[neighborZ * GRID + neighborX]) {
                    options.add(direction);
                }
            }
            if (options.isEmpty()) {
                frontier.remove(index);
                continue;
            }

            Direction next = options.get(random.nextInt(options.size()));
            this.coraline$link(maze, cellX, cellZ, next);
            int neighbor = (cellZ + next.getStepZ()) * GRID + cellX + next.getStepX();
            visited[neighbor] = true;
            frontier.add(neighbor);
        }

        for (int cellX = 0; cellX < GRID; cellX++) {
            for (int cellZ = 0; cellZ < GRID; cellZ++) {
                if (this.coraline$isActive(maze, cellX, cellZ) && this.coraline$isActive(maze, cellX + 1, cellZ)
                        && !maze.eastOpen[cellX][cellZ] && random.nextFloat() < BRAID_CHANCE) {
                    maze.eastOpen[cellX][cellZ] = true;
                }
                if (this.coraline$isActive(maze, cellX, cellZ) && this.coraline$isActive(maze, cellX, cellZ + 1)
                        && !maze.southOpen[cellX][cellZ] && random.nextFloat() < BRAID_CHANCE) {
                    maze.southOpen[cellX][cellZ] = true;
                }
            }
        }

        for (int px = 0; px <= GRID; px++) {
            for (int pz = 0; pz <= GRID; pz++) {
                if (!this.coraline$touchesActiveCell(maze, px, pz)) {
                    continue;
                }
                int[] segments = {
                        this.coraline$verticalSegment(maze, px, pz - 1),
                        this.coraline$verticalSegment(maze, px, pz),
                        this.coraline$horizontalSegment(maze, px - 1, pz),
                        this.coraline$horizontalSegment(maze, px, pz)
                };
                boolean touchesWall = false;
                for (int segment : segments) {
                    if (segment == TILE_WALL || segment == TILE_EDGE_WALL) {
                        touchesWall = true;
                    }
                }
                maze.pillar[px][pz] = touchesWall || random.nextFloat() < DECORATIVE_PILLAR_CHANCE;
            }
        }
        for (Room room : maze.rooms) {
            maze.pillar[room.cellX + 1][room.cellZ + 1] = false;
        }

        return maze;
    }

    private void coraline$planStairs(RandomSource random, List<Maze> mazes) {
        for (int floor = 0; floor < mazes.size() - 1; floor++) {
            Maze low = mazes.get(floor);
            Maze high = mazes.get(floor + 1);

            List<int[]> candidates = new ArrayList<>();
            for (int[] cell : low.cells) {
                if (low.roomCell[cell[0]][cell[1]] || !high.active[cell[0]][cell[1]] || high.roomCell[cell[0]][cell[1]]) {
                    continue;
                }
                if (this.coraline$isReserved(low, cell[0], cell[1])) {
                    continue;
                }
                candidates.add(cell);
            }

            if (candidates.isEmpty()) {
                while (mazes.size() > floor + 1) {
                    mazes.remove(mazes.size() - 1);
                }
                return;
            }

            int wanted = random.nextFloat() < SECOND_STAIR_CHANCE ? 2 : 1;
            for (int i = 0; i < wanted && !candidates.isEmpty(); i++) {
                int[] cell = candidates.remove(random.nextInt(candidates.size()));
                low.stairUp.add(cell);
                high.arrivals.add(cell);
            }
        }
    }

    private void coraline$planPits(RandomSource random, List<Maze> mazes) {
        for (int floor = 0; floor < mazes.size(); floor++) {
            Maze maze = mazes.get(floor);
            Maze lower = floor == 0 ? null : mazes.get(floor - 1);

            List<int[]> deadEnds = new ArrayList<>();
            List<int[]> dropCandidates = new ArrayList<>();
            for (int[] cell : maze.cells) {
                int x = cell[0];
                int z = cell[1];
                if (maze.roomCell[x][z] || this.coraline$isReserved(maze, x, z)) {
                    continue;
                }
                int links = this.coraline$linkCount(maze, x, z);
                if (links == 1) {
                    deadEnds.add(cell);
                }
                if (lower != null && links <= 2 && lower.active[x][z] && !lower.roomCell[x][z]
                        && lower.pit[x][z] == PIT_NONE && !this.coraline$isReserved(lower, x, z)) {
                    dropCandidates.add(cell);
                }
            }

            if (!deadEnds.isEmpty() && random.nextFloat() < LAVA_PIT_CHANCE) {
                int[] cell = deadEnds.remove(random.nextInt(deadEnds.size()));
                maze.pit[cell[0]][cell[1]] = PIT_LAVA;
                dropCandidates.removeIf(other -> other[0] == cell[0] && other[1] == cell[1]);
            }
            if (!dropCandidates.isEmpty() && random.nextFloat() < DROP_PIT_CHANCE) {
                int[] cell = dropCandidates.remove(random.nextInt(dropCandidates.size()));
                maze.pit[cell[0]][cell[1]] = PIT_DROP;
            }
        }
    }

    private void coraline$planEntrances(RandomSource random, Maze ground) {
        List<int[]> candidates = new ArrayList<>();
        for (int[] cell : ground.cells) {
            for (int i = 0; i < HORIZONTALS.length; i++) {
                Direction direction = HORIZONTALS[i];
                if (this.coraline$isActive(ground, cell[0] + direction.getStepX(), cell[1] + direction.getStepZ())) {
                    continue;
                }
                int tileX;
                int tileZ;
                if (direction == Direction.EAST) {
                    tileX = (cell[0] + 1) * CELL_PITCH;
                    tileZ = cell[1] * CELL_PITCH + 2;
                } else if (direction == Direction.WEST) {
                    tileX = cell[0] * CELL_PITCH;
                    tileZ = cell[1] * CELL_PITCH + 2;
                } else if (direction == Direction.SOUTH) {
                    tileX = cell[0] * CELL_PITCH + 2;
                    tileZ = (cell[1] + 1) * CELL_PITCH;
                } else {
                    tileX = cell[0] * CELL_PITCH + 2;
                    tileZ = cell[1] * CELL_PITCH;
                }
                candidates.add(new int[] {tileX, tileZ, i});
            }
        }
        int count = random.nextInt(MIN_ENTRANCES, MAX_ENTRANCES + 1);
        for (int i = 0; i < count && !candidates.isEmpty(); i++) {
            ground.doors.add(candidates.remove(random.nextInt(candidates.size())));
        }
    }

    private void coraline$buildFloor(Ctx c, int floor) {
        Maze maze = c.mazes.get(floor);
        Maze above = floor + 1 < c.mazes.size() ? c.mazes.get(floor + 1) : null;
        RandomSource random = c.random;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        int slabY = c.slabY(floor);
        int openStartY = slabY + SLAB_THICKNESS;
        int roofY = openStartY + OPEN_HEIGHT;

        float wallDecay = Math.min(MAX_WALL_DECAY, BASE_WALL_DECAY + WALL_DECAY_PER_FLOOR * floor);
        float roofDecay = Math.min(MAX_ROOF_DECAY, ROOF_DECAY_PER_FLOOR * floor + (above == null ? TOP_FLOOR_EXTRA_ROOF_DECAY : 0.0F));

        for (int lx = 0; lx < SIZE; lx++) {
            for (int lz = 0; lz < SIZE; lz++) {
                int tile = this.coraline$tileAt(maze, lx, lz);
                if (tile == TILE_NONE) {
                    continue;
                }
                int x = c.minX + lx;
                int z = c.minZ + lz;

                for (int layer = 0; layer < SLAB_THICKNESS; layer++) {
                    c.set(pos.set(x, slabY + layer, z), c.brick);
                }

                if (above == null || this.coraline$tileAt(above, lx, lz) == TILE_NONE) {
                    c.set(pos.set(x, roofY, z), random.nextFloat() >= roofDecay ? c.brick : AIR);
                }

                if (tile == TILE_OPEN) {
                    for (int dy = 0; dy < OPEN_HEIGHT; dy++) {
                        c.set(pos.set(x, openStartY + dy, z), AIR);
                    }
                    continue;
                }

                boolean door = floor == 0 && this.coraline$isDoor(maze, lx, lz);
                float decay = wallDecay * (tile == TILE_PILLAR ? 0.5F : tile == TILE_EDGE_WALL ? 0.8F : 1.0F);
                int height = OPEN_HEIGHT;
                if (!door && random.nextFloat() < decay) {
                    height = random.nextInt(OPEN_HEIGHT);
                }
                for (int dy = 0; dy < OPEN_HEIGHT; dy++) {
                    pos.set(x, openStartY + dy, z);
                    if (door && dy < 2) {
                        c.set(pos, AIR);
                    } else if (dy < height) {
                        c.set(pos, c.brick);
                    } else if (dy == height && height < OPEN_HEIGHT) {
                        c.set(pos, this.coraline$crumbledCap(c));
                    } else {
                        c.set(pos, AIR);
                    }
                }
            }
        }
    }

    private BlockState coraline$crumbledCap(Ctx c) {
        float roll = c.random.nextFloat();
        if (roll < 0.45F) {
            return c.slab;
        }
        if (roll < 0.70F) {
            return c.stair.setValue(StairBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(c.random));
        }
        return AIR;
    }

    private void coraline$carvePits(Ctx c, int floor) {
        Maze maze = c.mazes.get(floor);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int slabY = c.slabY(floor);

        for (int cellX = 0; cellX < GRID; cellX++) {
            for (int cellZ = 0; cellZ < GRID; cellZ++) {
                int pit = maze.pit[cellX][cellZ];
                if (pit == PIT_NONE) {
                    continue;
                }
                int startX = c.minX + cellX * CELL_PITCH + 1;
                int startZ = c.minZ + cellZ * CELL_PITCH + 1;
                for (int dx = 0; dx < CELL_OPEN_WIDTH; dx++) {
                    for (int dz = 0; dz < CELL_OPEN_WIDTH; dz++) {
                        if (pit == PIT_DROP) {
                            for (int layer = 0; layer < SLAB_THICKNESS; layer++) {
                                c.set(pos.set(startX + dx, slabY + layer, startZ + dz), AIR);
                            }
                        } else {
                            c.set(pos.set(startX + dx, slabY + SLAB_THICKNESS - 1, startZ + dz), Blocks.LAVA.defaultBlockState());
                        }
                    }
                }
            }
        }
    }

    private void coraline$ruinFloor(Ctx c, int floor) {
        if (floor == 0) {
            return;
        }
        Maze maze = c.mazes.get(floor);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int slabY = c.slabY(floor);
        RandomSource random = c.random;

        int craters = random.nextInt(floor / 2 + 2);
        for (int i = 0; i < craters; i++) {
            int centerX = random.nextInt(SIZE);
            int centerZ = random.nextInt(SIZE);
            if (this.coraline$tileAt(maze, centerX, centerZ) == TILE_NONE) {
                continue;
            }
            int radius = random.nextIntBetweenInclusive(1, 2);
            int layers = random.nextBoolean() ? SLAB_THICKNESS : 1;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz > radius * radius + 1) {
                        continue;
                    }
                    int tx = centerX + dx;
                    int tz = centerZ + dz;
                    if (tx < 0 || tz < 0 || tx >= SIZE || tz >= SIZE || this.coraline$tileAt(maze, tx, tz) == TILE_NONE) {
                        continue;
                    }
                    if (this.coraline$isReserved(maze, tx / CELL_PITCH, tz / CELL_PITCH)) {
                        continue;
                    }
                    for (int layer = 0; layer < layers; layer++) {
                        c.set(pos.set(c.minX + tx, slabY + SLAB_THICKNESS - 1 - layer, c.minZ + tz), AIR);
                    }
                }
            }
        }
    }

    private void coraline$buildFoundation(Ctx c) {
        Maze maze = c.mazes.get(0);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int bottom = Math.max(c.level.getMinBuildHeight(), c.slabY0 - FOUNDATION_DEPTH);
        for (int lx = 0; lx < SIZE; lx++) {
            for (int lz = 0; lz < SIZE; lz++) {
                if (this.coraline$tileAt(maze, lx, lz) == TILE_NONE) {
                    continue;
                }
                for (int y = c.slabY0 - 1; y >= bottom; y--) {
                    BlockState state = c.level.getBlockState(pos.set(c.minX + lx, y, c.minZ + lz));
                    if (state.blocksMotion() && state.getFluidState().isEmpty()) {
                        break;
                    }
                    c.set(pos, c.brick);
                }
            }
        }
    }

    private void coraline$placeStairs(Ctx c, int floor) {
        Maze maze = c.mazes.get(floor);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int walkY = c.slabY(floor) + SLAB_THICKNESS;

        for (int[] cell : maze.stairUp) {
            int startX = c.minX + cell[0] * CELL_PITCH + 1;
            int startZ = c.minZ + cell[1] * CELL_PITCH + 1;

            for (int dy = 0; dy < OPEN_HEIGHT; dy++) {
                c.set(pos.set(startX + 1, walkY + dy, startZ + 1), c.brick);
                c.set(pos.set(startX + 1, walkY + LEVEL_PITCH + dy, startZ + 1), c.brick);
            }
            for (int k = 0; k < RING.length; k++) {
                int x = startX + RING[k][0];
                int z = startZ + RING[k][1];
                c.set(pos.set(x, walkY + k, z), c.stair.setValue(StairBlock.FACING, RING_FACING[k]));
                if (k == 2 || k == 3) {
                    c.set(pos.set(x, walkY + 4, z), AIR);
                    c.set(pos.set(x, walkY + 5, z), AIR);
                } else if (k == 4) {
                    c.set(pos.set(x, walkY + 5, z), AIR);
                }
            }
        }
    }

    private void coraline$placeEntranceSteps(Ctx c) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int stepY = c.slabY0 + SLAB_THICKNESS - 1;
        for (int[] door : c.mazes.get(0).doors) {
            Direction outward = HORIZONTALS[door[2]];
            int x = c.minX + door[0] + outward.getStepX();
            int z = c.minZ + door[1] + outward.getStepZ();
            c.set(pos.set(x, stepY, z), c.stair.setValue(StairBlock.FACING, outward.getOpposite()));
            for (int y = stepY - 1; y >= stepY - 4; y--) {
                BlockState state = c.level.getBlockState(pos.set(x, y, z));
                if (state.blocksMotion()) {
                    break;
                }
                c.set(pos, c.brick);
            }
        }
    }

    private void coraline$furnishRoom(Ctx c, Room room, int walkY) {
        WorldGenLevel level = c.level;
        RandomSource random = c.random;
        int startX = c.minX + room.cellX * CELL_PITCH + 1;
        int startZ = c.minZ + room.cellZ * CELL_PITCH + 1;

        int chestCount = 2;
        if (room.spawner) {
            BlockPos center = new BlockPos(startX + ROOM_CENTER_OFFSET, walkY, startZ + ROOM_CENTER_OFFSET);
            if (level.getBlockState(center.below()).isSolid()) {
                level.setBlock(center, Blocks.SPAWNER.defaultBlockState(), 2);
                if (level.getBlockEntity(center) instanceof SpawnerBlockEntity spawner) {
                    spawner.setEntityId(this.coraline$spawnerMob(random), random);
                }
                chestCount = 1;
            }
        }

        List<ChestSpot> spots = new ArrayList<>();
        for (int i = 0; i <= ROOM_CORNER_OFFSET; i++) {
            for (int j = 0; j <= ROOM_CORNER_OFFSET; j++) {
                if (i != 0 && i != ROOM_CORNER_OFFSET && j != 0 && j != ROOM_CORNER_OFFSET) {
                    continue;
                }
                BlockPos spot = new BlockPos(startX + i, walkY, startZ + j);
                if (!level.isEmptyBlock(spot) || !level.getBlockState(spot.below()).isSolid()) {
                    continue;
                }
                for (Direction wallSide : Direction.Plane.HORIZONTAL) {
                    if (level.getBlockState(spot.relative(wallSide)).isSolid()) {
                        spots.add(new ChestSpot(spot, wallSide.getOpposite()));
                    }
                }
            }
        }

        List<BlockPos> placed = new ArrayList<>();
        while (placed.size() < chestCount && !spots.isEmpty()) {
            ChestSpot spot = spots.remove(random.nextInt(spots.size()));
            if (placed.stream().anyMatch(other -> other.distManhattan(spot.pos()) < 2)) {
                continue;
            }
            level.setBlock(spot.pos(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, spot.facing()), 2);
            RandomizableContainerBlockEntity.setLootTable(level, random, spot.pos(), ROOM_LOOT);
            placed.add(spot.pos());
        }
    }

    private EntityType<?> coraline$spawnerMob(RandomSource random) {
        if (random.nextFloat() < PIGMAN_SPAWNER_WEIGHT && ForgeRegistries.ENTITY_TYPES.containsKey(ZOMBIE_PIGMAN_ID)) {
            return ForgeRegistries.ENTITY_TYPES.getValue(ZOMBIE_PIGMAN_ID);
        }
        return EntityType.SKELETON;
    }

    private void coraline$walk(RandomSource random, Maze maze, int steps) {
        int[] from = maze.cells.get(random.nextInt(maze.cells.size()));
        int walkerX = from[0];
        int walkerZ = from[1];
        Direction heading = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int step = 0; step < steps; step++) {
            if (random.nextFloat() < WALKER_TURN_CHANCE) {
                heading = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            }
            int nextX = walkerX + heading.getStepX();
            int nextZ = walkerZ + heading.getStepZ();
            if (nextX < 0 || nextX >= GRID || nextZ < 0 || nextZ >= GRID) {
                heading = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                continue;
            }
            walkerX = nextX;
            walkerZ = nextZ;
            this.coraline$activate(maze, walkerX, walkerZ);
        }
    }

    private Maze coraline$prune(Maze maze) {
        Maze pruned = new Maze();
        boolean[][] seen = new boolean[GRID][GRID];
        List<int[]> queue = new ArrayList<>();
        queue.add(new int[] {CENTER_CELL, CENTER_CELL});
        seen[CENTER_CELL][CENTER_CELL] = true;
        for (int i = 0; i < queue.size(); i++) {
            int[] cell = queue.get(i);
            this.coraline$activate(pruned, cell[0], cell[1]);
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                int nx = cell[0] + direction.getStepX();
                int nz = cell[1] + direction.getStepZ();
                if (this.coraline$isActive(maze, nx, nz) && !seen[nx][nz]) {
                    seen[nx][nz] = true;
                    queue.add(new int[] {nx, nz});
                }
            }
        }
        return pruned;
    }

    private int coraline$neighborCount(Maze maze, int cellX, int cellZ) {
        int count = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (this.coraline$isActive(maze, cellX + direction.getStepX(), cellZ + direction.getStepZ())) {
                count++;
            }
        }
        return count;
    }

    private boolean coraline$isReserved(Maze maze, int cellX, int cellZ) {
        for (int[] cell : maze.stairUp) {
            if (cell[0] == cellX && cell[1] == cellZ) {
                return true;
            }
        }
        for (int[] cell : maze.arrivals) {
            if (cell[0] == cellX && cell[1] == cellZ) {
                return true;
            }
        }
        return false;
    }

    private boolean coraline$isDoor(Maze maze, int lx, int lz) {
        for (int[] door : maze.doors) {
            if (door[0] == lx && door[1] == lz) {
                return true;
            }
        }
        return false;
    }

    private void coraline$activate(Maze maze, int cellX, int cellZ) {
        if (!maze.active[cellX][cellZ]) {
            maze.active[cellX][cellZ] = true;
            maze.cells.add(new int[] {cellX, cellZ});
        }
    }

    private boolean coraline$isActive(Maze maze, int cellX, int cellZ) {
        return cellX >= 0 && cellX < GRID && cellZ >= 0 && cellZ < GRID && maze.active[cellX][cellZ];
    }

    private boolean coraline$touchesActiveCell(Maze maze, int px, int pz) {
        return this.coraline$isActive(maze, px - 1, pz - 1) || this.coraline$isActive(maze, px, pz - 1)
                || this.coraline$isActive(maze, px - 1, pz) || this.coraline$isActive(maze, px, pz);
    }

    private int coraline$tileAt(Maze maze, int lx, int lz) {
        int cellX = lx / CELL_PITCH;
        int cellZ = lz / CELL_PITCH;
        boolean onXLine = lx % CELL_PITCH == 0;
        boolean onZLine = lz % CELL_PITCH == 0;

        if (onXLine && onZLine) {
            if (!this.coraline$touchesActiveCell(maze, cellX, cellZ)) {
                return TILE_NONE;
            }
            return maze.pillar[cellX][cellZ] ? TILE_PILLAR : TILE_OPEN;
        }
        if (onXLine) {
            return this.coraline$verticalSegment(maze, cellX, cellZ);
        }
        if (onZLine) {
            return this.coraline$horizontalSegment(maze, cellX, cellZ);
        }
        return this.coraline$isActive(maze, cellX, cellZ) ? TILE_OPEN : TILE_NONE;
    }

    private int coraline$verticalSegment(Maze maze, int px, int cellZ) {
        boolean west = this.coraline$isActive(maze, px - 1, cellZ);
        boolean east = this.coraline$isActive(maze, px, cellZ);
        if (west && east) {
            return maze.eastOpen[px - 1][cellZ] ? TILE_OPEN : TILE_WALL;
        }
        return west || east ? TILE_EDGE_WALL : TILE_NONE;
    }

    private int coraline$horizontalSegment(Maze maze, int cellX, int pz) {
        boolean north = this.coraline$isActive(maze, cellX, pz - 1);
        boolean south = this.coraline$isActive(maze, cellX, pz);
        if (north && south) {
            return maze.southOpen[cellX][pz - 1] ? TILE_OPEN : TILE_WALL;
        }
        return north || south ? TILE_EDGE_WALL : TILE_NONE;
    }

    private void coraline$link(Maze maze, int cellX, int cellZ, Direction direction) {
        switch (direction) {
            case EAST -> maze.eastOpen[cellX][cellZ] = true;
            case WEST -> maze.eastOpen[cellX - 1][cellZ] = true;
            case SOUTH -> maze.southOpen[cellX][cellZ] = true;
            default -> maze.southOpen[cellX][cellZ - 1] = true;
        }
    }

    private boolean coraline$hasLink(Maze maze, int cellX, int cellZ, Direction direction) {
        return switch (direction) {
            case EAST -> maze.eastOpen[cellX][cellZ];
            case WEST -> cellX > 0 && maze.eastOpen[cellX - 1][cellZ];
            case SOUTH -> maze.southOpen[cellX][cellZ];
            default -> cellZ > 0 && maze.southOpen[cellX][cellZ - 1];
        };
    }

    private int coraline$linkCount(Maze maze, int cellX, int cellZ) {
        int links = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (this.coraline$hasLink(maze, cellX, cellZ, direction)) {
                links++;
            }
        }
        return links;
    }

    private record ChestSpot(BlockPos pos, Direction facing) {
    }

    private static final class Room {
        final int cellX;
        final int cellZ;
        boolean spawner;

        Room(int cellX, int cellZ, boolean spawner) {
            this.cellX = cellX;
            this.cellZ = cellZ;
            this.spawner = spawner;
        }
    }

    private static final class Maze {
        final boolean[][] active = new boolean[GRID][GRID];
        final boolean[][] eastOpen = new boolean[GRID][GRID];
        final boolean[][] southOpen = new boolean[GRID][GRID];
        final boolean[][] roomCell = new boolean[GRID][GRID];
        final boolean[][] pillar = new boolean[GRID + 1][GRID + 1];
        final int[][] pit = new int[GRID][GRID];
        final List<int[]> cells = new ArrayList<>();
        final List<Room> rooms = new ArrayList<>();
        final List<int[]> stairUp = new ArrayList<>();
        final List<int[]> arrivals = new ArrayList<>();
        final List<int[]> doors = new ArrayList<>();
    }

    private final class Ctx {
        final WorldGenLevel level;
        final RandomSource random;
        final Predicate<BlockState> replaceable;
        final int minX;
        final int minZ;
        final int slabY0;
        final List<Maze> mazes;
        final BlockState brick = Blocks.POLISHED_BASALT.defaultBlockState();
        final BlockState stair = CoralineBlocks.POLISHED_BASALT_STAIRS.get().defaultBlockState();
        final BlockState slab = CoralineBlocks.POLISHED_BASALT_SLAB.get().defaultBlockState();

        Ctx(WorldGenLevel level, RandomSource random, Predicate<BlockState> replaceable, int minX, int minZ, int slabY0, List<Maze> mazes) {
            this.level = level;
            this.random = random;
            this.replaceable = replaceable;
            this.minX = minX;
            this.minZ = minZ;
            this.slabY0 = slabY0;
            this.mazes = mazes;
        }

        int slabY(int floor) {
            return this.slabY0 + floor * LEVEL_PITCH;
        }

        void set(BlockPos pos, BlockState state) {
            BasaltTowerFeature.this.safeSetBlock(this.level, pos, state, this.replaceable);
        }
    }
}