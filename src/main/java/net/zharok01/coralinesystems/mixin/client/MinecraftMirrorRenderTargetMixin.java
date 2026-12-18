package net.zharok01.coralinesystems.mixin.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.zharok01.coralinesystems.client.render.MirrorReflectionRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMirrorRenderTargetMixin {

    @Inject(method = "getMainRenderTarget", at = @At("RETURN"), cancellable = true)
    private void coraline$useMirrorReflectionTarget(CallbackInfoReturnable<RenderTarget> callbackInfo) {
        RenderTarget reflectionTarget = MirrorReflectionRenderer.coraline$getActiveReflectionTarget();
        if (reflectionTarget != null) {
            callbackInfo.setReturnValue(reflectionTarget);
        }
    }
}
