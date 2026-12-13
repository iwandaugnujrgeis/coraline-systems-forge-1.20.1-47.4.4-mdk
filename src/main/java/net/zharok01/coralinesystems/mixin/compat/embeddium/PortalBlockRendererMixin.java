package net.zharok01.coralinesystems.mixin.compat.embeddium;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.jellysquid.mods.sodium.client.model.light.LightMode;
import net.minecraft.world.level.block.state.BlockState;
import net.zharok01.coralinesystems.registry.CoralineBlocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class PortalBlockRendererMixin {

    @ModifyReturnValue(method = "getLightingMode", at = @At("RETURN"), remap = false)
    @SuppressWarnings("null")
    private LightMode coraline$enableSmoothPortalLighting(
            LightMode lightingMode,
            @Local(argsOnly = true) BlockState state
    ) {
        if (state.is(CoralineBlocks.MIRROR.get()) || state.is(CoralineBlocks.STATIC_PORTAL_BLOCK.get())) {
            return LightMode.SMOOTH;
        }
        return lightingMode;
    }
}
