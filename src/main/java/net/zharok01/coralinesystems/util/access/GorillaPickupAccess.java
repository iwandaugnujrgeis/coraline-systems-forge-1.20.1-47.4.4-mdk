package net.zharok01.coralinesystems.util.access;

public interface GorillaPickupAccess {

    int POSE_TICKS = 5;

    boolean coraline$isPickingUp();

    void coraline$setPickingUp(boolean pickingUp);

    float coraline$getPickupProgress(float partialTick);
}