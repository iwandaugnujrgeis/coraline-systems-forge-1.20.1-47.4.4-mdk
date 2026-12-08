package net.zharok01.coralinesystems.client.particle;

import net.minecraft.client.particle.Particle;

public final class ParticleFadeClientState {

    private ParticleFadeClientState() {
    }

    // ASSUMPTION: Fading during the final 20% keeps short-lived particles visible when they first appear.
    public static float coraline$getFadeAlpha(Particle particle, float partialTick) {
        ParticleFadeAccess access = (ParticleFadeAccess) particle;
        int lifetime = access.coraline$getLifetime();
        int fadeDuration = Math.max(1, lifetime / 5);
        int fadeStart = lifetime - fadeDuration;
        float fadeProgress = (access.coraline$getAge() + partialTick - fadeStart) / fadeDuration;
        return 1.0F - Math.max(0.0F, Math.min(1.0F, fadeProgress));
    }
}
