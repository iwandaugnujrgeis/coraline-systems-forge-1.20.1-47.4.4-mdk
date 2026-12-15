package net.zharok01.coralinesystems.mixin.client;

import com.mojang.blaze3d.shaders.Program;
import com.mojang.blaze3d.shaders.Program.Type;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.ArrayList;
import java.util.List;

@Mixin(Program.class)
public abstract class ShaderLightmapSmoothingMixin {

    @Unique
    private static final String LIGHTMAP_FETCH = "texelFetch(Sampler2, UV2 / 16, 0)";

    @Unique
    private static final String SMOOTH_LIGHTMAP_SAMPLE = "textureLod(Sampler2, clamp((vec2(UV2) + vec2(8.0)) / 256.0, vec2(0.5 / 16.0), vec2(15.5 / 16.0)), 0.0)";

    @ModifyArg(
            method = "compileShaderInternal",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/platform/GlStateManager;glShaderSource(ILjava/util/List;)V",
                    remap = false
            ),
            index = 1
    )
    private static List<String> coraline$smoothEntityLightmapSampling(
            List<String> shaderSource,
            @Local(argsOnly = true) Type type,
            @Local(argsOnly = true, ordinal = 0) String name
    ) {
        if (type != Type.VERTEX
                || !(name.startsWith("rendertype_entity_")
                || name.startsWith("rendertype_armor_")
                || name.equals("rendertype_item_entity_translucent_cull"))) {
            return shaderSource;
        }

        List<String> smoothSource = new ArrayList<>(shaderSource.size());
        for (String sourcePart : shaderSource) {
            smoothSource.add(sourcePart.replace(LIGHTMAP_FETCH, SMOOTH_LIGHTMAP_SAMPLE));
        }
        return smoothSource;
    }
}
