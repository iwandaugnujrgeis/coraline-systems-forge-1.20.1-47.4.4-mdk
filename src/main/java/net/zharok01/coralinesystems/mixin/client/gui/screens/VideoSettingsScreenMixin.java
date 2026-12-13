package net.zharok01.coralinesystems.mixin.client.gui.screens;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.zharok01.coralinesystems.client.settings.FadeEffectsSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;

@Mixin(VideoSettingsScreen.class)
public abstract class VideoSettingsScreenMixin {

    @Inject(
            method = "options(Lnet/minecraft/client/Options;)[Lnet/minecraft/client/OptionInstance;",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void coraline$addFadeEffectsOption(
            Options options,
            CallbackInfoReturnable<OptionInstance<?>[]> callbackInfo
    ) {
        OptionInstance<?>[] optionsWithFadeEffects = Arrays.copyOf(
                callbackInfo.getReturnValue(),
                callbackInfo.getReturnValue().length + 1
        );
        optionsWithFadeEffects[optionsWithFadeEffects.length - 1] = FadeEffectsSettings.INSTANCE;
        callbackInfo.setReturnValue(optionsWithFadeEffects);
    }
}
