package net.zharok01.coralinesystems.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.Camera;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.particles.ParticleOptions;
import net.zharok01.coralinesystems.client.entity.render.EntityFadeClientState;
import net.zharok01.coralinesystems.client.weather.FogWeatherClientState;
import net.zharok01.coralinesystems.client.weather.SunshowerClientState;
import net.zharok01.coralinesystems.registry.CoralineParticles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nonnull;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

    @ModifyArg(
            method = "levelEvent",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "FIELD",
                            target = "Lnet/minecraft/core/particles/ParticleTypes;FLAME:Lnet/minecraft/core/particles/SimpleParticleType;"
                    )
            ),
            index = 0
    )
    private ParticleOptions coraline$useColoredSpawnBurstFlame(ParticleOptions particleOptions) {
        return CoralineParticles.SPAWNER_FLAME.get();
    }

    @Inject(
            method = "renderLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endLastBatch()V",
                    ordinal = 0
            )
    )
    private void coraline$renderFadingRemovedEntities(
            @Nonnull PoseStack poseStack,
            float partialTick,
            long finishNanoTime,
            boolean renderBlockOutline,
            Camera camera,
            GameRenderer gameRenderer,
            LightTexture lightTexture,
            Matrix4f projectionMatrix,
            CallbackInfo callbackInfo
    ) {
        EntityFadeClientState.coraline$renderRemovedEntities(poseStack, camera);
    }

    @Inject(method = "setLevel", at = @At("TAIL"))
    private void coraline$clearEntityFadesOnLevelChange(ClientLevel level, CallbackInfo callbackInfo) {
        EntityFadeClientState.coraline$clear();
    }

    @Redirect(
            method = "renderSky",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F")
    )
    private float coraline$softenCelestialRainFade(ClientLevel level, float partialTick) {
        float softenedRain = SunshowerClientState.softenRainLevel(level.getRainLevel(partialTick), partialTick);
        return FogWeatherClientState.addFogLevel(softenedRain, partialTick);
    }
}