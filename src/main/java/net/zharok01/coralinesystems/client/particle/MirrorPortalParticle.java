package net.zharok01.coralinesystems.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

@OnlyIn(Dist.CLIENT)
public class MirrorPortalParticle extends TextureSheetParticle {

    private final double startX;
    private final double startY;
    private final double startZ;

    private MirrorPortalParticle(ClientLevel level, double x, double y, double z,
                                 double xSpeed, double ySpeed, double zSpeed) {
        super(level, x, y, z);
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.startX = x;
        this.startY = y;
        this.startZ = z;
        this.quadSize = 0.1F * (this.random.nextFloat() * 0.2F + 0.5F);
        float brightness = this.random.nextFloat() * 0.18F + 0.82F;
        this.rCol = 0.68F * brightness;
        this.gCol = 0.91F * brightness;
        this.bCol = 0.94F * brightness;
        this.lifetime = this.random.nextInt(10) + 40;
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public float getQuadSize(float partialTick) {
        float lifeFraction = ((float) this.age + partialTick) / (float) this.lifetime;
        float fade = 1.0F - lifeFraction;
        fade = 1.0F - fade * fade;
        return this.quadSize * fade;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }

        float lifeFraction = (float) this.age / (float) this.lifetime;
        float travel = -lifeFraction + lifeFraction * lifeFraction * 2.0F;
        float remaining = 1.0F - travel;
        this.x = this.startX + this.xd * remaining;
        this.y = this.startY + this.yd * remaining + 1.0F - lifeFraction;
        this.z = this.startZ + this.zd * remaining;
        this.setPos(this.x, this.y, this.z);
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
            MirrorPortalParticle particle = new MirrorPortalParticle(level, x, y, z, xSpeed, ySpeed, zSpeed);
            particle.pickSprite(this.sprites);
            return particle;
        }
    }
}
