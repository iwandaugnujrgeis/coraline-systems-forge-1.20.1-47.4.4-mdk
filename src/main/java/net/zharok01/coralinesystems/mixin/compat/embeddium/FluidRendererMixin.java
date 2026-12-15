package net.zharok01.coralinesystems.mixin.compat.embeddium;

import com.llamalad7.mixinextras.sugar.Local;
import me.jellysquid.mods.sodium.client.model.light.LightMode;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.FluidRenderer;

@Mixin(value = FluidRenderer.class, remap = false)
public abstract class FluidRendererMixin {

    @ModifyArg(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lme/jellysquid/mods/sodium/client/model/light/LightPipelineProvider;getLighter(Lme/jellysquid/mods/sodium/client/model/light/LightMode;)Lme/jellysquid/mods/sodium/client/model/light/LightPipeline;",
                    remap = false
            ),
            index = 0,
            remap = false
    )
    @SuppressWarnings("null")
    private LightMode coraline$enableSmoothWaterLighting(
            LightMode lightMode,
            @Local(argsOnly = true) FluidState fluidState
    ) {
        return fluidState.is(FluidTags.WATER) ? LightMode.SMOOTH : lightMode;
    }
}
