package net.zharok01.coralinesystems.util.helper;

import mod.adrenix.nostalgic.helper.gameplay.AnimalSpawnHelper;
import mod.adrenix.nostalgic.tweak.config.GameplayTweak;
import net.minecraft.world.entity.Mob;

public class AnimalPersistenceHelper {

    public static boolean coraline$shouldPersist(Mob mob) {
        return !mob.isPersistenceRequired()
                && GameplayTweak.OLD_ANIMAL_SPAWNING.get()
                && AnimalSpawnHelper.isInList(mob.getType());
    }
}