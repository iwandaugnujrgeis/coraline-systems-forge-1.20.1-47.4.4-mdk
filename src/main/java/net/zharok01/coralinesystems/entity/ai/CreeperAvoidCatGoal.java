package net.zharok01.coralinesystems.entity.ai;

import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.monster.Creeper;

public class CreeperAvoidCatGoal extends AvoidEntityGoal<Cat> {

    private final Creeper creeper;

    public CreeperAvoidCatGoal(Creeper creeper) {
        super(creeper, Cat.class, 6.0F, 1.0D, 1.2D);
        this.creeper = creeper;
    }

    @Override
    public void start() {
        if (!this.creeper.isIgnited()) {
            this.creeper.setSwellDir(-1);
        }
        super.start();
    }
}
