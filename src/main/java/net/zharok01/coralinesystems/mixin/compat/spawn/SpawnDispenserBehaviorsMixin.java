package net.zharok01.coralinesystems.mixin.compat.spawn;

import net.minecraftforge.event.TagsUpdatedEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.ninni.spawn.server.events.ModEvents", remap = false)
public abstract class SpawnDispenserBehaviorsMixin {

    @Inject(
            method = "registerDispenserBehaviors",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void coraline$skipUnusedSpawnDispenserBehaviors(TagsUpdatedEvent event, CallbackInfo ci) {
        ci.cancel();
    }
}
