package net.zharok01.coralinesystems.mixin.client;

import com.mojang.blaze3d.shaders.Shader;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(ShaderInstance.class)
public abstract class MipmapShaderUniformMixin {

    @Shadow
    @Final
    private List<Uniform> uniforms;

    @Shadow
    @Final
    private List<Integer> uniformLocations;

    @Shadow
    @Final
    private Map<String, Uniform> uniformMap;

    @Shadow
    @Final
    private int programId;

    @Shadow
    public abstract Uniform getUniform(String name);

    @Unique
    private Uniform coraline$mipmapUniform;

    @Inject(
            method = "<init>(Lnet/minecraft/server/packs/resources/ResourceProvider;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/VertexFormat;)V",
            at = @At("TAIL")
    )
    private void coraline$registerMipmapUniform(
            ResourceProvider resourceProvider,
            ResourceLocation shaderLocation,
            VertexFormat vertexFormat,
            CallbackInfo ci
    ) {
        coraline$mipmapUniform = getUniform("u_CoralineMipmapEnabled");
        if (coraline$mipmapUniform == null) {
            int uniformLocation = Uniform.glGetUniformLocation(programId, "u_CoralineMipmapEnabled");
            if (uniformLocation >= 0) {
                coraline$mipmapUniform = new Uniform(
                        "u_CoralineMipmapEnabled",
                        Uniform.UT_FLOAT1,
                        1,
                        (Shader)(Object)this
                );
                coraline$mipmapUniform.setLocation(uniformLocation);
                uniforms.add(coraline$mipmapUniform);
                uniformLocations.add(uniformLocation);
                uniformMap.put("u_CoralineMipmapEnabled", coraline$mipmapUniform);
            }
        }
    }

    @Inject(method = "apply", at = @At("HEAD"))
    private void coraline$updateMipmapUniform(CallbackInfo ci) {
        if (coraline$mipmapUniform != null) {
            coraline$mipmapUniform.set(Minecraft.getInstance().options.mipmapLevels().get() > 0 ? 1.0F : 0.0F);
        }
    }
}
