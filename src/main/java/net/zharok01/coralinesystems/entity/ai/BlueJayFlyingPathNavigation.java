package net.zharok01.coralinesystems.entity.ai;

import com.github.alexthe666.alexsmobs.entity.EntityBlueJay;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.level.Level;

public class BlueJayFlyingPathNavigation extends FlyingPathNavigation {

    private boolean coraline$updatingPath;

    public BlueJayFlyingPathNavigation(EntityBlueJay blueJay, Level level) {
        super(blueJay, level);
    }

    @Override
    public void tick() {
        this.coraline$updatingPath = true;
        try {
            super.tick();
        } finally {
            this.coraline$updatingPath = false;
        }
    }

    public boolean coraline$isUpdatingPath() {
        return this.coraline$updatingPath;
    }
}
