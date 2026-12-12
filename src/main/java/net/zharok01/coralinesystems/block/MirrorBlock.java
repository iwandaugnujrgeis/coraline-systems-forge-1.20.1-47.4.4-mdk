package net.zharok01.coralinesystems.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.zharok01.coralinesystems.registry.CoralineEffects;
import net.zharok01.coralinesystems.registry.CoralineParticles;
import net.zharok01.coralinesystems.registry.CoralineSounds;
import net.zharok01.coralinesystems.worldgen.feature.MirrorDungeon;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

@SuppressWarnings("deprecation")
public class MirrorBlock extends Block implements LiquidBlockContainer {

    private static final VoxelShape X_AXIS_AABB = Block.box(0.0D, 0.0D, 6.0D, 16.0D, 16.0D, 10.0D);
    private static final VoxelShape Z_AXIS_AABB = Block.box(6.0D, 0.0D, 0.0D, 10.0D, 16.0D, 16.0D);
    private static final int CHARGE_TICKS = 40;
    private static final int PORTAL_COOLDOWN_TICKS = 60;
    private static final String TAG_CHARGE = "coraline_mirror_charge";
    private static final String TAG_LAST_CONTACT = "coraline_mirror_contact";

    public MirrorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(NetherPortalBlock.AXIS, Direction.Axis.X));
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return state.getValue(NetherPortalBlock.AXIS) == Direction.Axis.Z ? Z_AXIS_AABB : X_AXIS_AABB;
    }

    @Override
    public @NotNull VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public void entityInside(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Entity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player) || !player.canChangeDimensions()) {
            return;
        }
        if (player.isOnPortalCooldown()) {
            return;
        }

        long gameTime = level.getGameTime();
        var persistentData = player.getPersistentData();
        boolean hasLastContact = persistentData.contains(TAG_LAST_CONTACT);
        long lastContact = persistentData.getLong(TAG_LAST_CONTACT);
        if (hasLastContact && gameTime == lastContact) {
            return;
        }

        int charge = hasLastContact && gameTime - lastContact > 0 && gameTime - lastContact <= 2
                ? persistentData.getInt(TAG_CHARGE) + 1
                : 1;
        persistentData.putLong(TAG_LAST_CONTACT, gameTime);
        persistentData.putInt(TAG_CHARGE, charge);
        if (charge < CHARGE_TICKS && !player.isCreative()) {
            return;
        }

        persistentData.putInt(TAG_CHARGE, 0);
        player.setPortalCooldown(PORTAL_COOLDOWN_TICKS);

        BlockPos mirrorBase = pos;
        while (level.getBlockState(mirrorBase.below()).is(this)) {
            mirrorBase = mirrorBase.below();
        }
        if (!level.getBlockState(mirrorBase.west()).is(this)) {
            mirrorBase = mirrorBase.east();
        } else if (!level.getBlockState(mirrorBase.east()).is(this)) {
            mirrorBase = mirrorBase.west();
        }

        BlockPos reflectedMirror = MirrorDungeon.coraline$reflect(mirrorBase);
        if (!level.getBlockState(reflectedMirror).is(this)) {
            MirrorDungeon.build(serverLevel, reflectedMirror);
        }

        // ASSUMPTION: mirror pairs reflect across the vertical plane x = 0 and preserve Z.
        player.teleportTo(serverLevel, -player.getX(), player.getY(), player.getZ(),
                Set.of(), -player.getYRot(), player.getXRot());
        if (player.hasEffect(CoralineEffects.MIRRORED.get())) {
            player.removeEffect(CoralineEffects.MIRRORED.get());
        } else {
            player.addEffect(new MobEffectInstance(CoralineEffects.MIRRORED.get(),
                    MobEffectInstance.INFINITE_DURATION, 0, false, false, true));
        }
        level.playSound(null, player.blockPosition(), CoralineSounds.TELEPORT_SUCCESS.get(),
                SoundSource.BLOCKS, 1.0F, 1.6F);
    }

    @Override
    public void animateTick(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, RandomSource random) {
        if (random.nextInt(100) == 0) {
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    CoralineSounds.STATIC_PORTAL_AMBIENT.get(), SoundSource.BLOCKS, 0.4F,
                    1.4F + random.nextFloat() * 0.3F, false);
        }
        if (random.nextInt(4) == 0) {
            level.addParticle(CoralineParticles.STAR_SPARKLE.get(),
                    pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(), 0.0D, 0.0D, 0.0D);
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
        builder.add(NetherPortalBlock.AXIS);
    }
}
