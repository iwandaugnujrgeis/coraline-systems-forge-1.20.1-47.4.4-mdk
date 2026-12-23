package net.zharok01.coralinesystems.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.zharok01.coralinesystems.registry.CoralineParticles;
import javax.annotation.Nullable;
import org.jetbrains.annotations.NotNull;

public class PixieTorchBlock extends TorchBlock implements SimpleWaterloggedBlock {

	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	public PixieTorchBlock(Properties properties) {
		super(properties, ParticleTypes.FLAME);
		this.registerDefaultState(this.defaultBlockState().setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(WATERLOGGED);
	}

	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
		return this.defaultBlockState().setValue(WATERLOGGED, fluidState.getType() == Fluids.WATER);
	}

	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
	                              LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		if (state.getValue(WATERLOGGED)) {
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
	}

	@Override
	public FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	public void animateTick(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull RandomSource random) {
		coraline$spawnPixieParticle(level, random, pos.getX() + 0.5D, pos.getY() + 0.7D, pos.getZ() + 0.5D);
	}

	static void coraline$spawnPixieParticle(@NotNull Level level, @NotNull RandomSource random, double x, double y, double z) {
		if (random.nextFloat() >= 0.35F) {
			return;
		}

		level.addParticle(
				CoralineParticles.PIXIE_TORCH.get(),
				x + (random.nextDouble() - 0.5D) * 0.16D,
				y + (random.nextDouble() - 0.5D) * 0.12D,
				z + (random.nextDouble() - 0.5D) * 0.16D,
				(random.nextDouble() - 0.5D) * 0.24D,
				0.25D + random.nextDouble() * 0.2D,
				(random.nextDouble() - 0.5D) * 0.24D
		);
	}
}
