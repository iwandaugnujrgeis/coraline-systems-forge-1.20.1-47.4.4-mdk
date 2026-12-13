package net.zharok01.coralinesystems.mixin.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.zharok01.coralinesystems.entity.EntitySpawnFadeAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntitySpawnFadeMixin implements EntitySpawnFadeAccess {

    @Unique
    @SuppressWarnings("null")
    private static final EntityDataAccessor<Boolean> SPAWN_FADE_SUPPRESSED =
            SynchedEntityData.defineId(Entity.class, EntityDataSerializers.BOOLEAN);

    @Inject(
            method = "<init>",
            at = @At("RETURN")
    )
    @SuppressWarnings("null")
    private void coraline$defineSpawnFadeSuppression(EntityType<?> entityType, Level level, CallbackInfo callbackInfo) {
        ((Entity) (Object) this).getEntityData().define(SPAWN_FADE_SUPPRESSED, false);
    }

    @Override
    @SuppressWarnings("null")
    public void coraline$setSpawnFadeSuppressed(boolean suppressed) {
        ((Entity) (Object) this).getEntityData().set(SPAWN_FADE_SUPPRESSED, suppressed);
    }

    @Override
    @SuppressWarnings("null")
    public boolean coraline$isSpawnFadeSuppressed() {
        return ((Entity) (Object) this).getEntityData().get(SPAWN_FADE_SUPPRESSED);
    }
}
