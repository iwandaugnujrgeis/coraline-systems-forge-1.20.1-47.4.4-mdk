package net.zharok01.coralinesystems.mixin.compat.rediscovered;

import com.legacy.rediscovered.client.render.RediscoveredRenderType;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RediscoveredRenderType.class, remap = false)
public abstract class RediscoveredRenderTypeMixin {

    @Inject(method = "registerShaders", at = @At("HEAD"), cancellable = true, remap = false)
    private static void coraline$skipFluffyCloudShaderRegistration(RegisterShadersEvent event, CallbackInfo ci) {
        ci.cancel();
    }
}
