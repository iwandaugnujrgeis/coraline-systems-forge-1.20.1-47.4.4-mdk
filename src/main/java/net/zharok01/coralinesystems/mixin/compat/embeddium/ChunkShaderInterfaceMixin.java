package net.zharok01.coralinesystems.mixin.compat.embeddium;

import me.jellysquid.mods.sodium.client.gl.shader.uniform.GlUniformFloat;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ChunkShaderInterface;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ChunkShaderOptions;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ShaderBindingContext;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = ChunkShaderInterface.class, remap = false)
public abstract class ChunkShaderInterfaceMixin {

    // ASSUMPTION: A 24-block band gives the view-distance edge a gradual but brief transition.
    private static final float FADE_DISTANCE_BLOCKS = 24.0F;

    @Unique
    private GlUniformFloat coraline$fadeStart;

    @Unique
    private GlUniformFloat coraline$fadeEnd;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void coraline$bindFadeUniforms(ShaderBindingContext context, ChunkShaderOptions options, CallbackInfo ci) {
        coraline$fadeStart = context.bindUniform("u_CoralineFadeStart", GlUniformFloat::new);
        coraline$fadeEnd = context.bindUniform("u_CoralineFadeEnd", GlUniformFloat::new);
        context.bindUniformBlock("CoralineChunkFadeBlock", 7);
    }

    @Inject(method = "setupState", at = @At("TAIL"), remap = false)
    private void coraline$setFadeRange(CallbackInfo ci) {
        float fadeEnd = Minecraft.getInstance().options.renderDistance().get() * 16.0F;
        coraline$fadeStart.setFloat(Math.max(0.0F, fadeEnd - FADE_DISTANCE_BLOCKS));
        coraline$fadeEnd.setFloat(fadeEnd);
    }
}
