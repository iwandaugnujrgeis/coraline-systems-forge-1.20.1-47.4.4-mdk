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
public class DistantTextureSamplingMixin {

    private static final Pattern DISTANT_TEXTURE_SAMPLE = Pattern.compile("texture\\(\\s*Sampler0\\s*,\\s*");

    private static final String DISTANT_TEXTURE_SAMPLE_FUNCTION = """
            uniform float u_CoralineMipmapEnabled;

            vec4 coralineSample(sampler2D sourceTexture, vec2 uv) {
                vec2 textureDimensions = vec2(textureSize(sourceTexture, 0));
                vec2 uvDx = dFdx(uv);
                vec2 uvDy = dFdy(uv);
                float texelFootprint = max(length(uvDx * textureDimensions), length(uvDy * textureDimensions));
                if (u_CoralineMipmapEnabled < 0.5 && texelFootprint > 1.0) {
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
    private static List<String> coraline$injectDistantTextureSampling(List<String> shaderSource,
                                                                      @Local(argsOnly = true) Program.Type type,
                                                                      @Local(argsOnly = true, ordinal = 0) String name) {
        if (type != Program.Type.FRAGMENT) {
            return shaderSource;
        }

        String source = String.join("", shaderSource);
        String mainAnchor = "void main() {";
        if (coraline$usesDistantTextureSampling(name) && source.contains("uniform sampler2D Sampler0;")) {
            Matcher matcher = DISTANT_TEXTURE_SAMPLE.matcher(source);
            if (matcher.find()) {
                if (!source.contains(mainAnchor)) {
                    throw new IllegalStateException("Unexpected world fragment shader source for " + name
                            + "; cannot add distant texture sampling.");
                }

                source = matcher.replaceAll("coralineSample(Sampler0, ");
                source = source.replace(mainAnchor, DISTANT_TEXTURE_SAMPLE_FUNCTION + "\n" + mainAnchor);
                return List.of(source);
            }
        }

        return shaderSource;
    }

    private static boolean coraline$usesDistantTextureSampling(String name) {
        String shaderPath = name.substring(name.lastIndexOf(':') + 1);
        return shaderPath.equals("particle")
                || (shaderPath.startsWith("rendertype_")
                && !shaderPath.startsWith("rendertype_gui")
                && !shaderPath.startsWith("rendertype_text"));
    }
}
