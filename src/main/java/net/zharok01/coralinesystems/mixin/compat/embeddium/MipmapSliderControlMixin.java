package net.zharok01.coralinesystems.mixin.compat.embeddium;

import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.control.ControlValueFormatter;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import net.minecraft.network.chat.Component;
import org.embeddedt.embeddium.client.gui.options.StandardOptions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SliderControl.class, remap = false)
public abstract class MipmapSliderControlMixin {

    @Shadow
    @Final
    @Mutable
    private int interval;

    @Shadow
    @Final
    @Mutable
    private ControlValueFormatter mode;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void coraline$makeMipmapSliderBinary(
            Option<Integer> option,
            int min,
            int max,
            int interval,
            ControlValueFormatter mode,
            CallbackInfo ci
    ) {
        if (option.getId() != null && option.getId().matches(StandardOptions.Option.MIPMAP_LEVEL)) {
            this.interval = max - min;
            this.mode = value -> Component.translatable(value == 0 ? "options.off" : "options.on");
        }
    }
}
