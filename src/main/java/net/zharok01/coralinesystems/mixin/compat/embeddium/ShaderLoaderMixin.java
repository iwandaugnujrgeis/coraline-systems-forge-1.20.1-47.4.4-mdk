package net.zharok01.coralinesystems.mixin.compat.embeddium;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "me.jellysquid.mods.sodium.client.gl.shader.ShaderLoader", remap = false)
public abstract class ShaderLoaderMixin {

    @Unique
    private static final String FADE_BLOCK = """
            layout(std140) uniform CoralineChunkFadeBlock {
                vec4 u_CoralineSectionFade[256];
            };
            """;

    @Unique
    private static final String FADE_VARYINGS = """
            flat out float v_CoralineFade;
            out float v_CoralineDistance;
            """;

    @Unique
    private static final String FADE_FRAGMENT_INPUTS = """
            flat in float v_CoralineFade;
            in float v_CoralineDistance;
            uniform float u_CoralineFadeStart;
            uniform float u_CoralineFadeEnd;
            uniform float u_CoralineFadeEnabled;
            """;

    @Unique
    private static final String DISTANT_TEXTURE_SAMPLE_FUNCTION = """
            vec4 coralineSample(sampler2D sourceTexture, vec2 uv, float mipBias) {
                vec2 textureDimensions = vec2(textureSize(sourceTexture, 0));
                vec2 uvDx = dFdx(uv);
                vec2 uvDy = dFdy(uv);
                float texelFootprint = max(length(uvDx * textureDimensions), length(uvDy * textureDimensions));
                if (texelFootprint > 1.0) {
                    ivec2 texel = ivec2(floor(uv * textureDimensions));
                    ivec2 maxTexel = ivec2(textureDimensions) - ivec2(1);
                    return texelFetch(sourceTexture, clamp(texel, ivec2(0), maxTexel), 0);
                }
                float mipScale = exp2(mipBias);
                return textureGrad(sourceTexture, uv, uvDx * mipScale, uvDy * mipScale);
            }
            """;

    @Unique
    private static final String FADE_FRAGMENT_CODE = """
                float coralineFade = v_CoralineFade;
                if (u_CoralineFadeEnabled > 0.5 && v_CoralineDistance >= u_CoralineFadeStart) {
                    coralineFade = min(coralineFade, 1.0 - smoothstep(u_CoralineFadeStart, u_CoralineFadeEnd, v_CoralineDistance));
                }
                if (coralineFade < 1.0) {
                    vec2 coralinePixel = floor(gl_FragCoord.xy);
                    float coralineThreshold = fract(52.9829189 * fract(dot(coralinePixel, vec2(0.06711056, 0.00583715))));
                    if (coralineFade < coralineThreshold) {
                        discard;
                    }
                }
            """;

    @Inject(method = "getShaderSource", at = @At("RETURN"), cancellable = true, remap = false)
    private static void coraline$injectSectionFade(ResourceLocation name, CallbackInfoReturnable<String> cir) {
        if (!name.getNamespace().equals("sodium")) {
            return;
        }

        String path = name.getPath();
        String source = cir.getReturnValue();
        if (path.equals("blocks/block_layer_opaque.vsh")) {
            String varyingAnchor = "out vec4 v_Color;";
            String uniformAnchor = "uniform vec3 u_RegionOffset;";
            String positionAnchor = "vec3 position = _vert_position + translation;";
            if (!source.contains(varyingAnchor) || !source.contains(uniformAnchor) || !source.contains(positionAnchor)) {
                throw new IllegalStateException("Unexpected Embeddium chunk vertex shader source; cannot add the section fade.");
            }

            source = source.replace(varyingAnchor, varyingAnchor + "\n" + FADE_VARYINGS);
            source = source.replace(uniformAnchor, uniformAnchor + "\n" + FADE_BLOCK);
            source = source.replace(positionAnchor, positionAnchor
                    + "\n    v_CoralineFade = u_CoralineSectionFade[_draw_id].w;"
                    + "\n    v_CoralineDistance = max(length(position.xz), abs(position.y));");
            cir.setReturnValue(source);
        } else if (path.equals("blocks/block_layer_opaque.fsh")) {
            String outputAnchor = "out vec4 fragColor;";
            String mainAnchor = "void main() {";
            String textureSampleAnchor = "texture(u_BlockTex, v_TexCoord, v_MaterialMipBias)";
            if (!source.contains(outputAnchor) || !source.contains(mainAnchor) || !source.contains(textureSampleAnchor)) {
                throw new IllegalStateException("Unexpected Embeddium chunk fragment shader source; cannot add section fade or distant texture sampling.");
            }

            source = source.replace(outputAnchor, FADE_FRAGMENT_INPUTS + "\n" + outputAnchor);
            source = source.replace(mainAnchor, DISTANT_TEXTURE_SAMPLE_FUNCTION + "\n" + mainAnchor);
            source = source.replace(textureSampleAnchor, "coralineSample(u_BlockTex, v_TexCoord, v_MaterialMipBias)");
            source = source.replace(mainAnchor, mainAnchor + "\n" + FADE_FRAGMENT_CODE);
            cir.setReturnValue(source);
        }
    }
}
