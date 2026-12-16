package net.zharok01.coralinesystems.mixin.compat.embeddium;

import me.jellysquid.mods.sodium.client.gl.shader.uniform.GlUniformFloat;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ChunkShaderInterface;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ChunkShaderOptions;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ShaderBindingContext;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkShaderInterface.class, remap = false)
public abstract class ChunkShaderInterfaceMixin {

    @Unique
    private GlUniformFloat coraline$mipmapEnabled;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void coraline$bindMipmapUniform(ShaderBindingContext context, ChunkShaderOptions options, CallbackInfo ci) {
        coraline$mipmapEnabled = context.bindUniform("u_CoralineMipmapEnabled", GlUniformFloat::new);
    }

    @Inject(method = "setupState", at = @At("TAIL"), remap = false)
    private void coraline$updateMipmapUniform(CallbackInfo ci) {
        coraline$mipmapEnabled.setFloat(Minecraft.getInstance().options.mipmapLevels().get() > 0 ? 1.0F : 0.0F);
    }
}
