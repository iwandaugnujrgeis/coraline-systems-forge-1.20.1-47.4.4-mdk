package net.zharok01.coralinesystems.worldgen.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.DungeonHooks;
import net.minecraftforge.registries.ForgeRegistries;
import net.zharok01.coralinesystems.registry.CoralineBlocks;

import java.util.ArrayList;
import java.util.List;

public final class MirrorDungeon {

    private static final int ROOM_RADIUS = 3;
    private static final int ROOM_HEIGHT = 5;
    private static final int ROOM_PITCH = ROOM_RADIUS * 2 + 3;
    private static final int LEVEL_PITCH = ROOM_HEIGHT + 2;
    private static final int WALL_LAYER = 1;
    private static final int MAX_ARM_LENGTH = 2;

    private static final int PORTAL_HALF_WIDTH = 1;
    private static final int PORTAL_HEIGHT = 3;
    private static final int POST_OFFSET = 2;
    private static final int DOOR_HALF_WIDTH = 1;
    private static final int DOOR_HEIGHT = 3;

    private static final float MOSSY_CHANCE = 0.3F;
    private static final float COBWEB_CHANCE = 0.05F;
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    @SuppressWarnings("removal") private static final ResourceLocation ACCENT_BRICKS_ID = new ResourceLocation("kubejs", "smooth_stone_bricks");
    @SuppressWarnings("removal") private static final ResourceLocation ROOM_LOOT = new ResourceLocation("gamma", "chests/dungeon_loot");
    private static final BlockState COBWEB = Blocks.COBWEB.defaultBlockState();

    private final WorldGenLevel level;
    private final BlockPos center;
    private final RandomSource random;
    private final BlockState accentBrick;
    private final int signX;
    private final int signZ;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    private MirrorDungeon(WorldGenLevel level, BlockPos center) {
        this.level = level;
        this.center = center;
        this.signX = center.getX() < 0 ? -1 : 1;
        this.signZ = center.getZ() < 0 ? -1 : 1;
        BlockPos canonical = new BlockPos(
                this.signX < 0 ? -1 - center.getX() : center.getX(),
                center.getY(),
                this.signZ < 0 ? -1 - center.getZ() : center.getZ());
        this.random = RandomSource.create(level.getSeed() ^ canonical.asLong());
        Block accentBlock = ForgeRegistries.BLOCKS.getValue(ACCENT_BRICKS_ID);
        this.accentBrick = accentBlock == Blocks.AIR
                ? Blocks.STONE_BRICKS.defaultBlockState()
                : accentBlock.defaultBlockState();
    }

    public static BlockPos coraline$reflect(BlockPos pos, Direction.Axis reflectionAxis) {
        return reflectionAxis == Direction.Axis.X
                ? new BlockPos(-1 - pos.getX(), pos.getY(), pos.getZ())
                : new BlockPos(pos.getX(), pos.getY(), -1 - pos.getZ());
    }

    public static void build(WorldGenLevel level, BlockPos center, Direction.Axis reflectionAxis) {
        new MirrorDungeon(level, center).coraline$build(reflectionAxis);
    }

    private void coraline$build(Direction.Axis reflectionAxis) {
        int lengthX = this.random.nextInt(1, MAX_ARM_LENGTH + 1);
        int lengthY = this.random.nextInt(1, MAX_ARM_LENGTH + 1);
        int lengthZ = this.random.nextInt(1, MAX_ARM_LENGTH + 1);

        List<Room> rooms = new ArrayList<>();
        rooms.add(new Room(BlockPos.ZERO, null, false));
        for (Direction arm : Direction.values()) {
            int length = switch (arm.getAxis()) {
                case X -> lengthX;
                case Y -> lengthY;
                default -> lengthZ;
            };
            for (int step = 1; step <= length; step++) {
                BlockPos offset = new BlockPos(
                        arm.getStepX() * step * ROOM_PITCH,
                        arm.getStepY() * step * LEVEL_PITCH,
                        arm.getStepZ() * step * ROOM_PITCH);
                rooms.add(new Room(offset, arm, step == length));
            }
        }

        boolean upwardOnPositiveArms = this.random.nextBoolean();
        int mainRoomCount = rooms.size();
        for (int roomIndex = 1; roomIndex < mainRoomCount; roomIndex++) {
            Room room = rooms.get(roomIndex);
            Direction arm = room.parentDirection();
            if (!room.vault() || arm.getAxis() == Direction.Axis.Y) {
                continue;
            }

            boolean positiveArm = arm == Direction.EAST || arm == Direction.SOUTH;
            Direction verticalArm = positiveArm == upwardOnPositiveArms ? Direction.UP : Direction.DOWN;
            BlockPos verticalOffset = room.offset().relative(verticalArm, LEVEL_PITCH);
            rooms.add(new Room(verticalOffset, verticalArm, false));

            Direction sideArm = arm.getAxis() == Direction.Axis.X
                    ? (this.random.nextBoolean() ? Direction.NORTH : Direction.SOUTH)
                    : (this.random.nextBoolean() ? Direction.EAST : Direction.WEST);
            rooms.add(new Room(verticalOffset.relative(sideArm, ROOM_PITCH), sideArm, true));
        }

        for (Room room : rooms) {
            this.coraline$shell(room);
        }
        for (Room room : rooms) {
            BlockPos offset = room.offset();
            for (int dx = -ROOM_RADIUS; dx <= ROOM_RADIUS; dx++) {
                for (int dy = 0; dy < ROOM_HEIGHT; dy++) {
                    for (int dz = -ROOM_RADIUS; dz <= ROOM_RADIUS; dz++) {
                        this.coraline$set(offset.offset(dx, dy, dz), Blocks.CAVE_AIR.defaultBlockState(), false);
                    }
                }
            }
        }

        for (Room room : rooms) {
            this.coraline$decorateRoom(room);
        }

        for (Room room : rooms) {
            if (room.parentDirection() == null) {
                continue;
            }
            if (room.parentDirection().getAxis() == Direction.Axis.Y) {
                this.coraline$ladders(room);
            } else {
                this.coraline$doorway(room);
            }
            if (room.vault()) {
                this.coraline$furnishVault(room);
            }
        }

        this.coraline$mirrorFrame(reflectionAxis);
    }

