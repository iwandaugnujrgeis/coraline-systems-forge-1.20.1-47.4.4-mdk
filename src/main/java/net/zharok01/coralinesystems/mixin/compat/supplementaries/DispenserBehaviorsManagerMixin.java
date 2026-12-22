package net.zharok01.coralinesystems.mixin.compat.supplementaries;

import net.mehvahdjukaar.moonlight.api.util.DispenserHelper;
import net.mehvahdjukaar.supplementaries.common.block.dispenser.DispenserBehaviorsManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = DispenserBehaviorsManager.class, remap = false)
public abstract class DispenserBehaviorsManagerMixin {

    @Redirect(
            method = "registerBehaviors",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mehvahdjukaar/moonlight/api/util/DispenserHelper$Event;register(Lnet/mehvahdjukaar/moonlight/api/util/DispenserHelper$AdditionalDispenserBehavior;)V",
                    ordinal = 1
            ),
            remap = false
    )
    private static void coraline$keepLunchBasketPlacementOnly(
            DispenserHelper.Event event,
            DispenserHelper.AdditionalDispenserBehavior behavior
    ) {
    }
}
