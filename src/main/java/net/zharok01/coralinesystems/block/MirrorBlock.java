package net.zharok01.coralinesystems.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.zharok01.coralinesystems.entity.projectile.ThrownDimensionalShard;
import net.zharok01.coralinesystems.event.static_portal.MirrorPortalManager;
import net.zharok01.coralinesystems.registry.CoralineBlocks;
import net.zharok01.coralinesystems.registry.CoralineEffects;
import net.zharok01.coralinesystems.registry.CoralineItems;
import net.zharok01.coralinesystems.registry.CoralineParticles;
import net.zharok01.coralinesystems.registry.CoralineSounds;
import net.zharok01.coralinesystems.registry.CoralineStats;
import net.zharok01.coralinesystems.registry.CoralineTriggers;
import net.zharok01.coralinesystems.worldgen.feature.MirrorDungeon;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

@SuppressWarnings("deprecation")
public class MirrorBlock extends Block implements LiquidBlockContainer {

    private static final VoxelShape X_AXIS_AABB = Block.box(0.0D, 0.0D, 6.0D, 16.0D, 16.0D, 10.0D);
    private static final VoxelShape Z_AXIS_AABB = Block.box(6.0D, 0.0D, 0.0D, 10.0D, 16.0D, 16.0D);
    public static final int PORTAL_TICKS_REQUIRED = 100;
    public static final int PORTAL_COOLDOWN_TICKS = 60;
    private static final int MIRRORED_EFFECT_DURATION_TICKS = 20 * 60;

