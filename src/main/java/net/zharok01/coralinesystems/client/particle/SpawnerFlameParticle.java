package net.zharok01.coralinesystems.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FlameParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

@OnlyIn(Dist.CLIENT)
public class SpawnerFlameParticle {

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SimpleParticleType> {

        private final FlameParticle.Provider flameProvider;

        public Provider(@Nonnull SpriteSet sprites) {
            this.flameProvider = new FlameParticle.Provider(sprites);
        }

        @Override
        @Nullable
        public Particle createParticle(@Nonnull SimpleParticleType type, @Nonnull ClientLevel level,
                                      double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            Particle particle = this.flameProvider.createParticle(type, level, x, y, z, xSpeed, ySpeed, zSpeed);
            particle.setColor(0xCD / 255.0F, 0xE3 / 255.0F, 0x0B / 255.0F);
            return particle;
        }
    }
}
