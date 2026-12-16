package net.zharok01.coralinesystems.mixin.compat.embeddium;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import me.jellysquid.mods.sodium.client.gl.shader.ShaderLoader;

@Mixin(value = ShaderLoader.class, remap = false)
public abstract class ShaderLoaderMixin {

    @Unique
    private static final String DISTANT_TEXTURE_SAMPLE_FUNCTION = """
            uniform float u_CoralineMipmapEnabled;

            vec4 coralineSample(sampler2D sourceTexture, vec2 uv, float mipBias) {
                vec2 textureDimensions = vec2(textureSize(sourceTexture, 0));
                vec2 uvDx = dFdx(uv);
                vec2 uvDy = dFdy(uv);
                float texelFootprint = max(length(uvDx * textureDimensions), length(uvDy * textureDimensions));
                if (u_CoralineMipmapEnabled < 0.5 && texelFootprint > 1.0) {
                    ivec2 texel = ivec2(floor(uv * textureDimensions));
                    ivec2 maxTexel = ivec2(textureDimensions) - ivec2(1);
                    return texelFetch(sourceTexture, clamp(texel, ivec2(0), maxTexel), 0);
                }
                float mipScale = exp2(mipBias);
                return textureGrad(sourceTexture, uv, uvDx * mipScale, uvDy * mipScale);
            }
            """;

    @Inject(method = "getShaderSource", at = @At("RETURN"), cancellable = true, remap = false)
    private static void coraline$injectDistantTextureSampling(ResourceLocation name, CallbackInfoReturnable<String> cir) {
        if (!name.getNamespace().equals("sodium")) {
            return;
        }

        String path = name.getPath();
        String source = cir.getReturnValue();
        if (path.equals("blocks/block_layer_opaque.fsh")) {
            String mainAnchor = "void main() {";
            String textureSampleAnchor = "texture(u_BlockTex, v_TexCoord, v_MaterialMipBias)";
            if (!source.contains(mainAnchor) || !source.contains(textureSampleAnchor)) {
                throw new IllegalStateException("Unexpected Embeddium chunk fragment shader source; cannot add distant texture sampling.");
            }

            source = source.replace(mainAnchor, DISTANT_TEXTURE_SAMPLE_FUNCTION + "\n" + mainAnchor);
            source = source.replace(textureSampleAnchor, "coralineSample(u_BlockTex, v_TexCoord, v_MaterialMipBias)");
            cir.setReturnValue(source);
        }
    }
}
