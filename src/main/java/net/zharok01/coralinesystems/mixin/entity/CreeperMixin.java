package net.zharok01.coralinesystems.mixin.entity;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.monster.Creeper;
import net.zharok01.coralinesystems.entity.ai.CreeperAvoidCatGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Creeper.class)
public class CreeperMixin {

    @Redirect(
            method = "registerGoals",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;addGoal(ILnet/minecraft/world/entity/ai/goal/Goal;)V",
                    ordinal = 3
            )
    )
    private void coraline$replaceCatAvoidanceGoal(GoalSelector goalSelector, int priority, Goal goal) {
        goalSelector.addGoal(0, new CreeperAvoidCatGoal((Creeper) (Object) this));
    }
}
