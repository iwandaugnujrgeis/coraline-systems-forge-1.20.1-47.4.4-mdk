package net.zharok01.coralinesystems.entity.ai;

import com.github.alexthe666.alexsmobs.entity.EntityBlueJay;
import com.github.alexthe666.alexsmobs.entity.ai.FlightMoveController;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BlueJayFlightMoveControl extends FlightMoveController {

    private static final double TARGET_REPATH_DISTANCE_SQR = 1.0D;
    private static final int FAILED_PATH_RETRY_TICKS = 20;

    private final EntityBlueJay blueJay;
    private final BlueJayFlyingPathNavigation navigation;
    private Vec3 lastRequestedTarget;
    private int failedPathRetryTicks;

    public BlueJayFlightMoveControl(EntityBlueJay blueJay, BlueJayFlyingPathNavigation navigation) {
        super(blueJay, 1.0F, false);
        this.blueJay = blueJay;
        this.navigation = navigation;
    }

    @Override
    public void setWantedPosition(double x, double y, double z, double speed) {
        if (this.navigation.coraline$isUpdatingPath()) {
            super.setWantedPosition(x, y, z, speed);
            return;
        }

        Vec3 target = new Vec3(x, y, z);
        boolean sameTarget = this.lastRequestedTarget != null
                && this.lastRequestedTarget.distanceToSqr(target) < TARGET_REPATH_DISTANCE_SQR;
        if (this.coraline$hasClearFlightPath(x, y, z)) {
            if (!this.navigation.isDone()) {
                this.navigation.stop();
            }
            this.lastRequestedTarget = target;
            this.failedPathRetryTicks = 0;
            super.setWantedPosition(x, y, z, speed);
            return;
        }

        if (sameTarget && !this.navigation.isDone()) {
            return;
        }
        if (sameTarget && this.failedPathRetryTicks > 0) {
            --this.failedPathRetryTicks;
            this.operation = MoveControl.Operation.WAIT;
            return;
        }

        this.lastRequestedTarget = target;
        if (!this.navigation.moveTo(x, y, z, speed)) {
            this.navigation.stop();
            this.operation = MoveControl.Operation.WAIT;
            this.failedPathRetryTicks = FAILED_PATH_RETRY_TICKS;
            return;
        }

        this.failedPathRetryTicks = 0;
    }

    @SuppressWarnings("null")
    private boolean coraline$hasClearFlightPath(double x, double y, double z) {
        AABB sweptBounds = this.blueJay.getBoundingBox().expandTowards(
                x - this.blueJay.getX(),
                y - this.blueJay.getY(),
                z - this.blueJay.getZ());
        return this.blueJay.level().noCollision(this.blueJay, sweptBounds);
    }
}