    private void coraline$decorateRoom(Room room) {
        BlockPos offset = room.offset();
        int ceilingY = offset.getY() + ROOM_HEIGHT - 1;
        for (int dx = -ROOM_RADIUS; dx <= ROOM_RADIUS; dx++) {
            for (int dz = -ROOM_RADIUS; dz <= ROOM_RADIUS; dz++) {
                if (this.random.nextFloat() >= COBWEB_CHANCE) {
                    continue;
                }

                BlockPos webOffset = new BlockPos(offset.getX() + dx, ceilingY, offset.getZ() + dz);
                this.pos.set(
                        this.center.getX() + webOffset.getX() * this.signX,
                        this.center.getY() + webOffset.getY(),
                        this.center.getZ() + webOffset.getZ() * this.signZ);
                if (this.level.isEmptyBlock(this.pos) && this.level.getBlockState(this.pos.above()).isSolid()) {
                    this.coraline$set(webOffset, COBWEB, false);
                }
            }
        }
    }

    private void coraline$shell(Room room) {
        BlockPos offset = room.offset();
        for (int dx = -ROOM_RADIUS - WALL_LAYER; dx <= ROOM_RADIUS + WALL_LAYER; dx++) {
            for (int dy = -WALL_LAYER; dy < ROOM_HEIGHT + WALL_LAYER; dy++) {
                for (int dz = -ROOM_RADIUS - WALL_LAYER; dz <= ROOM_RADIUS + WALL_LAYER; dz++) {
                    this.coraline$set(offset.offset(dx, dy, dz), this.coraline$brick(), true);
                }
            }
        }
    }

    private void coraline$doorway(Room room) {
        BlockPos offset = room.offset();
        Direction back = room.parentDirection().getOpposite();
        Direction side = room.parentDirection().getClockWise();
        for (int depth = ROOM_RADIUS + 1; depth <= ROOM_RADIUS + 2; depth++) {
            for (int lateral = -DOOR_HALF_WIDTH; lateral <= DOOR_HALF_WIDTH; lateral++) {
                for (int dy = 0; dy < DOOR_HEIGHT; dy++) {
                    BlockPos target = offset.relative(back, depth).relative(side, lateral).above(dy);
                    this.coraline$set(target, Blocks.CAVE_AIR.defaultBlockState(), false);
                }
            }
        }
    }

    private void coraline$ladders(Room room) {
        BlockPos offset = room.offset();
        int lowerY = offset.getY() - (room.parentDirection() == Direction.UP ? LEVEL_PITCH : 0);
        for (int cornerX = -ROOM_RADIUS; cornerX <= ROOM_RADIUS; cornerX += ROOM_RADIUS * 2) {
            for (int cornerZ = -ROOM_RADIUS; cornerZ <= ROOM_RADIUS; cornerZ += ROOM_RADIUS * 2) {
                BlockState ladder = Blocks.LADDER.defaultBlockState()
                        .setValue(LadderBlock.FACING, cornerX > 0 ? Direction.WEST : Direction.EAST);
                for (int dy = 0; dy < LEVEL_PITCH; dy++) {
                    BlockPos rung = new BlockPos(offset.getX() + cornerX, lowerY + dy, offset.getZ() + cornerZ);
                    this.coraline$set(rung.offset(Integer.signum(cornerX), 0, 0), this.coraline$brick(), false);
                    this.coraline$set(rung, ladder, false);
                }
            }
        }
    }

