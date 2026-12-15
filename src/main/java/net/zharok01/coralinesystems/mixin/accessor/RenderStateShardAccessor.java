package net.zharok01.coralinesystems.mixin.accessor;

import net.minecraft.client.renderer.RenderStateShard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderStateShard.class)
public interface RenderStateShardAccessor {

    @Accessor("NO_TRANSPARENCY")
    static RenderStateShard.TransparencyStateShard coraline$getNoTransparency() {
        throw new AssertionError();
    }

    @Accessor("TRANSLUCENT_TRANSPARENCY")
    static RenderStateShard.TransparencyStateShard coraline$getTranslucentTransparency() {
        throw new AssertionError();
    }

    @Accessor("EQUAL_DEPTH_TEST")
    static RenderStateShard.DepthTestStateShard coraline$getEqualDepthTest() {
        throw new AssertionError();
    }

    @Accessor("DEPTH_WRITE")
    static RenderStateShard.WriteMaskStateShard coraline$getDepthWrite() {
        throw new AssertionError();
    }

    @Accessor("COLOR_WRITE")
    static RenderStateShard.WriteMaskStateShard coraline$getColorWrite() {
        throw new AssertionError();
    }
}
