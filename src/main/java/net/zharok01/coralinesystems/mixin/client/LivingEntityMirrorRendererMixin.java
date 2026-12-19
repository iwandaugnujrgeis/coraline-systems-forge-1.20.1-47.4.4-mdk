package net.zharok01.coralinesystems.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.zharok01.coralinesystems.registry.CoralineEffects;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityMirrorRendererMixin {

    @Inject(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;scale(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;F)V",
                    shift = At.Shift.BEFORE
            )
    )
    private void coraline$mirrorModel(
            LivingEntity livingEntity,
            float entityYaw,
            float partialTicks,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            CallbackInfo callbackInfo) {
        if (livingEntity.hasEffect(CoralineEffects.MIRRORED.get())) {
            poseStack.mulPoseMatrix(new Matrix4f().scaling(-1.0F, 1.0F, 1.0F));
        }
    }

    @Inject(
            method = "getRenderType(Lnet/minecraft/world/entity/LivingEntity;ZZZ)Lnet/minecraft/client/renderer/RenderType;",
            at = @At("RETURN"),
            cancellable = true
    )
    @SuppressWarnings("unchecked")
    private void coraline$disableCullingForMirroredModel(
            LivingEntity livingEntity,
            boolean bodyVisible,
            boolean translucent,
            boolean glowing,
            CallbackInfoReturnable<RenderType> callbackInfo) {
        if (!livingEntity.hasEffect(CoralineEffects.MIRRORED.get()) || !bodyVisible) {
            return;
        }
        ResourceLocation texture = ((EntityRenderer<LivingEntity>) (Object) this).getTextureLocation(livingEntity);
        RenderType renderType = translucent
                ? RenderType.entityTranslucent(texture)
                : RenderType.entityCutoutNoCull(texture);
        callbackInfo.setReturnValue(renderType);
    }
}
