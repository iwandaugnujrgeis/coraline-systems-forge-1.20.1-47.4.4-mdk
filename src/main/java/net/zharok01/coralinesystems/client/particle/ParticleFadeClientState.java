package net.zharok01.coralinesystems.client.particle;

import net.minecraft.client.particle.Particle;
import net.zharok01.coralinesystems.mixin.accessor.ParticleFadeAccess;

public final class ParticleFadeClientState {

    private ParticleFadeClientState() {
    }

    public static float coraline$getFadeAlpha(Particle particle, float partialTick) {
        ParticleFadeAccess access = (ParticleFadeAccess) particle;
        int lifetime = access.coraline$getLifetime();
        int fadeDuration = Math.max(1, lifetime / 5);
        int fadeStart = lifetime - fadeDuration;
        float fadeProgress = (access.coraline$getAge() + partialTick - fadeStart) / fadeDuration;
        return 1.0F - Math.max(0.0F, Math.min(1.0F, fadeProgress));
    }
}
