package net.zharok01.coralinesystems.mixin.compat.subtle_effects;

import einstein.subtle_effects.configs.ModEntityConfigs;
import einstein.subtle_effects.init.ModConfigs;
import einstein.subtle_effects.networking.clientbound.ClientBoundEntitySpawnSprintingDustCloudsPacket;
import einstein.subtle_effects.networking.clientbound.ClientPacketHandlers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientPacketHandlers.class, remap = false)
public abstract class SprintingDustConfigMixin {

    @Inject(
            method = "handle(Leinstein/subtle_effects/networking/clientbound/ClientBoundEntitySpawnSprintingDustCloudsPacket;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void coraline$respectPlayerRunningDustConfig(ClientBoundEntitySpawnSprintingDustCloudsPacket packet, CallbackInfo ci) {
        ModEntityConfigs entityConfigs = ModConfigs.ENTITIES;
        if (!entityConfigs.dustClouds.playerRunning) {
            ci.cancel();
        }
    }
}
