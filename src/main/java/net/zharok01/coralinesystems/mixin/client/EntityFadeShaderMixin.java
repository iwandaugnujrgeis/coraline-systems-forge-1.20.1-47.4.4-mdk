package net.zharok01.coralinesystems.mixin.client;

import com.mojang.blaze3d.shaders.Program;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mixin(Program.class)
public class EntityFadeShaderMixin {

    private static final Pattern DISTANT_TEXTURE_SAMPLE = Pattern.compile("texture\\(\\s*Sampler0\\s*,\\s*");

    private static final String FADE_FRAGMENT_CODE = """
                if (vertexColor.a < 1.0) {
                    vec2 coralinePixel = floor(gl_FragCoord.xy);
                    float coralineThreshold = fract(52.9829189 * fract(dot(coralinePixel, vec2(0.06711056, 0.00583715))));
                    if (vertexColor.a < coralineThreshold) {
                        discard;
                    }
                }
            """;

    private static final String DISTANT_TEXTURE_SAMPLE_FUNCTION = """
            vec4 coralineSample(sampler2D sourceTexture, vec2 uv) {
                vec2 textureDimensions = vec2(textureSize(sourceTexture, 0));
                vec2 uvDx = dFdx(uv);
                vec2 uvDy = dFdy(uv);
                float texelFootprint = max(length(uvDx * textureDimensions), length(uvDy * textureDimensions));
                if (texelFootprint > 1.0) {
                    ivec2 texel = ivec2(floor(uv * textureDimensions));
                    ivec2 maxTexel = ivec2(textureDimensions) - ivec2(1);
                    return texelFetch(sourceTexture, clamp(texel, ivec2(0), maxTexel), 0);
                }
                return textureGrad(sourceTexture, uv, uvDx, uvDy);
            }
            """;

    @ModifyArg(
            method = "compileShaderInternal",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/platform/GlStateManager;glShaderSource(ILjava/util/List;)V",
                    remap = false
            ),
            index = 1
    )
    private static List<String> coraline$injectEntityDitherFade(List<String> shaderSource,
                                                                @Local(argsOnly = true) Program.Type type,
                                                                @Local(argsOnly = true, ordinal = 0) String name) {
        if (type != Program.Type.FRAGMENT) {
            return shaderSource;
        }

        String source = String.join("", shaderSource);
        String mainAnchor = "void main() {";
        boolean modified = false;

        if (coraline$usesOpaqueEntityShader(name) && source.contains("in vec4 vertexColor;")) {
            if (!source.contains(mainAnchor)) {
                return shaderSource;
            }

            source = source.replace(mainAnchor, mainAnchor + "\n" + FADE_FRAGMENT_CODE);
            modified = true;
        }

        if (coraline$usesDistantTextureSampling(name) && source.contains("uniform sampler2D Sampler0;")) {
            Matcher matcher = DISTANT_TEXTURE_SAMPLE.matcher(source);
            if (matcher.find()) {
                if (!source.contains(mainAnchor)) {
                    throw new IllegalStateException("Unexpected world fragment shader source for " + name
                            + "; cannot add distant texture sampling.");
                }

                source = matcher.replaceAll("coralineSample(Sampler0, ");
                source = source.replace(mainAnchor, DISTANT_TEXTURE_SAMPLE_FUNCTION + "\n" + mainAnchor);
                modified = true;
            }
        }

        return modified ? List.of(source) : shaderSource;
    }

    private static boolean coraline$usesOpaqueEntityShader(String name) {
        return name.startsWith("rendertype_entity_solid")
                || name.startsWith("rendertype_entity_cutout")
                || name.equals("rendertype_entity_smooth_cutout")
                || name.equals("rendertype_entity_alpha")
                || name.equals("rendertype_entity_decal")
                || name.equals("rendertype_leash")
                || name.equals("rendertype_lightning");
    }

    private static boolean coraline$usesDistantTextureSampling(String name) {
        String shaderPath = name.substring(name.lastIndexOf(':') + 1);
        return shaderPath.equals("particle")
                || (shaderPath.startsWith("rendertype_")
                && !shaderPath.startsWith("rendertype_gui")
                && !shaderPath.startsWith("rendertype_text"));
    }
}
