package net.zharok01.coralinesystems.worldgen.feature;

import com.legacy.rediscovered.registry.RediscoveredItems;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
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
    private static final int DITHER_CELL_SIZE = 3;
    private static final int LEVEL_PITCH = SLAB_THICKNESS + OPEN_HEIGHT;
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
    private static final float DROP_PIT_CHANCE = 0.6F;
    private static final int MIN_ENTRANCES = 2;
    private static final int MAX_ENTRANCES = 3;

    private static final Direction[] STAIR_DIRECTIONS = {Direction.EAST, Direction.SOUTH};
    private static final int TILE_NONE = -1;
    private static final int TILE_OPEN = 0;
    private static final int TILE_WALL = 1;
    private static final int TILE_EDGE_WALL = 2;

    private static final int PIT_NONE = 0;
    private static final int PIT_DROP = 1;

    private static final Direction[] HORIZONTALS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    // ASSUMPTION: KubeJS will provide these three tiered chest loot tables.
    private static final ResourceLocation LOWER_TIER_LOOT = new ResourceLocation("gamma", "chests/basalt_tower_lower");
    private static final ResourceLocation MIDDLE_TIER_LOOT = new ResourceLocation("gamma", "chests/basalt_tower_middle");
    private static final ResourceLocation UPPER_TIER_LOOT = new ResourceLocation("gamma", "chests/basalt_tower_upper");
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
                this.coraline$furnishRoom(c, room, c.slabY(floor) + SLAB_THICKNESS,
                        this.coraline$tierForFloor(floor, mazes.size()));
            }
            this.coraline$spawnGuards(c, floor);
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

    private void coraline$planPits(RandomSource random, List<Maze> mazes) {
        for (int floor = 0; floor < mazes.size(); floor++) {
            Maze maze = mazes.get(floor);
            Maze lower = floor == 0 ? null : mazes.get(floor - 1);

            List<int[]> dropCandidates = new ArrayList<>();
            for (int[] cell : maze.cells) {
                int x = cell[0];
                int z = cell[1];
                if (maze.roomCell[x][z] || this.coraline$isReserved(maze, x, z)) {
                    continue;
                }
                int links = this.coraline$linkCount(maze, x, z);
                if (lower != null && links <= 2 && lower.active[x][z] && !lower.roomCell[x][z]
                        && lower.pit[x][z] == PIT_NONE && !this.coraline$isReserved(lower, x, z)) {
                    dropCandidates.add(cell);
                }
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
                    c.set(pos.set(x, slabY + layer, z), this.coraline$floorMaterial(c, floor, x, slabY + layer, z));
                }

                if (above == null || this.coraline$tileAt(above, lx, lz) == TILE_NONE) {
                    c.set(pos.set(x, roofY, z), random.nextFloat() >= roofDecay
                            ? this.coraline$floorMaterial(c, floor, x, roofY, z) : AIR);
                }

                if (tile == TILE_OPEN) {
                    for (int dy = 0; dy < OPEN_HEIGHT; dy++) {
                        c.set(pos.set(x, openStartY + dy, z), AIR);
                    }
                    continue;
                }

                boolean door = floor == 0 && this.coraline$isDoor(maze, lx, lz);
                float decay = wallDecay * (tile == TILE_EDGE_WALL ? 0.8F : 1.0F);
                int height = OPEN_HEIGHT;
                if (!door && random.nextFloat() < decay) {
                    height = random.nextInt(OPEN_HEIGHT);
                }
                for (int dy = 0; dy < OPEN_HEIGHT; dy++) {
                    pos.set(x, openStartY + dy, z);
                    if (door && dy < 2) {
                        c.set(pos, AIR);
                    } else if (dy < height) {
                        c.set(pos, this.coraline$floorMaterial(c, floor, x, openStartY + dy, z));
                    } else if (dy == height && height < OPEN_HEIGHT) {
                        c.set(pos, AIR);
                    } else {
                        c.set(pos, AIR);
                    }
                }
            }
        }
    }

    private float coraline$basaltChance(int floor) {
        return switch (floor) {
            case 0 -> 1.0F;
            case 1 -> 0.75F;
            case 2 -> 0.4F;
            case 3 -> 0.15F;
            default -> 0.0F;
        };
    }

    private boolean coraline$isBasaltMaterial(int floor, int x, int y, int z) {
        int cellX = Math.floorDiv(x, DITHER_CELL_SIZE);
        int cellY = Math.floorDiv(y, DITHER_CELL_SIZE);
        int cellZ = Math.floorDiv(z, DITHER_CELL_SIZE);
        long hash = cellX * 0x9E3779B97F4A7C15L;
        hash ^= cellY * 0xC2B2AE3D27D4EB4FL;
        hash ^= cellZ * 0x165667B19E3779F9L;
        hash = (hash ^ (hash >>> 30)) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ (hash >>> 27)) * 0x94D049BB133111EBL;
        hash ^= hash >>> 31;
        float noise = (hash >>> 40) / (float) (1L << 24);
        return noise < this.coraline$basaltChance(floor);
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

    private BlockState coraline$floorMaterial(Ctx c, int floor, int x, int y, int z) {
        return this.coraline$isBasaltMaterial(floor, x, y, z) ? c.basalt : c.brick;
    }

    private ItemStack[] coraline$randomArmorSet(RandomSource random, int tier) {
        ItemStack[] armor = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
        List<Integer> availableSlots = new ArrayList<>(List.of(0, 1, 2, 3));
        int armorPieces = random.nextInt(1, 4);
        for (int piece = 0; piece < armorPieces; piece++) {
            int slot = availableSlots.remove(random.nextInt(availableSlots.size()));
            Item item = switch (tier) {
                case 0 -> switch (slot) {
                    case 0 -> Items.CHAINMAIL_BOOTS;
                    case 1 -> Items.CHAINMAIL_LEGGINGS;
                    case 2 -> Items.CHAINMAIL_CHESTPLATE;
                    default -> Items.CHAINMAIL_HELMET;
                };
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

        ListTag handItems = new ListTag();
        ItemStack mainHand = mob == EntityType.ZOMBIE && random.nextFloat() < 0.65F
                ? new ItemStack(Items.IRON_SWORD) : ItemStack.EMPTY;
        handItems.add(mainHand.save(new CompoundTag()));
        handItems.add(new CompoundTag());
        entity.put("HandItems", handItems);

        spawnData.put("entity", entity);
        spawnerData.put("SpawnData", spawnData);
        // Avoid a synchronous chunk lookup from SpawnerBlockEntity during off-thread world generation.
        spawner.getSpawner().load(null, pos, spawnerData);
        spawner.setChanged();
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
                                this.coraline$floorMaterial(c, floor, x, supportY, z));
                    }
                    BlockState stairState = this.coraline$isBasaltMaterial(floor, x, stepY, z)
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

    private void coraline$furnishRoom(Ctx c, Room room, int walkY, int tier) {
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
                    EntityType<?> mob = random.nextBoolean() ? EntityType.ZOMBIE : EntityType.SKELETON;
                    spawner.setEntityId(mob, random);
                    this.coraline$configureArmoredSpawner(center, spawner, mob, tier, random);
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
            ResourceLocation lootTable = switch (tier) {
                case 0 -> LOWER_TIER_LOOT;
                case 1 -> MIDDLE_TIER_LOOT;
                default -> UPPER_TIER_LOOT;
            };
            RandomizableContainerBlockEntity.setLootTable(level, random, spot.pos(), lootTable);
            placed.add(spot.pos());
        }
    }

    private int coraline$tierForFloor(int floor, int floorCount) {
        return Math.min(2, floor * 3 / floorCount);
    }

    private void coraline$spawnGuards(Ctx c, int floor) {
        Maze maze = c.mazes.get(floor);
        List<int[]> spawnCells = new ArrayList<>();
        for (int[] cell : maze.cells) {
            if (maze.pit[cell[0]][cell[1]] == PIT_NONE && !maze.roomCell[cell[0]][cell[1]]
                    && !this.coraline$isReserved(maze, cell[0], cell[1])) {
                spawnCells.add(cell);
            }
        }

        int tier = this.coraline$tierForFloor(floor, c.mazes.size());
        int walkY = c.slabY(floor) + SLAB_THICKNESS;
        // ASSUMPTION: Every level receives one zombie and one skeleton as its baseline guard group.
        for (int guardIndex = 0; guardIndex < 2; guardIndex++) {
            if (spawnCells.isEmpty()) {
                break;
            }
            boolean skeleton = guardIndex == 1;
            int[] cell = spawnCells.remove(c.random.nextInt(spawnCells.size()));
            BlockPos pos = new BlockPos(c.minX + cell[0] * CELL_PITCH + 2, walkY,
                    c.minZ + cell[1] * CELL_PITCH + 2);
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
        final int[][] pit = new int[GRID][GRID];
        final List<int[]> cells = new ArrayList<>();
        final List<Room> rooms = new ArrayList<>();
        final List<StairPlan> stairUp = new ArrayList<>();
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