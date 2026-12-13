package net.zharok01.coralinesystems.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.zharok01.coralinesystems.client.entity.render.monster.AlphaBufferSource;
import net.zharok01.coralinesystems.client.particle.ParticleFadeClientState;
import net.zharok01.coralinesystems.client.settings.FadeEffectsSettings;
import net.zharok01.coralinesystems.client.settings.FadeEffectsStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nonnull;

@Mixin(ParticleEngine.class)
public class ParticleEngineMixin {

    @Unique
    private boolean coraline$particleFadeBlendEnabled;

    @ModifyArg(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/particle/Particle;render(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/Camera;F)V"
            ),
            index = 0
    )
    private VertexConsumer coraline$fadeParticleOut(@Nonnull VertexConsumer buffer,
                                                     @Local(name = "particle") Particle particle,
                                                     @Local(argsOnly = true) float partialTick) {
        if (FadeEffectsSettings.INSTANCE.get() == FadeEffectsStatus.OFF) {
            return buffer;
        }

        float alpha = ParticleFadeClientState.coraline$getFadeAlpha(particle, partialTick);
        if (alpha >= 1.0F) {
            return buffer;
        }

        ParticleRenderType renderType = particle.getRenderType();
        if ((renderType == ParticleRenderType.PARTICLE_SHEET_OPAQUE || renderType == ParticleRenderType.PARTICLE_SHEET_LIT)
                && !this.coraline$particleFadeBlendEnabled) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            this.coraline$particleFadeBlendEnabled = true;
        }

        return AlphaBufferSource.coraline$wrapConsumer(buffer, alpha);
    }

    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/particle/ParticleRenderType;end(Lcom/mojang/blaze3d/vertex/Tesselator;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void coraline$restoreOpaqueParticleBlend(PoseStack poseStack, BufferSource buffer, LightTexture lightTexture,
                                                      Camera camera, float partialTick, Frustum frustum, CallbackInfo callbackInfo,
                                                      @Local(name = "particlerendertype") ParticleRenderType renderType) {
        if (this.coraline$particleFadeBlendEnabled
                && (renderType == ParticleRenderType.PARTICLE_SHEET_OPAQUE || renderType == ParticleRenderType.PARTICLE_SHEET_LIT)) {
            RenderSystem.disableBlend();
            this.coraline$particleFadeBlendEnabled = false;
        }
    }
}
