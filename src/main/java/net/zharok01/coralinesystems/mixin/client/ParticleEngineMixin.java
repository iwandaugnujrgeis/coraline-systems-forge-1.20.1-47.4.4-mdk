package net.zharok01.coralinesystems.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.zharok01.coralinesystems.client.entity.render.monster.AlphaBufferSource;
import net.zharok01.coralinesystems.client.particle.ParticleFadeClientState;
import net.zharok01.coralinesystems.registry.CoralineParticles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nonnull;

@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {

    @Unique
    private boolean coraline$particleFadeBlendEnabled;

    @Shadow
    protected ClientLevel level;

    @Shadow
    public abstract Particle createParticle(ParticleOptions particleData, double x, double y, double z,
                                            double xSpeed, double ySpeed, double zSpeed);

    @Inject(
            method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void coraline$replaceVanillaWaterBubbles(ParticleOptions particleData, double x, double y, double z,
                                                     double xSpeed, double ySpeed, double zSpeed,
                                                     CallbackInfoReturnable<Particle> callback) {
        if (!coraline$isVanillaWaterBubble(particleData)) {
            return;
        }

        if (coraline$isMagmaBubbleColumnAt(x, y, z)) {
            callback.setReturnValue(this.createParticle(CoralineParticles.MAGMA_WATER_MOTE.get(), x, y, z,
                    xSpeed, ySpeed, zSpeed));
        } else {
            callback.setReturnValue(null);
        }
    }

    @Unique
    private boolean coraline$isVanillaWaterBubble(ParticleOptions particleData) {
        return particleData.getType() == ParticleTypes.BUBBLE
                || particleData.getType() == ParticleTypes.BUBBLE_COLUMN_UP
                || particleData.getType() == ParticleTypes.BUBBLE_POP
                || particleData.getType() == ParticleTypes.CURRENT_DOWN;
    }

    @Unique
    private boolean coraline$isMagmaBubbleColumnAt(double x, double y, double z) {
        BlockPos particlePos = BlockPos.containing(x, y, z);
        return coraline$isMagmaBubbleColumn(particlePos)
                || coraline$isMagmaBubbleColumn(particlePos.below());
    }

    @Unique
    private boolean coraline$isMagmaBubbleColumn(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        return state.is(Blocks.BUBBLE_COLUMN) && state.getValue(BubbleColumnBlock.DRAG_DOWN);
    }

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
