package net.zharok01.coralinesystems.worldgen.feature;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import javax.annotation.Nonnull;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.common.DungeonHooks;
import org.slf4j.Logger;

public class MonsterRoomSurface extends Feature<NoneFeatureConfiguration> {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockState AIR = Blocks.CAVE_AIR.defaultBlockState();

    public MonsterRoomSurface(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(@Nonnull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos roomCenter = context.origin();
        Predicate<BlockState> replaceable = Feature.isReplaceable(BlockTags.FEATURES_CANNOT_REPLACE);

        int sizeX = random.nextInt(2) + 2;
        int minX = -sizeX - 1;
        int maxX = sizeX + 1;
        int sizeZ = random.nextInt(2) + 2;
        int minZ = -sizeZ - 1;
        int maxZ = sizeZ + 1;

        for (int dx = minX; dx <= maxX; dx++) {
            for (int dy = 3; dy >= -1; dy--) {
                for (int dz = minZ; dz <= maxZ; dz++) {
                    BlockPos pos = roomCenter.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    boolean boundary = dx == minX || dx == maxX || dz == minZ || dz == maxZ || dy == -1;
                    if (!boundary) {
                        if (!state.isAir() && !state.is(Blocks.CHEST) && !state.is(Blocks.SPAWNER)) {
                            this.safeSetBlock(level, pos, AIR, replaceable);
                        }
                    } else if (state.isSolid() && !state.is(Blocks.CHEST)) {
                        BlockState wall = dy == -1 && random.nextInt(4) != 0
                                ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                                : Blocks.COBBLESTONE.defaultBlockState();
                        this.safeSetBlock(level, pos, wall, replaceable);
                    }
                }
            }
        }

        for (int attempt = 0; attempt < 6; attempt++) {
            int x = roomCenter.getX() + random.nextInt(sizeX * 2 + 1) - sizeX;
            int y = roomCenter.getY();
            int z = roomCenter.getZ() + random.nextInt(sizeZ * 2 + 1) - sizeZ;
            BlockPos chestPos = new BlockPos(x, y, z);
            if (chestPos.equals(roomCenter)
                    || !level.isEmptyBlock(chestPos)
                    || !level.getBlockState(chestPos.below()).isSolid()) {
                continue;
            }

            int solidNeighbors = 0;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(chestPos.relative(direction)).isSolid()) {
                    solidNeighbors++;
                }
            }
            if (solidNeighbors == 1) {
                this.safeSetBlock(
                        level,
                        chestPos,
                        StructurePiece.reorient(level, chestPos, Blocks.CHEST.defaultBlockState()),
                        replaceable
                );
                if (level.getBlockEntity(chestPos) instanceof RandomizableContainerBlockEntity) {
                    RandomizableContainerBlockEntity.setLootTable(level, random, chestPos, BuiltInLootTables.SIMPLE_DUNGEON);
                    break;
                }
            }
        }

        if (level.isEmptyBlock(roomCenter) && level.getBlockState(roomCenter.below()).isSolid()) {
            this.safeSetBlock(level, roomCenter, Blocks.SPAWNER.defaultBlockState(), replaceable);
            BlockEntity blockEntity = level.getBlockEntity(roomCenter);
            if (blockEntity instanceof SpawnerBlockEntity spawner) {
                EntityType<?> entityType = DungeonHooks.getRandomDungeonMob(random);
                spawner.setEntityId(entityType, random);
            } else {
                LOGGER.error("Failed to fetch mob spawner entity at ({}, {}, {})", roomCenter.getX(), roomCenter.getY(), roomCenter.getZ());
            }
        }

        return true;
    }
}
