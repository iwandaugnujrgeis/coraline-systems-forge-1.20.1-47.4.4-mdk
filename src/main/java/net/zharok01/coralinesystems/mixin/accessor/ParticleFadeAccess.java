package net.zharok01.coralinesystems.mixin.accessor;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Particle.class)
public interface ParticleFadeAccess {

    @Accessor("age")
    int coraline$getAge();

    @Accessor("lifetime")
    int coraline$getLifetime();
}
