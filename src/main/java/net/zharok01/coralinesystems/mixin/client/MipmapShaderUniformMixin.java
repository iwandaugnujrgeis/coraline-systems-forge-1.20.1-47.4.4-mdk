package net.zharok01.coralinesystems.mixin.client;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderInstance.class)
public abstract class MipmapShaderUniformMixin {

    @Shadow
    public abstract Uniform getUniform(String name);

    @Unique
    private Uniform coraline$mipmapUniform;

    @Inject(
            method = "<init>(Lnet/minecraft/server/packs/resources/ResourceProvider;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/VertexFormat;)V",
            at = @At("TAIL")
    )
    private void coraline$cacheMipmapUniform(
            ResourceProvider resourceProvider,
            ResourceLocation shaderLocation,
            VertexFormat vertexFormat,
            CallbackInfo ci
    ) {
        coraline$mipmapUniform = getUniform("u_CoralineMipmapEnabled");
    }

    @Inject(method = "apply", at = @At("HEAD"))
    private void coraline$updateMipmapUniform(CallbackInfo ci) {
        if (coraline$mipmapUniform != null) {
            coraline$mipmapUniform.set(Minecraft.getInstance().options.mipmapLevels().get() > 0 ? 1.0F : 0.0F);
        }
    }
}
