package net.zharok01.coralinesystems.client.particle;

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
