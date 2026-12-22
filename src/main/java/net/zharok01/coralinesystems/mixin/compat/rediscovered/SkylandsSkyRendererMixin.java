package net.zharok01.coralinesystems.mixin.compat.rediscovered;

import com.legacy.rediscovered.client.render.world.SkylandsSkyRenderer;
import com.legacy.rediscovered.registry.RediscoveredDimensions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SkylandsSkyRenderer.class, remap = false)
public abstract class SkylandsSkyRendererMixin {

    @Inject(method = "getOverworldBias(FF)F", at = @At("HEAD"), cancellable = true, remap = false)
    private static void coraline$disableSkylandsOverworldBias(
            float cameraY,
            float minBuildHeight,
            CallbackInfoReturnable<Float> cir
    ) {
        if (coraline$isSkylands()) {
            cir.setReturnValue(0.0F);
        }
    }

    @Inject(method = "modifyVoidDarkness()Ljava/lang/Float;", at = @At("HEAD"), cancellable = true, remap = false)
    private void coraline$preserveSkylandsVoidBrightness(CallbackInfoReturnable<Float> cir) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != null && coraline$isSkylands(level)) {
            float cameraDepth = (float) minecraft.gameRenderer.getMainCamera().getPosition().y
                    - (float) level.getMinBuildHeight();
            cir.setReturnValue(1.0F / cameraDepth);
        }
    }

    @Unique
    private static boolean coraline$isSkylands() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && coraline$isSkylands(level);
    }

    @Unique
    private static boolean coraline$isSkylands(ClientLevel level) {
        return level.dimensionType().effectsLocation().equals(RediscoveredDimensions.skylandsKey().location());
    }
}
