package net.zharok01.coralinesystems.mixin.client;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.zharok01.coralinesystems.client.entity.render.EntityFadeClientState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import com.llamalad7.mixinextras.sugar.Local;

import javax.annotation.Nonnull;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {

    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private MultiBufferSource coraline$fadeEntityBuffers(@Nonnull MultiBufferSource buffers,
                                                         @Local(argsOnly = true) @Nonnull Entity entity) {
        return EntityFadeClientState.coraline$wrapBuffers(entity, buffers);
    }
}
