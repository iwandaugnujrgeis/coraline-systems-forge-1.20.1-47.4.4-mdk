package net.zharok01.coralinesystems.mixin.accessor;

import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderType.CompositeState.class)
public interface CompositeStateAccess {

    @Accessor("textureState")
    RenderStateShard.EmptyTextureStateShard coraline$getTextureState();

    @Accessor("shaderState")
    RenderStateShard.ShaderStateShard coraline$getShaderState();

    @Accessor("depthTestState")
    RenderStateShard.DepthTestStateShard coraline$getDepthTestState();

    @Accessor("cullState")
    RenderStateShard.CullStateShard coraline$getCullState();

    @Accessor("lightmapState")
    RenderStateShard.LightmapStateShard coraline$getLightmapState();

    @Accessor("overlayState")
    RenderStateShard.OverlayStateShard coraline$getOverlayState();

    @Accessor("layeringState")
    RenderStateShard.LayeringStateShard coraline$getLayeringState();

    @Accessor("outputState")
    RenderStateShard.OutputStateShard coraline$getOutputState();

    @Accessor("texturingState")
    RenderStateShard.TexturingStateShard coraline$getTexturingState();

    @Accessor("writeMaskState")
    RenderStateShard.WriteMaskStateShard coraline$getWriteMaskState();
}
