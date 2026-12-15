package net.zharok01.coralinesystems.client.render;

import net.caffeinemc.mods.sodium.api.util.ColorMixer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.WeakHashMap;

@OnlyIn(Dist.CLIENT)
public final class EntityLightSmoothing {

    private static final long LIGHT_TRANSITION_NANOS = 250_000_000L;
    private static final Map<Entity, LightTransitionState> LIGHT_TRANSITIONS = new WeakHashMap<>();

    private EntityLightSmoothing() {
    }

    public static int smooth(Entity entity, int packedLight) {
        long now = System.nanoTime();
        int blockLightCoordinate = packedLight & 0xFF;
        int skyLightCoordinate = packedLight >>> 16 & 0xFF;
        LightTransitionState transition = LIGHT_TRANSITIONS.get(entity);
        if (transition == null) {
            LIGHT_TRANSITIONS.put(entity, new LightTransitionState(blockLightCoordinate, skyLightCoordinate, now));
            return packedLight;
        }

        if (transition.targetBlockLight != blockLightCoordinate || transition.targetSkyLight != skyLightCoordinate) {
            int currentColor = interpolate(transition, now);
            transition.startBlockLight = currentColor >>> 16 & 0xFF;
            transition.startSkyLight = currentColor >>> 8 & 0xFF;
            transition.targetBlockLight = blockLightCoordinate;
            transition.targetSkyLight = skyLightCoordinate;
            transition.startNanos = now;
        } else if (now - transition.startNanos >= LIGHT_TRANSITION_NANOS) {
            return packedLight;
        }

        int interpolatedLight = interpolate(transition, now);
        int interpolatedBlockLightCoordinate = interpolatedLight >>> 16 & 0xFF;
        int interpolatedSkyLightCoordinate = interpolatedLight >>> 8 & 0xFF;
        return interpolatedBlockLightCoordinate | interpolatedSkyLightCoordinate << 16;
    }

    private static int interpolate(LightTransitionState transition, long now) {
        float progress = Math.min((now - transition.startNanos) / (float) LIGHT_TRANSITION_NANOS, 1.0F);
        float easedProgress = progress * progress * (3.0F - 2.0F * progress);
        int startLight = transition.startBlockLight << 16 | transition.startSkyLight << 8;
        int targetLight = transition.targetBlockLight << 16 | transition.targetSkyLight << 8;
        return ColorMixer.mix(startLight, targetLight, 1.0F - easedProgress);
    }

    private static final class LightTransitionState {
        private int startBlockLight;
        private int startSkyLight;
        private int targetBlockLight;
        private int targetSkyLight;
        private long startNanos;

        private LightTransitionState(int blockLight, int skyLight, long now) {
            this.startBlockLight = blockLight;
            this.startSkyLight = skyLight;
            this.targetBlockLight = blockLight;
            this.targetSkyLight = skyLight;
            this.startNanos = now;
        }
    }
}
