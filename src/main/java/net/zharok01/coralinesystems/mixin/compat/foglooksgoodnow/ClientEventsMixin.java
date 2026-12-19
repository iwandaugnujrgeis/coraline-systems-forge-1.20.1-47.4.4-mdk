package net.zharok01.coralinesystems.mixin.compat.foglooksgoodnow;

import com.legacy.rediscovered.registry.RediscoveredDimensions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ViewportEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "birsy.foglooksgoodnow.client.ClientEvents", remap = false)
public abstract class ClientEventsMixin {

    @WrapOperation(
            method = "onRenderFog(Lnet/minecraftforge/client/event/ViewportEvent$RenderFog;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lbirsy/foglooksgoodnow/client/FogManager;shouldRenderCaveFog()Z",
                    remap = false
            ),
            remap = false,
            require = 1
    )
    private static boolean coraline$disableSkylandsCaveFogForDistance(Operation<Boolean> original) {
        return coraline$isSkylands() ? false : original.call();
    }

    @Inject(
            method = "onRenderFogColors(Lnet/minecraftforge/client/event/ViewportEvent$ComputeFogColor;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 1
    )
    private static void coraline$disableSkylandsCaveFogColor(ViewportEvent.ComputeFogColor event, CallbackInfo ci) {
        if (coraline$isSkylands()) {
            ci.cancel();
        }
    }

    private static boolean coraline$isSkylands() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null
                && minecraft.level.dimensionType().effectsLocation().equals(RediscoveredDimensions.skylandsKey().location());
    }
}
