package net.zharok01.coralinesystems.mixin.entity.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.zharok01.coralinesystems.util.interfaces.PigTntDuck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class PigTntRendererMixin {
    @Inject(
            method = "scale(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;F)V",
            at = @At("TAIL")
    )
    private void coraline$scalePrimedPig(LivingEntity livingEntity, PoseStack poseStack, float partialTickTime, CallbackInfo ci) {
        if (!(livingEntity instanceof PigTntDuck pigTnt) || !pigTnt.coraline$isTntPrimed()) return;

        float swelling = ((float) pigTnt.coraline$getTntFuse() + partialTickTime) / (PigTntDuck.TNT_FUSE_TICKS - 2.0F);
        float pulse = 1.0F + Mth.sin(swelling * 100.0F) * swelling * 0.01F;
        swelling = Mth.clamp(swelling, 0.0F, 1.0F);
        swelling *= swelling;
        swelling *= swelling;
        float horizontalScale = (1.0F + swelling * 0.4F) * pulse;
        float verticalScale = (1.0F + swelling * 0.1F) / pulse;
        poseStack.scale(horizontalScale, verticalScale, horizontalScale);
    }

    @Inject(
            method = "getWhiteOverlayProgress(Lnet/minecraft/world/entity/LivingEntity;F)F",
            at = @At("HEAD"),
            cancellable = true
    )
    private void coraline$flashPrimedPig(LivingEntity livingEntity, float partialTicks, CallbackInfoReturnable<Float> cir) {
        if (!(livingEntity instanceof PigTntDuck pigTnt) || !pigTnt.coraline$isTntPrimed()) return;

        float swelling = ((float) pigTnt.coraline$getTntFuse() + partialTicks) / (PigTntDuck.TNT_FUSE_TICKS - 2.0F);
        cir.setReturnValue((int) (swelling * 10.0F) % 2 == 0 ? 0.0F : Mth.clamp(swelling, 0.5F, 1.0F));
    }
}
