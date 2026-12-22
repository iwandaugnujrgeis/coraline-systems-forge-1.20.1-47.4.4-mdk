package net.zharok01.coralinesystems.compat.nostalgic_tweaks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

public final class NostalgicTweaksLightmapBrightnessCache {

    private static final boolean[][] COMPUTED = new boolean[2][16];
    private static final float[][] VALUES = new float[2][16];

    private NostalgicTweaksLightmapBrightnessCache() {
    }

    public static void coraline$beginUpdate() {
        for (int lightType = 0; lightType < COMPUTED.length; lightType++) {
            for (int lightLevel = 0; lightLevel < COMPUTED[lightType].length; lightLevel++) {
                COMPUTED[lightType][lightLevel] = false;
            }
        }
    }

    public static float coraline$getBrightness(
            int lightLevel,
            boolean skyLight,
            Operation<Float> original
    ) {
        if (lightLevel < 0 || lightLevel > 15) {
            return original.call(lightLevel, skyLight);
        }

        int lightType = skyLight ? 1 : 0;
        if (!COMPUTED[lightType][lightLevel]) {
            VALUES[lightType][lightLevel] = original.call(lightLevel, skyLight);
            COMPUTED[lightType][lightLevel] = true;
        }

        return VALUES[lightType][lightLevel];
    }
}
