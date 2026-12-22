package net.zharok01.coralinesystems.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

@OnlyIn(Dist.CLIENT)
public class PixieTorchParticle extends TextureSheetParticle {

	private PixieTorchParticle(ClientLevel level, double x, double y, double z,
	                           double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
		super(level, x, y, z, xSpeed, ySpeed, zSpeed);
		this.xd *= 0.02D;
		this.yd *= 0.02D;
		this.zd *= 0.02D;

		this.quadSize = 0.1F * (this.random.nextFloat() * 0.5F + 0.5F)
				* (this.random.nextFloat() * 0.6F + 0.5F);
		this.lifetime = (int) (20.0D / (this.random.nextDouble() * 0.8D + 0.2D));
		this.friction = 0.99F;
		this.gravity = 0.0F;
		this.hasPhysics = false;
		float[] color = OrbSparkleParticle.coraline$getOrbSparkleColor(this.random);
		this.rCol = color[0];
		this.gCol = color[1];
		this.bCol = color[2];
		this.pickSprite(sprites);
	}

	@Override
	public void tick() {
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;
		this.move(this.xd, this.yd, this.zd);
		this.xd *= 0.99D;
		this.yd *= 0.99D;
		this.zd *= 0.99D;
		if (this.age++ >= this.lifetime) {
			this.remove();
		}
	}

	@Override
	public @NotNull ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_LIT;
	}

	@Override
	protected int getLightColor(float partialTick) {
		int packed = super.getLightColor(partialTick);
		int block = LightTexture.block(packed);
		int sky = LightTexture.sky(packed);
		return LightTexture.pack(Math.max(block, 11), sky);
	}

	@OnlyIn(Dist.CLIENT)
	public static class Provider implements ParticleProvider<SimpleParticleType> {

		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level,
		                               double x, double y, double z,
		                               double xSpeed, double ySpeed, double zSpeed) {
			return new PixieTorchParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
		}
	}
}
