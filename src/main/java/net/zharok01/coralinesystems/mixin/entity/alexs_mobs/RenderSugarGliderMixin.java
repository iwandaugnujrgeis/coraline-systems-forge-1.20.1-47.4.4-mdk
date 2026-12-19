package net.zharok01.coralinesystems.mixin.entity.alexs_mobs;

import com.github.alexthe666.alexsmobs.client.render.RenderSugarGlider;
import com.github.alexthe666.alexsmobs.entity.EntitySugarGlider;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.zharok01.coralinesystems.entity.alexs_mobs.SugarGliderAttachmentSmoothing;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = RenderSugarGlider.class, remap = false)
public abstract class RenderSugarGliderMixin {

    @SuppressWarnings("UnresolvedMixinReference")
    @Redirect(
            method = "setupRotations(Lcom/github/alexthe666/alexsmobs/entity/EntitySugarGlider;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/math/Axis;m_252977_(F)Lorg/joml/Quaternionf;",
                    ordinal = 0
            )
    )
    private Quaternionf coraline$smoothAttachmentYaw(
            Axis axis,
            float degrees,
            EntitySugarGlider entity,
            PoseStack poseStack,
            float ageInTicks,
            float rotationYaw,
            float partialTicks
    ) {
        SugarGliderAttachmentSmoothing attachmentSmoothing = (SugarGliderAttachmentSmoothing) entity;
        Direction previousFacing = attachmentSmoothing.coraline$getPreviousAttachmentFacing();
        float previousYawWeight = previousFacing.getAxis() == Direction.Axis.Y ? 1.0F : 0.0F;
        float currentYawWeight = entity.getAttachmentFacing().getAxis() == Direction.Axis.Y ? 1.0F : 0.0F;
        float transitionProgress = coraline$smoothstep(
                attachmentSmoothing.coraline$getAttachmentTransitionProgress(partialTicks)
        );

        float localRotationYaw = rotationYaw;
        if (entity.isFullyFrozen()) {
            localRotationYaw += (float) (Math.cos((double) entity.tickCount * 3.25D) * Math.PI * 0.4D);
        }

        float yawWeight = Mth.lerp(transitionProgress, previousYawWeight, currentYawWeight);
        return axis.rotationDegrees(180.0F - yawWeight * localRotationYaw);
    }

    @SuppressWarnings("UnresolvedMixinReference")
    @Redirect(
            method = "setupRotations(Lcom/github/alexthe666/alexsmobs/entity/EntitySugarGlider;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/joml/Quaternionf;mul(F)Lorg/joml/Quaternionf;"
            )
    )
    private Quaternionf coraline$smoothAttachmentRotation(
            Quaternionf currentRotation,
            float transitionProgress,
            EntitySugarGlider entity,
            PoseStack poseStack,
            float ageInTicks,
            float rotationYaw,
            float partialTicks
    ) {
        SugarGliderAttachmentSmoothing attachmentSmoothing = (SugarGliderAttachmentSmoothing) entity;
        Direction previousFacing = attachmentSmoothing.coraline$getPreviousAttachmentFacing();
        if (previousFacing.getAxis() == Direction.Axis.Y) {
            previousFacing = Direction.UP;
        }

        return previousFacing.getRotation().slerp(
                currentRotation,
                coraline$smoothstep(
                        attachmentSmoothing.coraline$getAttachmentTransitionProgress(partialTicks)
                )
        );
    }

    @SuppressWarnings("UnresolvedMixinReference")
    @Redirect(
            method = "setupRotations(Lcom/github/alexthe666/alexsmobs/entity/EntitySugarGlider;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/math/Axis;m_252977_(F)Lorg/joml/Quaternionf;",
                    ordinal = 1
            )
    )
    private Quaternionf coraline$smoothFirstFloorRoll(
            Axis axis,
            float degrees,
            EntitySugarGlider entity,
            PoseStack poseStack,
            float ageInTicks,
            float rotationYaw,
            float partialTicks
    ) {
        return axis.rotationDegrees(coraline$getFloorLeanDegrees(entity, partialTicks));
    }

    @SuppressWarnings("UnresolvedMixinReference")
    @Redirect(
            method = "setupRotations(Lcom/github/alexthe666/alexsmobs/entity/EntitySugarGlider;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/math/Axis;m_252977_(F)Lorg/joml/Quaternionf;",
                    ordinal = 2
            )
    )
    private Quaternionf coraline$smoothSecondFloorRoll(
            Axis axis,
            float degrees,
            EntitySugarGlider entity,
            PoseStack poseStack,
            float ageInTicks,
            float rotationYaw,
            float partialTicks
    ) {
        return axis.rotationDegrees(coraline$getFloorLeanDegrees(entity, partialTicks));
    }

    @Unique
    private static float coraline$getFloorLeanDegrees(EntitySugarGlider entity, float partialTicks) {
        float progress = coraline$smoothstep(
                ((SugarGliderAttachmentSmoothing) entity).coraline$getAttachmentTransitionProgress(partialTicks)
        );
        float leanDirection = entity.yo <= entity.getY() ? 1.0F : -1.0F;
        return leanDirection * 90.0F * (1.0F - progress);
    }

    @Unique
    private static float coraline$smoothstep(float progress) {
        float clampedProgress = Mth.clamp(progress, 0.0F, 1.0F);
        return clampedProgress * clampedProgress * (3.0F - 2.0F * clampedProgress);
    }
}
