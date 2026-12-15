package net.zharok01.coralinesystems.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.zharok01.coralinesystems.client.entity.render.EntityFadeClientState;
import net.zharok01.coralinesystems.client.render.EntityLightSmoothing;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import javax.annotation.Nonnull;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {

    @ModifyReturnValue(method = "getPackedLightCoords", at = @At("RETURN"))
    private <E extends Entity> int coraline$smoothEntityLight(
            int packedLight,
            @Local(argsOnly = true) E entity
    ) {
        return EntityLightSmoothing.smooth(entity, packedLight);
    }

    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private MultiBufferSource coraline$fadeEntityBuffers(
            @Nonnull MultiBufferSource buffers,
            @Local(argsOnly = true) @Nonnull Entity entity
    ) {
        return EntityFadeClientState.coraline$wrapBuffers(entity, buffers);
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
            )
    )
    private <E extends Entity> void coraline$renderEntity(
            EntityRenderer<? super E> renderer,
            E entity,
            float rotationYaw,
            float partialTicks,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight
    ) {
        EntityFadeClientState.coraline$renderEntity(
                renderer,
                entity,
                rotationYaw,
                partialTicks,
                poseStack,
                buffers,
                packedLight
        );
    }
}
