package net.zharok01.coralinesystems.worldgen.feature;

import com.legacy.rediscovered.registry.RediscoveredItems;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.mehvahdjukaar.supplementaries.common.block.blocks.AshLayerBlock;
import net.mehvahdjukaar.supplementaries.reg.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.zharok01.coralinesystems.quiver.QuiverContents;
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
    private static final int STAIR_HEADROOM = OPEN_HEIGHT;
    private static final int LEVEL_PITCH = SLAB_THICKNESS + OPEN_HEIGHT;
    private static final int GRADIENT_SOLID_HEIGHT = 6;
    private static final int GRADIENT_BAND_HEIGHT = 14;
    private static final float GRADIENT_DRIP_DEPTH = 8.0F;
    private static final int PLATE_TIER = 2;
    private static final int MIN_FLOORS = 6;
    private static final int MAX_FLOORS = 10;
    private static final int MIN_BUILT_FLOORS = 3;

    private static final int MAX_TERRAIN_RELIEF = 24;
    private static final int CEILING_MARGIN = 10;
    private static final int OBSTRUCTION_STEP = 3;
    private static final float MAX_OBSTRUCTION = 0.08F;

    private static final int MIN_BASE_CELLS = 22;
    private static final int MAX_BASE_CELLS = 30;
    private static final int MIN_MIDDLE_CELLS = 40;
    private static final int MAX_MIDDLE_CELLS = 46;
    private static final int WALKER_MIN_STEPS = 3;
    private static final int WALKER_MAX_STEPS = 8;
    private static final float WALKER_TURN_CHANCE = 0.35F;
    private static final float BASE_TAPER_CHANCE = 0.08F;
    private static final float TAPER_PER_FLOOR = 0.1F;
    private static final float MAX_TAPER = 0.65F;
    private static final int MAX_BRANCH_WALKERS = 2;
    private static final int BRANCH_MIN_STEPS = 2;
    private static final int BRANCH_MAX_STEPS = 4;

    private static final int ROOM_PLACEMENT_ATTEMPTS = 20;
    private static final int ROOM_CORNER_OFFSET = CELL_PITCH * 2 - 2;
    private static final int ROOM_CENTER_OFFSET = ROOM_CORNER_OFFSET / 2;
    private static final float ROOM_CHANCE = 0.55F;
    private static final float SPAWNER_ROOM_CHANCE = 0.35F;
    private static final float RANDOM_PICK_CHANCE = 0.4F;
    private static final float BRAID_CHANCE = 0.04F;

    private static final float BASE_WALL_DECAY = 0.03F;
    private static final float WALL_DECAY_PER_FLOOR = 0.045F;
    private static final float MAX_WALL_DECAY = 0.5F;
    private static final float ROOF_DECAY_PER_FLOOR = 0.035F;
    private static final float MAX_ROOF_DECAY = 0.45F;
    private static final float TOP_FLOOR_EXTRA_ROOF_DECAY = 0.2F;

    private static final float SECOND_STAIR_CHANCE = 0.75F;
    private static final int MIN_ENTRANCES = 2;
    private static final int MAX_ENTRANCES = 3;

    private static final Direction[] STAIR_DIRECTIONS = {Direction.EAST, Direction.SOUTH};
    private static final int TILE_NONE = -1;
    private static final int TILE_OPEN = 0;
    private static final int TILE_WALL = 1;
    private static final int TILE_EDGE_WALL = 2;

    private static final int SHAFT_FLOOR_DEPTH = 3;
    private static final int SHAFT_OPENING_SIZE = 2;

    private static final Direction[] HORIZONTALS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final int[][] FLOOR_HOLE_DIRECTIONS = {
            {-1, -1}, {-1, 0}, {-1, 1}, {0, -1}, {0, 1}, {1, -1}, {1, 0}, {1, 1}
    };

    private static final ResourceLocation LOWER_TIER_LOOT = new ResourceLocation("gamma", "chests/basalt_tower_lower");
    private static final ResourceLocation MIDDLE_TIER_LOOT = new ResourceLocation("gamma", "chests/basalt_tower_middle");
    private static final ResourceLocation UPPER_TIER_LOOT = new ResourceLocation("gamma", "chests/basalt_tower_upper");
    // ASSUMPTION: KubeJS will provide the dedicated secret-room loot table.
    private static final ResourceLocation SECRET_ROOM_LOOT = new ResourceLocation("gamma", "chests/basalt_tower_secret");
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
        this.coraline$planSecretRoom(random, mazes);
        this.coraline$planStairs(random, mazes);
        if (mazes.size() < MIN_BUILT_FLOORS) {
            return false;
        }
        this.coraline$planShaft(random, mazes);
        this.coraline$planFloorSpawners(random, mazes);
        this.coraline$planPits(random, mazes);
        this.coraline$planEntrances(random, mazes.get(0));

        Predicate<BlockState> replaceable = Feature.isReplaceable(BlockTags.FEATURES_CANNOT_REPLACE);
        Ctx c = new Ctx(level, random, replaceable, minX, minZ, slabY0, mazes);

        for (int floor = 0; floor < mazes.size(); floor++) {
            this.coraline$buildFloor(c, floor);
            this.coraline$carvePits(c, floor);
        }
        this.coraline$buildShaft(c);
        this.coraline$buildFoundation(c);
        for (int floor = 0; floor < mazes.size() - 1; floor++) {
            this.coraline$placeStairs(c, floor);
        }
        this.coraline$placeEntranceSteps(c);
        for (int floor = 0; floor < mazes.size(); floor++) {
            Maze maze = mazes.get(floor);
            int tier = this.coraline$tierForFloor(floor, mazes.size());
            for (Room room : maze.rooms) {
                this.coraline$furnishRoom(c, maze, room, c.slabY(floor) + SLAB_THICKNESS,
                        tier);
            }
            if (maze.spawnerCellX >= 0) {
                BlockPos spawnerPos = new BlockPos(c.minX + maze.spawnerCellX * CELL_PITCH + 2,
                        c.slabY(floor) + SLAB_THICKNESS,
                        c.minZ + maze.spawnerCellZ * CELL_PITCH + 2);
                this.coraline$placeSpawner(c, spawnerPos, tier);
            }
            this.coraline$placeProgressLoot(c, floor);
            this.coraline$spawnGuards(c, floor);
            this.coraline$placeAsh(c, floor);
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
        } else if (floor <= 3) {
            for (int[] cell : lower.cells) {
                this.coraline$activate(maze, cell[0], cell[1]);
            }
            int target = floor == 1
                    ? random.nextInt(MIN_BASE_CELLS + 12, MIN_MIDDLE_CELLS)
                    : random.nextInt(MIN_MIDDLE_CELLS, MAX_MIDDLE_CELLS + 1);
            while (maze.cells.size() < target) {
                boolean[][] candidatesSeen = new boolean[GRID][GRID];
                List<int[]> candidates = new ArrayList<>();
                for (int[] cell : maze.cells) {
                    for (Direction direction : Direction.Plane.HORIZONTAL) {
                        int candidateX = cell[0] + direction.getStepX();
                        int candidateZ = cell[1] + direction.getStepZ();
                        if (candidateX >= 0 && candidateX < GRID && candidateZ >= 0 && candidateZ < GRID
                                && !maze.active[candidateX][candidateZ] && !candidatesSeen[candidateX][candidateZ]) {
                            candidatesSeen[candidateX][candidateZ] = true;
                            candidates.add(new int[] {candidateX, candidateZ});
                        }
                    }
                }
                if (candidates.isEmpty()) {
                    break;
                }
                int[] cell = candidates.get(random.nextInt(candidates.size()));
                this.coraline$activate(maze, cell[0], cell[1]);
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

        return maze;
    }

    private void coraline$planStairs(RandomSource random, List<Maze> mazes) {
        for (int floor = 0; floor < mazes.size() - 1; floor++) {
            Maze low = mazes.get(floor);
            Maze high = mazes.get(floor + 1);

            List<StairPlan> candidates = new ArrayList<>();
            for (int[] cell : low.cells) {
                for (Direction direction : STAIR_DIRECTIONS) {
                    int previousX = cell[0] - direction.getStepX();
                    int previousZ = cell[1] - direction.getStepZ();
                    int nextX = cell[0] + direction.getStepX();
                    int nextZ = cell[1] + direction.getStepZ();
                    if (!this.coraline$isActive(low, previousX, previousZ)
                            || !this.coraline$isActive(high, previousX, previousZ)
                            || !this.coraline$isActive(low, nextX, nextZ)
                            || !this.coraline$isActive(high, cell[0], cell[1])
                            || !this.coraline$isActive(high, nextX, nextZ)
                            || low.roomCell[previousX][previousZ] || high.roomCell[previousX][previousZ]
                            || low.roomCell[cell[0]][cell[1]] || low.roomCell[nextX][nextZ]
                            || high.roomCell[cell[0]][cell[1]] || high.roomCell[nextX][nextZ]
                            || this.coraline$isReserved(low, previousX, previousZ)
                            || this.coraline$isReserved(low, cell[0], cell[1])
                            || this.coraline$isReserved(low, nextX, nextZ)
                            || this.coraline$isReserved(high, previousX, previousZ)
                            || this.coraline$isReserved(high, cell[0], cell[1])
                            || this.coraline$isReserved(high, nextX, nextZ)) {
                        continue;
                    }
                    candidates.add(new StairPlan(cell[0], cell[1], direction));
                }
            }

            if (candidates.isEmpty()) {
                while (mazes.size() > floor + 1) {
                    mazes.remove(mazes.size() - 1);
                }
                return;
            }

            int wanted = random.nextFloat() < SECOND_STAIR_CHANCE ? 2 : 1;
            for (int i = 0; i < wanted && !candidates.isEmpty(); i++) {
                StairPlan stair = candidates.remove(random.nextInt(candidates.size()));
                int nextX = stair.cellX() + stair.direction().getStepX();
                int nextZ = stair.cellZ() + stair.direction().getStepZ();
                int previousX = stair.cellX() - stair.direction().getStepX();
                int previousZ = stair.cellZ() - stair.direction().getStepZ();
                this.coraline$link(low, previousX, previousZ, stair.direction());
                this.coraline$link(high, previousX, previousZ, stair.direction());
                this.coraline$link(low, stair.cellX(), stair.cellZ(), stair.direction());
                this.coraline$link(high, stair.cellX(), stair.cellZ(), stair.direction());
                low.stairUp.add(stair);
                high.arrivals.add(new int[] {previousX, previousZ});
                high.arrivals.add(new int[] {stair.cellX(), stair.cellZ()});
                high.arrivals.add(new int[] {nextX, nextZ});
                candidates.removeIf(candidate -> this.coraline$stairPlansOverlap(stair, candidate));
            }
        }
    }

    private boolean coraline$stairPlansOverlap(StairPlan first, StairPlan second) {
        for (int firstOffset = -1; firstOffset <= 1; firstOffset++) {
            int firstX = first.cellX() + first.direction().getStepX() * firstOffset;
            int firstZ = first.cellZ() + first.direction().getStepZ() * firstOffset;
            for (int secondOffset = -1; secondOffset <= 1; secondOffset++) {
                int secondX = second.cellX() + second.direction().getStepX() * secondOffset;
                int secondZ = second.cellZ() + second.direction().getStepZ() * secondOffset;
                if (firstX == secondX && firstZ == secondZ) {
                    return true;
                }
            }
        }
        return false;
    }

    private void coraline$planSecretRoom(RandomSource random, List<Maze> mazes) {
        List<SecretRoomPlan> candidates = new ArrayList<>();
        int firstEligibleFloor = Math.max(1, mazes.size() / 2);
        for (int floor = firstEligibleFloor; floor < mazes.size(); floor++) {
            Maze maze = mazes.get(floor);
            for (int cellX = 0; cellX < GRID - 1; cellX++) {
                for (int cellZ = 0; cellZ < GRID - 1; cellZ++) {
                    if (!this.coraline$isActive(maze, cellX, cellZ)
                            || !this.coraline$isActive(maze, cellX + 1, cellZ)
                            || !this.coraline$isActive(maze, cellX, cellZ + 1)
                            || !this.coraline$isActive(maze, cellX + 1, cellZ + 1)
                            || maze.roomCell[cellX][cellZ] || maze.roomCell[cellX + 1][cellZ]
                            || maze.roomCell[cellX][cellZ + 1] || maze.roomCell[cellX + 1][cellZ + 1]
                            || this.coraline$isReserved(maze, cellX, cellZ)
                            || this.coraline$isReserved(maze, cellX + 1, cellZ)
                            || this.coraline$isReserved(maze, cellX, cellZ + 1)
                            || this.coraline$isReserved(maze, cellX + 1, cellZ + 1)) {
                        continue;
                    }
                    candidates.add(new SecretRoomPlan(floor, cellX, cellZ));
                }
            }
        }

        if (candidates.isEmpty()) {
            return;
        }
        SecretRoomPlan secretPlan = candidates.get(random.nextInt(candidates.size()));
        Room secretRoom = new Room(secretPlan.cellX(), secretPlan.cellZ(), RoomType.SECRET);
        Maze maze = mazes.get(secretPlan.floor());

        for (int offsetX = 0; offsetX <= 1; offsetX++) {
            for (int offsetZ = 0; offsetZ <= 1; offsetZ++) {
                int cellX = secretRoom.cellX + offsetX;
                int cellZ = secretRoom.cellZ + offsetZ;
                maze.roomCell[cellX][cellZ] = true;
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    int neighborX = cellX + direction.getStepX();
                    int neighborZ = cellZ + direction.getStepZ();
                    boolean neighborInsideRoom = neighborX >= secretRoom.cellX && neighborX <= secretRoom.cellX + 1
                            && neighborZ >= secretRoom.cellZ && neighborZ <= secretRoom.cellZ + 1;
                    if (neighborInsideRoom) {
                        this.coraline$link(maze, cellX, cellZ, direction);
                    } else if (this.coraline$isActive(maze, neighborX, neighborZ)) {
                        this.coraline$closeLink(maze, cellX, cellZ, direction);
                    }
                }
            }
        }
        maze.rooms.add(secretRoom);
    }

    private void coraline$planShaft(RandomSource random, List<Maze> mazes) {
        if (mazes.size() <= SHAFT_FLOOR_DEPTH) {
            return;
        }

        List<ShaftPlan> candidates = new ArrayList<>();
        for (int floor = SHAFT_FLOOR_DEPTH; floor < mazes.size(); floor++) {
            for (int cellX = 0; cellX < GRID - 1; cellX++) {
                for (int cellZ = 0; cellZ < GRID - 1; cellZ++) {
                    boolean valid = true;
                    for (int shaftFloor = floor - SHAFT_FLOOR_DEPTH; shaftFloor <= floor && valid; shaftFloor++) {
                        Maze maze = mazes.get(shaftFloor);
                        for (int offsetX = 0; offsetX <= 1 && valid; offsetX++) {
                            for (int offsetZ = 0; offsetZ <= 1; offsetZ++) {
                                int x = cellX + offsetX;
                                int z = cellZ + offsetZ;
                                if (!this.coraline$isActive(maze, x, z) || maze.roomCell[x][z]
                                        || this.coraline$isReserved(maze, x, z)) {
                                    valid = false;
                                    break;
                                }
                            }
                        }
                    }
                    if (valid) {
                        candidates.add(new ShaftPlan(floor, cellX, cellZ));
                    }
                }
            }
        }

        if (candidates.isEmpty()) {
            return;
        }
        ShaftPlan shaft = candidates.get(random.nextInt(candidates.size()));
        for (int floor = shaft.floor() - SHAFT_FLOOR_DEPTH; floor <= shaft.floor(); floor++) {
            Maze maze = mazes.get(floor);
            for (int offsetX = 0; offsetX < 2; offsetX++) {
                for (int offsetZ = 0; offsetZ < 2; offsetZ++) {
                    maze.shaftCells[shaft.cellX() + offsetX][shaft.cellZ() + offsetZ] = true;
                }
            }
        }

        Maze source = mazes.get(shaft.floor());
        Room shaftRoom = new Room(shaft.cellX(), shaft.cellZ(), RoomType.SHAFT);
        for (int offsetX = 0; offsetX < 2; offsetX++) {
            for (int offsetZ = 0; offsetZ < 2; offsetZ++) {
                int cellX = shaft.cellX() + offsetX;
                int cellZ = shaft.cellZ() + offsetZ;
                source.roomCell[cellX][cellZ] = true;
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    int neighborX = cellX + direction.getStepX();
                    int neighborZ = cellZ + direction.getStepZ();
                    boolean neighborInsideRoom = neighborX >= shaft.cellX() && neighborX <= shaft.cellX() + 1
                            && neighborZ >= shaft.cellZ() && neighborZ <= shaft.cellZ() + 1;
                    if (neighborInsideRoom) {
                        this.coraline$link(source, cellX, cellZ, direction);
                    }
                }
            }
        }
        boolean hasEntrance = false;
        for (int offsetX = 0; offsetX < 2 && !hasEntrance; offsetX++) {
            for (int offsetZ = 0; offsetZ < 2 && !hasEntrance; offsetZ++) {
                int cellX = shaft.cellX() + offsetX;
                int cellZ = shaft.cellZ() + offsetZ;
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    int neighborX = cellX + direction.getStepX();
                    int neighborZ = cellZ + direction.getStepZ();
                    boolean neighborInsideRoom = neighborX >= shaft.cellX() && neighborX <= shaft.cellX() + 1
                            && neighborZ >= shaft.cellZ() && neighborZ <= shaft.cellZ() + 1;
                    if (!neighborInsideRoom && this.coraline$isActive(source, neighborX, neighborZ)) {
                        this.coraline$link(source, cellX, cellZ, direction);
                        hasEntrance = true;
                        break;
                    }
                }
            }
        }
        source.rooms.add(shaftRoom);
        mazes.get(shaft.floor()).shafts.add(shaft);
    }

    private void coraline$buildShaft(Ctx c) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Maze maze : c.mazes) {
            for (ShaftPlan shaft : maze.shafts) {
                int startX = c.minX + shaft.cellX() * CELL_PITCH + 3;
                int startZ = c.minZ + shaft.cellZ() * CELL_PITCH + 3;
                int bottomY = c.slabY(shaft.floor() - SHAFT_FLOOR_DEPTH) + SLAB_THICKNESS;
                int topY = c.slabY(shaft.floor()) + SLAB_THICKNESS;
                for (int y = bottomY; y < topY; y++) {
                    for (int dx = 0; dx < SHAFT_OPENING_SIZE; dx++) {
                        for (int dz = 0; dz < SHAFT_OPENING_SIZE; dz++) {
                            c.set(pos.set(startX + dx, y, startZ + dz), AIR);
                        }
                    }
                    BlockState wall = this.coraline$floorMaterial(c, startX - 1, y, startZ - 1);
                    for (int offset = 0; offset < SHAFT_OPENING_SIZE; offset++) {
                        c.set(pos.set(startX - 1, y, startZ + offset), wall);
                        c.set(pos.set(startX + SHAFT_OPENING_SIZE, y, startZ + offset), wall);
                        c.set(pos.set(startX + offset, y, startZ - 1), wall);
                        c.set(pos.set(startX + offset, y, startZ + SHAFT_OPENING_SIZE), wall);
                    }
                }
            }
        }
    }

    private void coraline$closeLink(Maze maze, int cellX, int cellZ, Direction direction) {
        switch (direction) {
            case EAST -> maze.eastOpen[cellX][cellZ] = false;
            case WEST -> maze.eastOpen[cellX - 1][cellZ] = false;
            case SOUTH -> maze.southOpen[cellX][cellZ] = false;
            default -> maze.southOpen[cellX][cellZ - 1] = false;
        }
    }

    private void coraline$planPits(RandomSource random, List<Maze> mazes) {
        for (int floor = 0; floor < mazes.size(); floor++) {
            if (floor == 0) {
                continue;
            }
            Maze maze = mazes.get(floor);
            List<int[]> eligibleTiles = new ArrayList<>();
            for (int localX = 0; localX < SIZE; localX++) {
                for (int localZ = 0; localZ < SIZE; localZ++) {
                    if (this.coraline$isFloorHoleEligible(maze, localX, localZ)) {
                        eligibleTiles.add(new int[] {localX, localZ});
                    }
                }
            }
            if (eligibleTiles.isEmpty()) {
                continue;
            }

            int clusterCount = 1 + floor;
            int floorLimit = Math.min(eligibleTiles.size(), (floor + 1) * (floor + 4));
            for (int cluster = 0; cluster < clusterCount && !eligibleTiles.isEmpty(); cluster++) {
                int[] start = eligibleTiles.remove(random.nextInt(eligibleTiles.size()));
                List<int[]> frontier = new ArrayList<>();
                frontier.add(start);
                int minimumClusterSize = Math.max(2, floor / 2 + 2);
                int maximumClusterSize = Math.max(minimumClusterSize, 4 + floor);
                int clusterSize = random.nextInt(minimumClusterSize, maximumClusterSize + 1);
                for (int count = 0; count < clusterSize && !frontier.isEmpty() && floorLimit > 0; count++) {
                    int[] tile = frontier.remove(random.nextInt(frontier.size()));
                    if (maze.floorHoles[tile[0]][tile[1]]) {
                        continue;
                    }
                    maze.floorHoles[tile[0]][tile[1]] = true;
                    floorLimit--;
                    for (int[] offset : FLOOR_HOLE_DIRECTIONS) {
                        int nextX = tile[0] + offset[0];
                        int nextZ = tile[1] + offset[1];
                        if (this.coraline$isFloorHoleEligible(maze, nextX, nextZ)
                                && !maze.floorHoles[nextX][nextZ]
                                && frontier.stream().noneMatch(candidate -> candidate[0] == nextX && candidate[1] == nextZ)) {
                            frontier.add(new int[] {nextX, nextZ});
                        }
                    }
                }
                eligibleTiles.removeIf(tile -> maze.floorHoles[tile[0]][tile[1]]);
            }
        }
    }

    private boolean coraline$isFloorHoleEligible(Maze maze, int localX, int localZ) {
        if (localX < 0 || localX >= SIZE || localZ < 0 || localZ >= SIZE
                || this.coraline$tileAt(maze, localX, localZ) != TILE_OPEN
                || this.coraline$isStairFootprint(maze, localX, localZ)) {
            return false;
        }
        int cellX = localX / CELL_PITCH;
        int cellZ = localZ / CELL_PITCH;
        return this.coraline$isActive(maze, cellX, cellZ) && !maze.roomCell[cellX][cellZ]
                && (maze.spawnerCellX != cellX || maze.spawnerCellZ != cellZ)
                && !this.coraline$isReserved(maze, cellX, cellZ);
    }

    private void coraline$planFloorSpawners(RandomSource random, List<Maze> mazes) {
        for (Maze maze : mazes) {
            Room spawnerRoom = null;
            for (Room room : maze.rooms) {
                if (room.type == RoomType.NORMAL) {
                    spawnerRoom = room;
                    break;
                }
            }
            if (spawnerRoom != null) {
                spawnerRoom.spawner = true;
                continue;
            }

            List<int[]> candidates = new ArrayList<>();
            for (int cellX = 0; cellX < GRID; cellX++) {
                for (int cellZ = 0; cellZ < GRID; cellZ++) {
                    if (this.coraline$isSpawnerCellAvailable(maze, cellX, cellZ, true, true)) {
                        candidates.add(new int[] {cellX, cellZ});
                    }
                }
            }
            if (candidates.isEmpty()) {
                for (int cellX = 0; cellX < GRID; cellX++) {
                    for (int cellZ = 0; cellZ < GRID; cellZ++) {
                        if (this.coraline$isSpawnerCellAvailable(maze, cellX, cellZ, false, true)) {
                            candidates.add(new int[] {cellX, cellZ});
                        }
                    }
                }
            }
            if (candidates.isEmpty()) {
                for (int cellX = 0; cellX < GRID; cellX++) {
                    for (int cellZ = 0; cellZ < GRID; cellZ++) {
                        if (this.coraline$isSpawnerCellAvailable(maze, cellX, cellZ, false, false)) {
                            candidates.add(new int[] {cellX, cellZ});
                        }
                    }
                }
            }
            if (candidates.isEmpty()) {
                for (int cellX = 0; cellX < GRID; cellX++) {
                    for (int cellZ = 0; cellZ < GRID; cellZ++) {
                        if (this.coraline$isActive(maze, cellX, cellZ) && !maze.shaftCells[cellX][cellZ]) {
                            candidates.add(new int[] {cellX, cellZ});
                        }
                    }
                }
            }
            int[] cell = candidates.get(random.nextInt(candidates.size()));
            maze.spawnerCellX = cell[0];
            maze.spawnerCellZ = cell[1];
        }
    }

    private boolean coraline$isSpawnerCellAvailable(
            Maze maze, int cellX, int cellZ, boolean avoidReserved, boolean avoidStairs) {
        int localX = cellX * CELL_PITCH + 2;
        int localZ = cellZ * CELL_PITCH + 2;
        return this.coraline$isActive(maze, cellX, cellZ) && !maze.roomCell[cellX][cellZ]
                && !maze.shaftCells[cellX][cellZ] && !maze.floorHoles[localX][localZ]
                && (!avoidStairs || !this.coraline$isStairFootprint(maze, localX, localZ))
                && (!avoidReserved || !this.coraline$isReserved(maze, cellX, cellZ));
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
                    c.set(pos.set(x, slabY + layer, z), this.coraline$floorMaterial(c, x, slabY + layer, z));
                }

                if (above == null || this.coraline$tileAt(above, lx, lz) == TILE_NONE) {
                    c.set(pos.set(x, roofY, z), random.nextFloat() >= roofDecay
                            ? this.coraline$floorMaterial(c, x, roofY, z) : AIR);
                }

                if (tile == TILE_OPEN) {
                    for (int dy = 0; dy < OPEN_HEIGHT; dy++) {
                        c.set(pos.set(x, openStartY + dy, z), AIR);
                    }
                    continue;
                }

                boolean door = floor == 0 && this.coraline$isDoor(maze, lx, lz);
                boolean secretBarrier = this.coraline$isSecretBoundary(maze, lx, lz);
                float decay = wallDecay * (tile == TILE_EDGE_WALL ? 0.8F : 1.0F);
                int height = OPEN_HEIGHT;
                if (!door && !secretBarrier && random.nextFloat() < decay) {
                    height = random.nextInt(OPEN_HEIGHT);
                }
                for (int dy = 0; dy < OPEN_HEIGHT; dy++) {
                    pos.set(x, openStartY + dy, z);
                    if (door && dy < 2) {
                        c.set(pos, AIR);
                    } else if (dy < height) {
                        c.set(pos, this.coraline$floorMaterial(c, x, openStartY + dy, z));
                    } else if (dy == height && height < OPEN_HEIGHT) {
                        c.set(pos, AIR);
                    } else {
                        c.set(pos, AIR);
                    }
                }
            }
        }
    }

    private boolean coraline$isSecretBoundary(Maze maze, int lx, int lz) {
        for (Room room : maze.rooms) {
            if (room.type != RoomType.SECRET) {
                continue;
            }
            int minX = room.cellX * CELL_PITCH;
            int minZ = room.cellZ * CELL_PITCH;
            int maxX = minX + CELL_PITCH * 2;
            int maxZ = minZ + CELL_PITCH * 2;
            if ((lx == minX || lx == maxX) && lz >= minZ && lz <= maxZ
                    || (lz == minZ || lz == maxZ) && lx >= minX && lx <= maxX) {
                return true;
            }
        }
        return false;
    }

    private boolean coraline$isBasaltMaterial(Ctx c, int x, int y, int z) {
        float drip = this.coraline$noise(x, Integer.MAX_VALUE, z);
        float height = y - c.slabY0 + GRADIENT_DRIP_DEPTH * drip * drip * drip;
        float polishedChance = Mth.clamp((height - GRADIENT_SOLID_HEIGHT) / GRADIENT_BAND_HEIGHT, 0.0F, 1.0F);
        return this.coraline$noise(x, y, z) >= polishedChance;
    }

    private float coraline$noise(int x, int y, int z) {
        long hash = x * 0x9E3779B97F4A7C15L;
        hash ^= y * 0xC2B2AE3D27D4EB4FL;
        hash ^= z * 0x165667B19E3779F9L;
        hash = (hash ^ (hash >>> 30)) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ (hash >>> 27)) * 0x94D049BB133111EBL;
        hash ^= hash >>> 31;
        return (hash >>> 40) / (float) (1L << 24);
    }

    private void coraline$buildFoundation(Ctx c) {
        Maze ground = c.mazes.get(0);
        boolean[][] supportCells = new boolean[GRID][GRID];
        for (int cellX = CORE_MIN; cellX <= CORE_MAX; cellX++) {
            for (int cellZ = CORE_MIN; cellZ <= CORE_MAX; cellZ++) {
                supportCells[cellX][cellZ] = ground.active[cellX][cellZ];
            }
        }

        for (Direction direction : HORIZONTALS) {
            int[] outermost = ground.cells.get(0);
            int furthest = outermost[0] * direction.getStepX() + outermost[1] * direction.getStepZ();
            int centered = Math.abs(outermost[0] - CENTER_CELL) + Math.abs(outermost[1] - CENTER_CELL);
            for (int[] cell : ground.cells) {
                int distance = cell[0] * direction.getStepX() + cell[1] * direction.getStepZ();
                int offset = Math.abs(cell[0] - CENTER_CELL) + Math.abs(cell[1] - CENTER_CELL);
                if (distance > furthest || (distance == furthest && offset < centered)) {
                    outermost = cell;
                    furthest = distance;
                    centered = offset;
                }
            }
            supportCells[outermost[0]][outermost[1]] = true;
        }

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int supportTop = c.slabY0 - 1;
        for (int cellX = 0; cellX < GRID; cellX++) {
            for (int cellZ = 0; cellZ < GRID; cellZ++) {
                if (!supportCells[cellX][cellZ]) {
                    continue;
                }
                int startX = c.minX + cellX * CELL_PITCH + 1;
                int startZ = c.minZ + cellZ * CELL_PITCH + 1;
                for (int dx = 0; dx < CELL_OPEN_WIDTH; dx++) {
                    for (int dz = 0; dz < CELL_OPEN_WIDTH; dz++) {
                        int x = startX + dx;
                        int z = startZ + dz;
                        int groundY = c.level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                        for (int y = supportTop; y >= groundY; y--) {
                            c.set(pos.set(x, y, z), c.basalt);
                        }
                    }
                }
            }
        }
    }

    private BlockState coraline$floorMaterial(Ctx c, int x, int y, int z) {
        return this.coraline$isBasaltMaterial(c, x, y, z) ? c.basalt : c.brick;
    }

    private ItemStack[] coraline$randomArmorSet(RandomSource random, int tier) {
        ItemStack[] armor = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
        List<Integer> availableSlots = new ArrayList<>(List.of(0, 1, 2, 3));
        int armorPieces = random.nextInt(1, 4);
        for (int piece = 0; piece < armorPieces; piece++) {
            int slot = availableSlots.remove(random.nextInt(availableSlots.size()));
            Item item = switch (tier) {
                case 1 -> switch (slot) {
                    case 0 -> RediscoveredItems.studded_boots;
                    case 1 -> RediscoveredItems.studded_leggings;
                    case 2 -> RediscoveredItems.studded_chestplate;
                    default -> RediscoveredItems.studded_helmet;
                };
                default -> switch (slot) {
                    case 0 -> RediscoveredItems.plate_boots;
                    case 1 -> RediscoveredItems.plate_leggings;
                    case 2 -> RediscoveredItems.plate_chestplate;
                    default -> RediscoveredItems.plate_helmet;
                };
            };
            armor[slot] = new ItemStack(item);
        }
        return armor;
    }

    private void coraline$configureArmoredSpawner(BlockPos pos, SpawnerBlockEntity spawner,
            EntityType<?> mob, int tier, RandomSource random) {
        CompoundTag spawnerData = spawner.getSpawner().save(new CompoundTag());
        CompoundTag spawnData = spawnerData.getCompound("SpawnData");
        CompoundTag entity = spawnData.getCompound("entity");

        ListTag armorItems = new ListTag();
        for (ItemStack armorPiece : this.coraline$randomArmorSet(random, tier)) {
            armorItems.add(armorPiece.save(new CompoundTag()));
        }
        entity.put("ArmorItems", armorItems);

        if (tier >= PLATE_TIER) {
            ListTag armorDropChances = new ListTag();
            for (int slot = 0; slot < 4; slot++) {
                armorDropChances.add(FloatTag.valueOf(0.0F));
            }
            entity.put("ArmorDropChances", armorDropChances);
        }

        ListTag handItems = new ListTag();
        // ASSUMPTION: a spawner entity tag with extra data skips finalizeSpawn, so skeletons must be handed their bow here.
        // I suspect this could be better implemented if I inspect the BaseSpawner Vanilla source class.
        ItemStack mainHand = mob == EntityType.ZOMBIE
                ? (random.nextFloat() < 0.65F ? new ItemStack(Items.IRON_SWORD) : ItemStack.EMPTY)
                : new ItemStack(Items.BOW);
        handItems.add(mainHand.save(new CompoundTag()));
        handItems.add(new CompoundTag());
        entity.put("HandItems", handItems);

        spawnData.put("entity", entity);
        spawnerData.put("SpawnData", spawnData);
        spawner.getSpawner().load(null, pos, spawnerData);
        spawner.setChanged();
    }

    private boolean coraline$placeSpawner(Ctx c, BlockPos pos, int tier) {
        if (!c.level.getBlockState(pos.below()).isSolid()) {
            return false;
        }
        c.level.setBlock(pos, Blocks.SPAWNER.defaultBlockState(), 2);
        if (c.level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            EntityType<?> mob = c.random.nextBoolean() ? EntityType.ZOMBIE : EntityType.SKELETON;
            spawner.setEntityId(mob, c.random);
            if (tier > 0) {
                this.coraline$configureArmoredSpawner(pos, spawner, mob, tier, c.random);
            }
            return true;
        }
        return false;
    }

    private void coraline$carvePits(Ctx c, int floor) {
        Maze maze = c.mazes.get(floor);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int slabY = c.slabY(floor);
        for (int localX = 0; localX < SIZE; localX++) {
            for (int localZ = 0; localZ < SIZE; localZ++) {
                if (!maze.floorHoles[localX][localZ]) {
                    continue;
                }
                for (int layer = 0; layer < SLAB_THICKNESS; layer++) {
                    c.set(pos.set(c.minX + localX, slabY + layer, c.minZ + localZ), AIR);
                }
            }
        }
    }

    private void coraline$placeStairs(Ctx c, int floor) {
        Maze maze = c.mazes.get(floor);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int walkY = c.slabY(floor) + SLAB_THICKNESS;

        for (StairPlan stair : maze.stairUp) {
            int startX = c.minX + stair.cellX() * CELL_PITCH + 1;
            int startZ = c.minZ + stair.cellZ() * CELL_PITCH + 1;
            Direction direction = stair.direction();

            for (int step = 0; step < LEVEL_PITCH; step++) {
                for (int width = 0; width < CELL_OPEN_WIDTH; width++) {
                    int x = startX + (direction.getAxis() == Direction.Axis.X ? step : width);
                    int z = startZ + (direction.getAxis() == Direction.Axis.Z ? step : width);
                    int stepY = walkY + step;
                    for (int dy = 1; dy <= STAIR_HEADROOM; dy++) {
                        c.set(pos.set(x, stepY + dy, z), AIR);
                    }
                    for (int supportY = walkY; supportY < stepY; supportY++) {
                        c.set(pos.set(x, supportY, z),
                                this.coraline$floorMaterial(c, x, supportY, z));
                    }
                    BlockState stairState = this.coraline$isBasaltMaterial(c, x, stepY, z)
                            ? c.basaltStair : c.stair;
                    c.set(pos.set(x, stepY, z), stairState.setValue(StairBlock.FACING, direction));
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
            c.set(pos.set(x, stepY, z), c.basaltStair.setValue(StairBlock.FACING, outward.getOpposite()));
            for (int y = stepY - 1; y >= stepY - 4; y--) {
                BlockState state = c.level.getBlockState(pos.set(x, y, z));
                if (state.blocksMotion()) {
                    break;
                }
                c.set(pos, c.basalt);
            }
        }
    }

    private void coraline$furnishRoom(Ctx c, Maze maze, Room room, int walkY, int tier) {
        WorldGenLevel level = c.level;
        RandomSource random = c.random;
        if (room.type == RoomType.SHAFT) {
            return;
        }
        int startX = c.minX + room.cellX * CELL_PITCH + 1;
        int startZ = c.minZ + room.cellZ * CELL_PITCH + 1;

        int chestCount = room.type == RoomType.SECRET ? 1 : room.spawner ? random.nextInt(2, 4) : 2;
        if (room.spawner) {
            BlockPos center = new BlockPos(startX + ROOM_CENTER_OFFSET, walkY, startZ + ROOM_CENTER_OFFSET);
            this.coraline$placeSpawner(c, center, tier);
        }

        List<ChestSpot> spots = new ArrayList<>();
        if (!room.spawner) {
            for (int i = 0; i <= ROOM_CORNER_OFFSET; i++) {
                for (int j = 0; j <= ROOM_CORNER_OFFSET; j++) {
                    if (i != 0 && i != ROOM_CORNER_OFFSET && j != 0 && j != ROOM_CORNER_OFFSET) {
                        continue;
                    }
                    BlockPos spot = new BlockPos(startX + i, walkY, startZ + j);
                    if (!level.isEmptyBlock(spot) || !level.getBlockState(spot.below()).isSolid()) {
                        continue;
                    }
                    this.coraline$addChestSpots(c, maze, spot, spots);
                }
            }
        }
        if (room.spawner) {
            for (Direction wallSide : List.of(Direction.WEST, Direction.EAST)) {
                int chestX = wallSide == Direction.WEST ? startX : startX + ROOM_CORNER_OFFSET;
                for (int zOffset : List.of(2, 4)) {
                    BlockPos spot = new BlockPos(chestX, walkY, startZ + zOffset);
                    if (level.isEmptyBlock(spot) && level.getBlockState(spot.below()).isSolid()
                            && spots.stream().noneMatch(existing -> existing.pos().equals(spot))) {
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
            BlockPos wallPos = spot.pos().relative(spot.facing().getOpposite());
            if (room.spawner && !level.getBlockState(wallPos).isSolid()) {
                c.set(wallPos, c.brick);
            }
            level.setBlock(spot.pos(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, spot.facing()), 2);
            ResourceLocation lootTable = room.type == RoomType.SECRET ? SECRET_ROOM_LOOT : this.coraline$lootForTier(tier);
            RandomizableContainerBlockEntity.setLootTable(level, random, spot.pos(), lootTable);
            placed.add(spot.pos());
        }
    }

    private void coraline$addChestSpots(Ctx c, Maze maze, BlockPos spot, List<ChestSpot> spots) {
        int localX = spot.getX() - c.minX;
        int localZ = spot.getZ() - c.minZ;
        boolean cellInterior = localX % CELL_PITCH != 0 && localZ % CELL_PITCH != 0;
        for (Direction wallSide : Direction.Plane.HORIZONTAL) {
            BlockPos wall = spot.relative(wallSide);
            if (cellInterior
                    && this.coraline$tileAt(maze, localX + wallSide.getStepX(), localZ + wallSide.getStepZ()) == TILE_WALL
                    && c.level.getBlockState(wall).isSolid()
                    && c.level.getBlockState(wall.above()).isSolid()) {
                spots.add(new ChestSpot(spot, wallSide.getOpposite()));
            }
        }
    }

    private ResourceLocation coraline$lootForTier(int tier) {
        return switch (tier) {
            case 0 -> LOWER_TIER_LOOT;
            case 1 -> MIDDLE_TIER_LOOT;
            default -> UPPER_TIER_LOOT;
        };
    }

    private void coraline$placeProgressLoot(Ctx c, int floor) {
        int tier = this.coraline$tierForFloor(floor, c.mazes.size());
        int chestCount = tier;
        if (chestCount == 0) {
            return;
        }

        Maze maze = c.mazes.get(floor);
        int walkY = c.slabY(floor) + SLAB_THICKNESS;
        List<ChestSpot> candidates = new ArrayList<>();
        for (int lx = 0; lx < SIZE; lx++) {
            for (int lz = 0; lz < SIZE; lz++) {
                int cellX = lx / CELL_PITCH;
                int cellZ = lz / CELL_PITCH;
                if (this.coraline$tileAt(maze, lx, lz) != TILE_OPEN
                        || !this.coraline$isActive(maze, cellX, cellZ)
                        || maze.floorHoles[lx][lz]
                        || this.coraline$isReserved(maze, cellX, cellZ)
                        || this.coraline$isStairFootprint(maze, lx, lz)) {
                    continue;
                }
                BlockPos pos = new BlockPos(c.minX + lx, walkY, c.minZ + lz);
                if (!c.level.isEmptyBlock(pos) || !c.level.getBlockState(pos.below()).isSolid()) {
                    continue;
                }
                this.coraline$addChestSpots(c, maze, pos, candidates);
            }
        }

        List<BlockPos> placed = new ArrayList<>();
        while (placed.size() < chestCount && !candidates.isEmpty()) {
            ChestSpot spot = candidates.remove(c.random.nextInt(candidates.size()));
            if (placed.stream().anyMatch(other -> other.distManhattan(spot.pos()) < 3)) {
                continue;
            }
            c.level.setBlock(spot.pos(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, spot.facing()), 2);
            RandomizableContainerBlockEntity.setLootTable(c.level, c.random, spot.pos(), this.coraline$lootForTier(tier));
            placed.add(spot.pos());
        }
    }

    private void coraline$placeAsh(Ctx c, int floor) {
        Maze maze = c.mazes.get(floor);
        int walkY = c.slabY(floor) + SLAB_THICKNESS;
        BlockState ash = ModRegistry.ASH_BLOCK.get().defaultBlockState();
        int clusters = c.random.nextInt(2, 5);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int cluster = 0; cluster < clusters; cluster++) {
            int[] cell = maze.cells.get(c.random.nextInt(maze.cells.size()));
            int centerX = cell[0] * CELL_PITCH + c.random.nextInt(1, CELL_OPEN_WIDTH + 1);
            int centerZ = cell[1] * CELL_PITCH + c.random.nextInt(1, CELL_OPEN_WIDTH + 1);
            int radius = c.random.nextInt(1, 4);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) > radius + 1 || c.random.nextFloat() < 0.2F) {
                        continue;
                    }
                    int localX = centerX + dx;
                    int localZ = centerZ + dz;
                    int cellX = localX / CELL_PITCH;
                    int cellZ = localZ / CELL_PITCH;
                    if (localX < 0 || localX >= SIZE || localZ < 0 || localZ >= SIZE
                            || this.coraline$tileAt(maze, localX, localZ) != TILE_OPEN
                            || !this.coraline$isActive(maze, cellX, cellZ)
                            || maze.floorHoles[localX][localZ]
                            || this.coraline$isReserved(maze, cellX, cellZ)
                            || this.coraline$isStairFootprint(maze, localX, localZ)) {
                        continue;
                    }
                    int x = c.minX + localX;
                    int z = c.minZ + localZ;
                    BlockPos ashPos = pos.set(x, walkY, z);
                    if (!c.level.isEmptyBlock(ashPos) || !c.level.getBlockState(ashPos.below()).isSolid()) {
                        continue;
                    }
                    int layers = c.random.nextInt(1, 4);
                    c.set(ashPos, ash.setValue(AshLayerBlock.LAYERS, layers));
                }
            }
        }
    }

    private int coraline$tierForFloor(int floor, int floorCount) {
        return Math.min(2, floor * 3 / floorCount);
    }

    private void coraline$spawnGuards(Ctx c, int floor) {
        Maze maze = c.mazes.get(floor);
        List<int[]> spawnCells = new ArrayList<>();
        for (int[] cell : maze.cells) {
            int localX = cell[0] * CELL_PITCH + 2;
            int localZ = cell[1] * CELL_PITCH + 2;
            if (!maze.floorHoles[localX][localZ] && !maze.roomCell[cell[0]][cell[1]]
                    && !this.coraline$isReserved(maze, cell[0], cell[1])) {
                spawnCells.add(cell);
            }
        }

        int tier = this.coraline$tierForFloor(floor, c.mazes.size());
        int walkY = c.slabY(floor) + SLAB_THICKNESS;
        for (int guardIndex = 0; guardIndex < 2; guardIndex++) {
            if (spawnCells.isEmpty()) {
                break;
            }
            boolean skeleton = guardIndex == 1;
            int[] cell = spawnCells.remove(c.random.nextInt(spawnCells.size()));
            BlockPos pos = new BlockPos(c.minX + cell[0] * CELL_PITCH + 2, walkY,
                    c.minZ + cell[1] * CELL_PITCH + 2);
            if (!c.level.isEmptyBlock(pos)) {
                continue;
            }
            Mob guard = skeleton ? EntityType.SKELETON.create(c.level.getLevel()) : EntityType.ZOMBIE.create(c.level.getLevel());
            if (guard == null) {
                continue;
            }
            guard.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, c.random.nextFloat() * 360.0F, 0.0F);
            guard.setPersistenceRequired();
            guard.finalizeSpawn(c.level, c.level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);

            if (tier >= 1) {
                for (EquipmentSlot armorSlot : List.of(
                        EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD)) {
                    guard.setItemSlot(armorSlot, ItemStack.EMPTY);
                }
                ItemStack[] armor = this.coraline$randomArmorSet(c.random, tier);
                guard.setItemSlot(EquipmentSlot.FEET, armor[0]);
                guard.setItemSlot(EquipmentSlot.LEGS, armor[1]);
                guard.setItemSlot(EquipmentSlot.CHEST, armor[2]);
                guard.setItemSlot(EquipmentSlot.HEAD, armor[3]);
            }
            if (tier == 2 && skeleton) {
                ItemStack quiver = new ItemStack(RediscoveredItems.quiver);
                NonNullList<ItemStack> contents = NonNullList.withSize(QuiverContents.SLOT_COUNT, ItemStack.EMPTY);
                contents.set(0, new ItemStack(Items.ARROW, 48));
                QuiverContents.write(quiver, contents);
                guard.setItemSlot(EquipmentSlot.CHEST, quiver);
                guard.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                guard.setDropChance(EquipmentSlot.CHEST, 0.1F);
            } else if (!skeleton && c.random.nextFloat() < 0.4F + tier * 0.2F) {
                guard.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                guard.setDropChance(EquipmentSlot.MAINHAND, 0.1F);
            }
            c.level.addFreshEntityWithPassengers(guard);
        }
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
        if (cellX >= 0 && cellX < GRID && cellZ >= 0 && cellZ < GRID
                && maze.shaftCells[cellX][cellZ]) {
            return true;
        }
        for (StairPlan stair : maze.stairUp) {
            if ((stair.cellX() == cellX && stair.cellZ() == cellZ)
                    || (stair.cellX() + stair.direction().getStepX() == cellX
                            && stair.cellZ() + stair.direction().getStepZ() == cellZ)) {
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

    private boolean coraline$isStairFootprint(Maze maze, int lx, int lz) {
        for (StairPlan stair : maze.stairUp) {
            int startX = stair.cellX() * CELL_PITCH + 1;
            int startZ = stair.cellZ() * CELL_PITCH + 1;
            for (int step = 0; step < LEVEL_PITCH; step++) {
                for (int width = 0; width < CELL_OPEN_WIDTH; width++) {
                    int stairX = startX + (stair.direction().getAxis() == Direction.Axis.X ? step : width);
                    int stairZ = startZ + (stair.direction().getAxis() == Direction.Axis.Z ? step : width);
                    if (lx == stairX && lz == stairZ) {
                        return true;
                    }
                }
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
            return TILE_OPEN;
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

    private record StairPlan(int cellX, int cellZ, Direction direction) {
    }

    private record ShaftPlan(int floor, int cellX, int cellZ) {
    }

    private record SecretRoomPlan(int floor, int cellX, int cellZ) {
    }

    private enum RoomType {
        NORMAL,
        SECRET,
        SHAFT
    }

    private static final class Room {
        final int cellX;
        final int cellZ;
        final RoomType type;
        boolean spawner;

        Room(int cellX, int cellZ, boolean spawner) {
            this(cellX, cellZ, RoomType.NORMAL);
            this.spawner = spawner;
        }

        Room(int cellX, int cellZ, RoomType type) {
            this.cellX = cellX;
            this.cellZ = cellZ;
            this.type = type;
        }
    }

    private static final class Maze {
        final boolean[][] active = new boolean[GRID][GRID];
        final boolean[][] eastOpen = new boolean[GRID][GRID];
        final boolean[][] southOpen = new boolean[GRID][GRID];
        final boolean[][] roomCell = new boolean[GRID][GRID];
        final boolean[][] shaftCells = new boolean[GRID][GRID];
        final boolean[][] floorHoles = new boolean[SIZE][SIZE];
        int spawnerCellX = -1;
        int spawnerCellZ = -1;
        final List<int[]> cells = new ArrayList<>();
        final List<Room> rooms = new ArrayList<>();
        final List<StairPlan> stairUp = new ArrayList<>();
        final List<ShaftPlan> shafts = new ArrayList<>();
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
        final BlockState basalt = Blocks.BASALT.defaultBlockState();
        final BlockState stair = CoralineBlocks.POLISHED_BASALT_STAIRS.get().defaultBlockState();
        final BlockState basaltStair = CoralineBlocks.BASALT_STAIRS.get().defaultBlockState();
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