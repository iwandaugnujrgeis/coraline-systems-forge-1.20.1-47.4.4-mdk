package net.zharok01.coralinesystems.mixin.client;

import com.mojang.blaze3d.shaders.Program;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;

@Mixin(Program.class)
public class EntityFadeShaderMixin {

    private static final String FADE_FRAGMENT_CODE = """
                if (vertexColor.a < 1.0) {
                    vec2 coralinePixel = floor(gl_FragCoord.xy);
                    float coralineThreshold = fract(52.9829189 * fract(dot(coralinePixel, vec2(0.06711056, 0.00583715))));
                    if (vertexColor.a < coralineThreshold) {
                        discard;
                    }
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
        if (type != Program.Type.FRAGMENT || !coraline$usesOpaqueEntityShader(name)
                || !String.join("", shaderSource).contains("in vec4 vertexColor;")) {
            return shaderSource;
        }

        String mainAnchor = "void main() {";
        String source = String.join("", shaderSource);
        if (!source.contains(mainAnchor)) {
            return shaderSource;
        }

        return List.of(source.replace(mainAnchor, mainAnchor + "\n" + FADE_FRAGMENT_CODE));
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
}
