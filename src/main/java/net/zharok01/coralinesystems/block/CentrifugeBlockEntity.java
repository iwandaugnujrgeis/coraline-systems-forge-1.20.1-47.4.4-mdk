package net.zharok01.coralinesystems.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.zharok01.coralinesystems.event.CentrifugeEvent;
import net.zharok01.coralinesystems.item.OrbItem;
import net.zharok01.coralinesystems.registry.CoralineBlockEntities;
import net.zharok01.coralinesystems.registry.CoralineTriggers;
import net.zharok01.coralinesystems.event.time.TimeAccelerationManager;
import org.jetbrains.annotations.NotNull;

public class CentrifugeBlockEntity extends BlockEntity {

    public CentrifugeBlockEntity(BlockPos pos, BlockState state) {
        super(CoralineBlockEntities.CENTRIFUGE.get(), pos, state);
    }

    public static void registerDispenserBehavior(net.minecraft.world.item.Item orbItem) {
        DispenserBlock.registerBehavior(orbItem, new OptionalDispenseItemBehavior() {
            @Override
            protected @NotNull ItemStack execute(@NotNull BlockSource source, @NotNull ItemStack stack) {
                ServerLevel level = source.getLevel();
                Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
                BlockPos targetPos = source.getPos().relative(facing);

                if (level.getBlockEntity(targetPos) instanceof CentrifugeBlockEntity centrifuge) {
                    boolean started = centrifuge.attemptStartFromDispenser();
                    if (started) {
                        this.setSuccess(true);
                        stack.shrink(1);
                        return stack;
                    }
                }

                this.setSuccess(false);
                return super.execute(source, stack);
            }
        });
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CentrifugeBlockEntity be) {
        if (!state.getValue(CentrifugeBlock.ACTIVATED)) {
            return;
        }

        if (!level.isClientSide() && level.getGameTime() % 80L == 0L) {
            level.playSound(null, pos,
                    SoundEvents.BEACON_AMBIENT,
                    SoundSource.BLOCKS, 1.0f, 1.0f);
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    public boolean tryActivate(Player player, InteractionHand hand) {
        if (level == null || level.isClientSide()) return false;

        ItemStack heldStack = player.getItemInHand(hand);
        if (!(heldStack.getItem() instanceof OrbItem)) return false;

        if (!canAcceptOrb()) return false;

        boolean started = attemptStart();
        if (!started) return false;

        if (!player.getAbilities().instabuild) {
            heldStack.shrink(1);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            CoralineTriggers.CENTRIFUGE_ORB_INSERT.trigger(serverPlayer);
        }

        return true;
    }

    boolean attemptStartFromDispenser() {
        if (level == null || level.isClientSide()) return false;
        if (!canAcceptOrb()) return false;
        return attemptStart();
    }

    private boolean canAcceptOrb() {
        TimeAccelerationManager manager = CentrifugeEvent.getManager();
        return manager == null || !manager.isActive(level.dimension(), worldPosition);
    }

    private boolean attemptStart() {
        if (level == null || level.isClientSide()) return false;

        if (level.dimension() == Level.NETHER) {
            ((ServerLevel) level).sendParticles(
                    ParticleTypes.SMOKE,
                    worldPosition.getX() + 0.5,
                    worldPosition.getY() + 1.0,
                    worldPosition.getZ() + 0.5,
                    7, 0.3, 0.3, 0.3, 0.02);
            level.playSound(null, worldPosition,
                    SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.BLOCKS, 1.0f, 1.0f);
            return false;
        }

        TimeAccelerationManager manager = CentrifugeEvent.getManager();
        if (manager == null) return false;

        boolean started = manager.startSession((ServerLevel) level, worldPosition);
        if (!started) return false;
        level.playSound(null, worldPosition,
                SoundEvents.BEACON_ACTIVATE,
                SoundSource.BLOCKS, 1.0f, 1.0f);

        ((ServerLevel) level).sendParticles(
                ParticleTypes.FLASH,
                worldPosition.getX() + 0.5,
                worldPosition.getY() + 1.0,
                worldPosition.getZ() + 0.5,
                1, 0.0, 0.0, 0.0, 0.0);
        return true;
    }
}