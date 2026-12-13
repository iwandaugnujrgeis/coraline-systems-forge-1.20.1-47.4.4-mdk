package net.zharok01.coralinesystems.mixin.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.zharok01.coralinesystems.entity.ai.PigEatTntGoal;
import net.zharok01.coralinesystems.entity.ai.PigEatItemsGoal;
import net.zharok01.coralinesystems.util.interfaces.PigTntDuck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nonnull;

@Mixin(Pig.class)
public abstract class PigMixin extends Animal implements PigTntDuck {
    @Unique
    private static final EntityDataAccessor<Boolean> DATA_HAS_EATEN_TNT =
            SynchedEntityData.defineId(Pig.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Boolean> DATA_TNT_PRIMED =
            SynchedEntityData.defineId(Pig.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Integer> DATA_TNT_FUSE =
            SynchedEntityData.defineId(Pig.class, EntityDataSerializers.INT);

    protected PigMixin(EntityType<? extends Animal> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void coraline$addEatItemsGoal(CallbackInfo ci) {
        this.goalSelector.addGoal(2, new PigEatTntGoal((Pig) (Object) this));
        this.goalSelector.addGoal(3, new PigEatItemsGoal((Pig) (Object) this));
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void coraline$defineTntData(CallbackInfo ci) {
        this.entityData.define(DATA_HAS_EATEN_TNT, false);
        this.entityData.define(DATA_TNT_PRIMED, false);
        this.entityData.define(DATA_TNT_FUSE, 0);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void coraline$saveTntData(CompoundTag compound, CallbackInfo ci) {
        compound.putBoolean("CoralineHasEatenTnt", this.coraline$hasEatenTnt());
        compound.putBoolean("CoralineTntPrimed", this.coraline$isTntPrimed());
        compound.putInt("CoralineTntFuse", this.coraline$getTntFuse());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void coraline$loadTntData(CompoundTag compound, CallbackInfo ci) {
        boolean hasEatenTnt = compound.getBoolean("CoralineHasEatenTnt");
        boolean primed = hasEatenTnt && compound.getBoolean("CoralineTntPrimed");
        int fuse = primed ? Math.max(0, Math.min(compound.getInt("CoralineTntFuse"), TNT_FUSE_TICKS)) : 0;
        this.entityData.set(DATA_HAS_EATEN_TNT, hasEatenTnt);
        this.entityData.set(DATA_TNT_PRIMED, primed);
        this.entityData.set(DATA_TNT_FUSE, fuse);
    }

    @Override
    public boolean coraline$hasEatenTnt() {
        return this.entityData.get(DATA_HAS_EATEN_TNT);
    }

    @Override
    public boolean coraline$isTntPrimed() {
        return this.entityData.get(DATA_TNT_PRIMED);
    }

    @Override
    public int coraline$getTntFuse() {
        return this.entityData.get(DATA_TNT_FUSE);
    }

    @Override
    public void coraline$eatTnt() {
        if (!this.coraline$hasEatenTnt()) {
            this.entityData.set(DATA_HAS_EATEN_TNT, true);
        }
    }

    @Override
    public void coraline$primeTnt() {
        if (this.coraline$hasEatenTnt() && !this.coraline$isTntPrimed()) {
            this.entityData.set(DATA_TNT_PRIMED, true);
            this.entityData.set(DATA_TNT_FUSE, 0);
        }
    }

    @Override
    public boolean hurt(@Nonnull DamageSource damageSource, float amount) {
        boolean hurt = super.hurt(damageSource, amount);
        if (hurt && !this.level().isClientSide && this.isAlive()
                && this.coraline$hasEatenTnt() && !this.coraline$isTntPrimed()) {
            this.coraline$primeTnt();
            this.playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 0.5F);
            this.gameEvent(GameEvent.PRIME_FUSE);
        }
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || !this.isAlive() || !this.coraline$isTntPrimed()) return;

        int fuse = this.coraline$getTntFuse() + 1;
        this.entityData.set(DATA_TNT_FUSE, fuse);
        if (fuse >= TNT_FUSE_TICKS) {
            this.dead = true;
            this.level().explode(this, this.getX(), this.getY(0.0625D), this.getZ(), 4.0F, Level.ExplosionInteraction.TNT);
            this.discard();
        }
    }
}