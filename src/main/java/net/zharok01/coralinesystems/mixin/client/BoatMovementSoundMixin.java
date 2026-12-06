package net.zharok01.coralinesystems.mixin.client;

import javax.annotation.Nonnull;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.phys.Vec3;
import net.zharok01.coralinesystems.mixin.accessor.BoatAccessor;
import net.zharok01.coralinesystems.mixin.accessor.EntityAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Boat.class)
public abstract class BoatMovementSoundMixin {

    @Unique
    private static final float coraline$MOVEMENT_DISTANCE_SCALE = 0.6F;
    @Unique
    private static final float coraline$SOUND_DISTANCE = 1.0F;

    @Unique
    private float coraline$movementSoundDistance;

    @Inject(method = "tick", at = @At("TAIL"))
    private void coraline$playMovementSound(CallbackInfo ci) {
        Boat boat = (Boat) (Object) this;
        if (!boat.level().isClientSide || boat.isSilent()) {
            return;
        }

        Boat.Status status = ((BoatAccessor) boat).coraline$getStatus();
        if (status != Boat.Status.IN_WATER && status != Boat.Status.UNDER_WATER
                && status != Boat.Status.UNDER_FLOWING_WATER) {
            return;
        }

        double movementX = boat.getX() - boat.xo;
        double movementZ = boat.getZ() - boat.zo;
        this.coraline$movementSoundDistance += (float) Math.hypot(movementX, movementZ)
                * coraline$MOVEMENT_DISTANCE_SCALE;

        if (this.coraline$movementSoundDistance < coraline$SOUND_DISTANCE) {
            return;
        }
        this.coraline$movementSoundDistance %= coraline$SOUND_DISTANCE;

        Vec3 movement = boat.getDeltaMovement();
        double movementXVelocity = movement.x;
        double movementYVelocity = movement.y;
        double movementZVelocity = movement.z;
        float speed = (float) Math.sqrt(movementXVelocity * movementXVelocity * 0.2
                + movementYVelocity * movementYVelocity + movementZVelocity * movementZVelocity * 0.2);
        float volume = Mth.clamp(speed * 0.4F, 0.0F, 1.0F);
        RandomSource random = ((EntityAccessor) boat).coraline$getRandom();
        float pitch = 1.0F + (random.nextFloat() - random.nextFloat()) * 0.4F;
        @SuppressWarnings("null")
        @Nonnull SoundEvent fishSwimSound = SoundEvents.FISH_SWIM;
        boat.level().playLocalSound(boat.getX(), boat.getY(), boat.getZ(), fishSwimSound,
                SoundSource.NEUTRAL, volume, pitch, false);
    }
}
