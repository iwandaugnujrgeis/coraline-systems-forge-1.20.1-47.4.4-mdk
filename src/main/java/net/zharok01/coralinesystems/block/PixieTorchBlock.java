package net.zharok01.coralinesystems.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.zharok01.coralinesystems.registry.CoralineParticles;
import org.jetbrains.annotations.NotNull;

public class PixieTorchBlock extends TorchBlock {

	public PixieTorchBlock(Properties properties) {
		super(properties, ParticleTypes.FLAME);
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