    private void coraline$furnishVault(Room room) {
        BlockPos offset = room.offset();
        for (int chestAttempt = 0; chestAttempt < 2; chestAttempt++) {
            for (int candidateAttempt = 0; candidateAttempt < 3; candidateAttempt++) {
                int x = this.random.nextInt(ROOM_RADIUS * 2 + 1) - ROOM_RADIUS;
                int z = this.random.nextInt(ROOM_RADIUS * 2 + 1) - ROOM_RADIUS;
                BlockPos chestOffset = offset.offset(x, 0, z);
                this.pos.set(
                        this.center.getX() + chestOffset.getX() * this.signX,
                        this.center.getY() + chestOffset.getY(),
                        this.center.getZ() + chestOffset.getZ() * this.signZ);
                if (!this.level.isEmptyBlock(this.pos) || !this.level.getBlockState(this.pos.below()).isSolid()) {
                    continue;
                }

                Direction wallSide = null;
                int solidNeighbors = 0;
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    if (this.level.getBlockState(this.pos.relative(direction)).isSolid()) {
                        wallSide = direction;
                        solidNeighbors++;
                    }
                }
                if (solidNeighbors == 1) {
                    this.coraline$chest(chestOffset, wallSide.getOpposite());
                    break;
                }
            }
        }

        this.pos.set(
                this.center.getX() + offset.getX() * this.signX,
                this.center.getY() + offset.getY(),
                this.center.getZ() + offset.getZ() * this.signZ);
        if (this.level.isEmptyBlock(this.pos) && this.level.getBlockState(this.pos.below()).isSolid()) {
            this.coraline$set(offset, Blocks.SPAWNER.defaultBlockState(), false);
            if (this.level.getBlockEntity(this.pos) instanceof SpawnerBlockEntity spawner) {
                spawner.setEntityId(DungeonHooks.getRandomDungeonMob(this.random), this.random);
            }
        }
    }

    private void coraline$chest(BlockPos offset, Direction facing) {
        this.pos.set(
                this.center.getX() + offset.getX() * this.signX,
                this.center.getY() + offset.getY(),
                this.center.getZ() + offset.getZ() * this.signZ);
        Direction localFacing = facing;
        if ((this.signX < 0 && facing.getAxis() == Direction.Axis.X)
                || (this.signZ < 0 && facing.getAxis() == Direction.Axis.Z)) {
            localFacing = facing.getOpposite();
        }
        this.coraline$set(offset, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, localFacing), false);
        if (this.level.getBlockEntity(this.pos) instanceof RandomizableContainerBlockEntity) {
            RandomizableContainerBlockEntity.setLootTable(this.level, this.random, this.pos.immutable(), ROOM_LOOT);
        }
    }

    private void coraline$mirrorFrame(Direction.Axis reflectionAxis) {
        Direction.Axis portalAxis = reflectionAxis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        BlockState portal = CoralineBlocks.MIRROR.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, portalAxis);

        for (int lateral = -POST_OFFSET; lateral <= POST_OFFSET; lateral++) {
            int dx = reflectionAxis == Direction.Axis.X ? 0 : lateral;
            int dz = reflectionAxis == Direction.Axis.X ? lateral : 0;
            this.coraline$set(new BlockPos(dx, -1, dz), this.accentBrick, false);
        }

        for (int lateral = -POST_OFFSET; lateral <= POST_OFFSET; lateral++) {
            int dx = reflectionAxis == Direction.Axis.X ? 0 : lateral;
            int dz = reflectionAxis == Direction.Axis.X ? lateral : 0;
            for (int dy = 0; dy <= PORTAL_HEIGHT; dy++) {
                boolean frame = Math.abs(lateral) > PORTAL_HALF_WIDTH || dy == PORTAL_HEIGHT;
                BlockState state = frame ? this.accentBrick : portal;
                this.coraline$set(new BlockPos(dx, dy, dz), state, false);
            }
        }
    }

    private BlockState coraline$brick() {
        return this.random.nextFloat() < MOSSY_CHANCE
                ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                : Blocks.COBBLESTONE.defaultBlockState();
    }

    private void coraline$set(BlockPos offset, BlockState state, boolean erodible) {
        this.pos.set(
                this.center.getX() + offset.getX() * this.signX,
                this.center.getY() + offset.getY(),
                this.center.getZ() + offset.getZ() * this.signZ);
        BlockState existing = this.level.getBlockState(this.pos);
        if (erodible && existing.isAir()) {
            return;
        }
        if (existing.hasBlockEntity() || existing.getDestroySpeed(this.level, this.pos) < 0.0F) {
            return;
        }
        BlockState oriented = state
                .mirror(this.signX < 0 ? Mirror.FRONT_BACK : Mirror.NONE)
                .mirror(this.signZ < 0 ? Mirror.LEFT_RIGHT : Mirror.NONE);
        this.level.setBlock(this.pos, oriented, PLACE_FLAGS);
    }

    private record Room(BlockPos offset, Direction parentDirection, boolean vault) {}
}
