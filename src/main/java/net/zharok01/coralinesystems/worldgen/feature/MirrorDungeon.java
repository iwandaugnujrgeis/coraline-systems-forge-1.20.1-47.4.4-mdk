package net.zharok01.coralinesystems.worldgen.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.zharok01.coralinesystems.registry.CoralineBlocks;

public final class MirrorDungeon {

    private static final String[] PLAN = {
            "###########",
            "#.........#",
            "#.###.###.#",
            "#.#.....#.#",
            "#.#.#.#.#.#",
            "#.........#",
            "#.#.#.#.#.#",
            "#.#.....#.#",
            "#.###.###.#",
            "#.........#",
            "###########"
    };

    private static final int CELL_PITCH = 4;
    public static final int RADIUS = 10;
    public static final int SLAB_THICKNESS = 2;
    public static final int OPEN_HEIGHT = 4;

    private static final int PORTAL_HALF_WIDTH = 1;
    private static final int PORTAL_HEIGHT = 3;
    private static final int POST_OFFSET = 2;
    private static final int LANTERN_OFFSET = 8;
    private static final float MOSSY_CHANCE = 0.2F;
    private static final float CRACKED_CHANCE = 0.15F;
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private MirrorDungeon() {
    }

    public static BlockPos coraline$reflect(BlockPos pos) {
        return new BlockPos(-1 - pos.getX(), pos.getY(), pos.getZ());
    }

    public static void build(WorldGenLevel level, BlockPos mirrorPos) {
        boolean reflected = mirrorPos.getX() < 0;
        BlockPos canonical = reflected ? coraline$reflect(mirrorPos) : mirrorPos;
        RandomSource random = RandomSource.create(level.getSeed() ^ canonical.asLong());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState portal = CoralineBlocks.MIRROR.get().defaultBlockState()
                .setValue(NetherPortalBlock.AXIS, Direction.Axis.X);
        BlockState lantern = Blocks.SOUL_LANTERN.defaultBlockState()
                .setValue(BlockStateProperties.HANGING, true);

        for (int localX = 0; localX <= RADIUS * 2; localX++) {
            for (int localZ = 0; localZ <= RADIUS * 2; localZ++) {
                int offsetX = localX - RADIUS;
                int offsetZ = localZ - RADIUS;
                boolean wall = PLAN[coraline$planIndex(localZ)].charAt(coraline$planIndex(localX)) == '#';

                for (int offsetY = -SLAB_THICKNESS; offsetY < OPEN_HEIGHT + SLAB_THICKNESS; offsetY++) {
                    float roll = random.nextFloat();
                    boolean open = offsetY >= 0 && offsetY < OPEN_HEIGHT;
                    BlockState state = roll < MOSSY_CHANCE ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                            : roll < MOSSY_CHANCE + CRACKED_CHANCE ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                            : Blocks.STONE_BRICKS.defaultBlockState();

                    if (open && !wall) {
                        state = Blocks.CAVE_AIR.defaultBlockState();
                        if (offsetZ == 0 && Math.abs(offsetX) <= PORTAL_HALF_WIDTH) {
                            state = offsetY < PORTAL_HEIGHT ? portal : Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
                        } else if (offsetZ == 0 && Math.abs(offsetX) == POST_OFFSET) {
                            state = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
                        } else if (offsetY == OPEN_HEIGHT - 1
                                && Math.abs(offsetX) == LANTERN_OFFSET && Math.abs(offsetZ) == LANTERN_OFFSET) {
                            state = lantern;
                        }
                    }

                    pos.set(mirrorPos.getX() + (reflected ? -offsetX : offsetX),
                            mirrorPos.getY() + offsetY, mirrorPos.getZ() + offsetZ);
                    BlockState existing = level.getBlockState(pos);
                    if (!existing.hasBlockEntity() && existing.getDestroySpeed(level, pos) >= 0.0F) {
                        level.setBlock(pos, state, PLACE_FLAGS);
                    }
                }
            }
        }
    }

    private static int coraline$planIndex(int local) {
        return local % CELL_PITCH == 0 ? local / CELL_PITCH * 2 : local / CELL_PITCH * 2 + 1;
    }
}
