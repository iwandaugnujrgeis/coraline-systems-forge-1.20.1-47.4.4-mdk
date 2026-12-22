package net.zharok01.coralinesystems.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class PixieWallTorchBlock extends WallTorchBlock {

	public PixieWallTorchBlock(Properties properties) {
		super(properties, ParticleTypes.FLAME);
	}

	@Override
	public void animateTick(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull RandomSource random) {
		Direction particleOffset = state.getValue(FACING).getOpposite();
		PixieTorchBlock.coraline$spawnPixieParticle(
				level,
				random,
				pos.getX() + 0.5D + 0.27D * particleOffset.getStepX(),
				pos.getY() + 0.92D,
				pos.getZ() + 0.5D + 0.27D * particleOffset.getStepZ()
		);
	}
}
