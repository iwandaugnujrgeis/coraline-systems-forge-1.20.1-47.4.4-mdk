package net.zharok01.coralinesystems.mixin.client;

import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BoatRenderer.class)
public abstract class BoatRendererMixin {

    @Inject(
            method = "getTextureLocation(Lnet/minecraft/world/entity/vehicle/Boat$Type;Z)Ljava/lang/String;",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void coraline$useOldBoatTexture(
            Boat.Type type,
            boolean chestBoat,
            CallbackInfoReturnable<String> callbackInfo
    ) {
        if (!chestBoat && type != Boat.Type.BAMBOO) {
            callbackInfo.setReturnValue("coraline_systems:textures/entity/boat.png");
        }
    }
}