    public MirrorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.Z ? Z_AXIS_AABB : X_AXIS_AABB;
    }

    @Override
    public @NotNull VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public void entityInside(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Entity entity) {
        if (!level.isClientSide() && coraline$corruptWithShard(level, pos, state, entity)) {
            return;
        }
        if (entity instanceof Player player) {
            if (player.canChangeDimensions()) {
                MirrorPortalManager.setInPortal(player, pos.immutable(), state.getValue(BlockStateProperties.HORIZONTAL_AXIS));
            }
        } else if (level instanceof ServerLevel serverLevel && entity.canChangeDimensions()) {
            if (entity.isOnPortalCooldown()) {
                entity.setPortalCooldown(PORTAL_COOLDOWN_TICKS);
            } else if (coraline$teleportToReflection(
                    entity, serverLevel, pos.immutable(), state.getValue(BlockStateProperties.HORIZONTAL_AXIS))) {
                entity.setPortalCooldown(PORTAL_COOLDOWN_TICKS);
            }
        }
    }

    private static boolean coraline$corruptWithShard(Level level, BlockPos pos, BlockState state, Entity entity) {
        Entity owner;
        if (entity instanceof ItemEntity itemEntity && itemEntity.getItem().is(CoralineItems.DIMENSIONAL_SHARD.get())) {
            owner = itemEntity.getOwner();
        } else if (entity instanceof ThrownDimensionalShard thrownShard) {
            owner = thrownShard.getOwner();
        } else {
            return false;
        }

        if (owner instanceof ServerPlayer player) {
            CoralineTriggers.CORRUPT_PORTAL.trigger(player);
            player.awardStat(CoralineStats.PORTALS_CORRUPTED.get());
        }

        level.playSound(null, pos, CoralineSounds.STATIC_PORTAL_OPEN.get(), SoundSource.BLOCKS, 2.0F, 0.2F);
        entity.discard();

        Set<BlockPos> portalBlocks = new HashSet<>();
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(pos.immutable());
        while (!queue.isEmpty()) {
            BlockPos current = queue.remove();
            if (!visited.add(current) || !level.getBlockState(current).is(CoralineBlocks.MIRROR.get())) {
                continue;
            }
            portalBlocks.add(current);
            queue.add(current.above());
            queue.add(current.below());
            queue.add(current.north());
            queue.add(current.south());
            queue.add(current.east());
            queue.add(current.west());
        }

        BlockState staticPortal = CoralineBlocks.STATIC_PORTAL_BLOCK.get()
                .defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, state.getValue(BlockStateProperties.HORIZONTAL_AXIS));
        for (BlockPos portalPos : portalBlocks) {
            level.setBlock(portalPos, staticPortal, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        return true;
    }

    public static boolean coraline$teleportToReflection(Entity entity, ServerLevel level, BlockPos contactPos, Direction.Axis portalAxis) {
        Direction.Axis reflectionAxis = portalAxis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        BlockPos mirrorBase = contactPos;
        while (level.getBlockState(mirrorBase.below()).is(CoralineBlocks.MIRROR.get())) {
            mirrorBase = mirrorBase.below();
        }

        Direction negative = reflectionAxis == Direction.Axis.X ? Direction.WEST : Direction.NORTH;
        Direction positive = reflectionAxis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        while (level.getBlockState(mirrorBase.relative(negative)).is(CoralineBlocks.MIRROR.get())) {
            mirrorBase = mirrorBase.relative(negative);
        }
        int width = 0;
        while (level.getBlockState(mirrorBase.relative(positive, width)).is(CoralineBlocks.MIRROR.get())) {
            width++;
        }
        mirrorBase = mirrorBase.relative(positive, width / 2);

        BlockPos reflectedMirror = MirrorDungeon.coraline$reflect(mirrorBase, reflectionAxis);
        if (!level.getBlockState(reflectedMirror).is(CoralineBlocks.MIRROR.get())) {
            MirrorDungeon.build(level, reflectedMirror, reflectionAxis);
        }

        double destinationX = reflectionAxis == Direction.Axis.X ? -entity.getX() : entity.getX();
        double destinationZ = reflectionAxis == Direction.Axis.Z ? -entity.getZ() : entity.getZ();
        float destinationYaw = reflectionAxis == Direction.Axis.X
                ? -entity.getYRot()
                : 180.0F - entity.getYRot();
        if (!entity.teleportTo(level, destinationX, entity.getY(), destinationZ,
                Set.<RelativeMovement>of(), destinationYaw, entity.getXRot())) {
            return false;
        }
        if (reflectionAxis == Direction.Axis.X) {
            entity.setDeltaMovement(-entity.getDeltaMovement().x, entity.getDeltaMovement().y, entity.getDeltaMovement().z);
        } else {
            entity.setDeltaMovement(entity.getDeltaMovement().x, entity.getDeltaMovement().y, -entity.getDeltaMovement().z);
        }
        entity.setYBodyRot(destinationYaw);
        entity.hurtMarked = true;

        if (entity instanceof LivingEntity livingEntity) {
            livingEntity.addEffect(new MobEffectInstance(CoralineEffects.MIRRORED.get(),
                    MIRRORED_EFFECT_DURATION_TICKS, 0, false, false, true));
        }
        level.playSound(null, entity.blockPosition(), CoralineSounds.TELEPORT_SUCCESS.get(),
                SoundSource.BLOCKS, 1.0F, 1.6F);
        return true;
    }

    @Override
    public void animateTick(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, RandomSource random) {
        if (random.nextInt(100) == 0) {
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    CoralineSounds.MIRROR_PORTAL_AMBIENT.get(), SoundSource.BLOCKS, 0.4F,
                    1.4F + random.nextFloat() * 0.3F, false);
        }
        for (int particleIndex = 0; particleIndex < 4; particleIndex++) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + random.nextDouble();
            double z = pos.getZ() + random.nextDouble();
            double xSpeed = (random.nextFloat() - 0.5D) * 0.5D;
            double ySpeed = (random.nextFloat() - 0.5D) * 0.5D;
            double zSpeed = (random.nextFloat() - 0.5D) * 0.5D;
            int direction = random.nextInt(2) * 2 - 1;
            if (!level.getBlockState(pos.west()).is(this) && !level.getBlockState(pos.east()).is(this)) {
                x = pos.getX() + 0.5D + 0.25D * direction;
                xSpeed = random.nextFloat() * 2.0D * direction;
            } else {
                z = pos.getZ() + 0.5D + 0.25D * direction;
                zSpeed = random.nextFloat() * 2.0D * direction;
            }
            level.addParticle(CoralineParticles.MIRROR_PORTAL.get(), x, y, z, xSpeed, ySpeed, zSpeed);
        }
    }

    @Override
    public boolean canPlaceLiquid(@NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(@NotNull LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull FluidState fluidState) {
        return false;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_AXIS);
    }
}
