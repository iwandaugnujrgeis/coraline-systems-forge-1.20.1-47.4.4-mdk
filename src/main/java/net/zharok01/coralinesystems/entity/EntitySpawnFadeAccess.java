package net.zharok01.coralinesystems.entity;

import net.minecraft.world.entity.Entity;

public interface EntitySpawnFadeAccess {

    void coraline$setSpawnFadeSuppressed(boolean suppressed);

    boolean coraline$isSpawnFadeSuppressed();

    static Entity coraline$markSpawnTree(Entity entity) {
        entity.getSelfAndPassengers().forEach(passenger ->
                ((EntitySpawnFadeAccess) passenger).coraline$setSpawnFadeSuppressed(true));
        return entity;
    }
}
