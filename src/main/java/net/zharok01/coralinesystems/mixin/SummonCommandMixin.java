package net.zharok01.coralinesystems.mixin;

import net.minecraft.server.commands.SummonCommand;
import net.minecraft.world.entity.Entity;
import net.zharok01.coralinesystems.entity.EntitySpawnFadeAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(SummonCommand.class)
public abstract class SummonCommandMixin {

    @ModifyArg(
            method = "createEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;tryAddFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)Z"
            ),
            index = 0
    )
    private static Entity coraline$suppressSummonFadeIn(Entity entity) {
        return EntitySpawnFadeAccess.coraline$markSpawnTree(entity);
    }
}
