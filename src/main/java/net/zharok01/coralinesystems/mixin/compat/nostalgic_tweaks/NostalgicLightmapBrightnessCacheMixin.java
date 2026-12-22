package net.zharok01.coralinesystems.mixin.compat.nostalgic_tweaks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import net.zharok01.coralinesystems.compat.nostalgic_tweaks.NostalgicTweaksLightmapBrightnessCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "mod.adrenix.nostalgic.helper.candy.light.LightTextureHelper", remap = false)
public abstract class NostalgicLightmapBrightnessCacheMixin {

    @Inject(
            method = "setGrayscaleTexture(Lcom/mojang/blaze3d/platform/NativeImage;FF)V",
            at = @At("HEAD"),
            remap = false
    )
    private static void coraline$beginBrightnessCache(
            NativeImage lightPixels,
            float darknessEffect,
            float partialTick,
            CallbackInfo callback
    ) {
        NostalgicTweaksLightmapBrightnessCache.coraline$beginUpdate();
    }

    @WrapOperation(
            method = "setGrayscaleTexture(Lcom/mojang/blaze3d/platform/NativeImage;FF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lmod/adrenix/nostalgic/helper/candy/light/LightTextureHelper;getLightmapBrightness(IZ)F",
                    remap = false
            ),
            remap = false
    )
    private static float coraline$cacheBrightness(
            int lightLevel,
            boolean skyLight,
            Operation<Float> original
    ) {
        return NostalgicTweaksLightmapBrightnessCache.coraline$getBrightness(
                lightLevel,
                skyLight,
                original
        );
    }
}
