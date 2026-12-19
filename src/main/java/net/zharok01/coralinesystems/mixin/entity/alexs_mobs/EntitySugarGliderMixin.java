package net.zharok01.coralinesystems.mixin.entity.alexs_mobs;

import com.github.alexthe666.alexsmobs.entity.EntitySugarGlider;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.zharok01.coralinesystems.entity.alexs_mobs.SugarGliderAttachmentSmoothing;
import net.zharok01.coralinesystems.entity.ai.SleepingSugarGlider;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntitySugarGlider.class, remap = false)
public class EntitySugarGliderMixin implements SleepingSugarGlider, SugarGliderAttachmentSmoothing {

    @Unique private static final String SLEEPING_NBT_KEY = "CoralineSleeping";
    @Unique private static final float ATTACHMENT_TRANSITION_SPEED = 0.125F;

    @Unique
    private Direction coraline$previousAttachmentFacing = Direction.DOWN;

    @Unique
    private float coraline$attachmentTransitionProgress = 1.0F;

    @Unique
    private float coraline$previousAttachmentTransitionProgress = 1.0F;

    @Unique
    private static final EntityDataAccessor<Boolean> coraline$SLEEPING =
            SynchedEntityData.defineId(EntitySugarGlider.class, EntityDataSerializers.BOOLEAN);

    @SuppressWarnings("UnresolvedMixinReference")
    @Inject(method = "m_8119_()V", at = @At("HEAD"))
    private void coraline$advanceAttachmentTransition(CallbackInfo ci) {
        this.coraline$previousAttachmentTransitionProgress = this.coraline$attachmentTransitionProgress;
        if (this.coraline$attachmentTransitionProgress < 1.0F) {
            this.coraline$attachmentTransitionProgress =
                    Math.min(1.0F, this.coraline$attachmentTransitionProgress + ATTACHMENT_TRANSITION_SPEED);
        }
    }

    @SuppressWarnings("UnresolvedMixinReference")
    @Inject(
            method = "m_8119_()V",
            at = @At(
                    value = "FIELD",
                    target = "Lcom/github/alexthe666/alexsmobs/entity/EntitySugarGlider;prevAttachDir:Lnet/minecraft/core/Direction;",
                    opcode = Opcodes.PUTFIELD
            )
    )
    private void coraline$rememberPreviousAttachmentFacing(CallbackInfo ci) {
        EntitySugarGlider entity = (EntitySugarGlider) (Object) this;
        if (entity.prevAttachDir != entity.getAttachmentFacing()) {
            this.coraline$previousAttachmentFacing = entity.prevAttachDir;
            this.coraline$previousAttachmentTransitionProgress = 0.0F;
            this.coraline$attachmentTransitionProgress = 0.0F;
        }
    }

    @Redirect(
            method = "Lcom/github/alexthe666/alexsmobs/entity/EntitySugarGlider;m_6071_(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            at = @At(value = "INVOKE",
                    target = "Lcom/github/alexthe666/alexsmobs/entity/EntitySugarGlider;setCommand(I)V")
    )
    private void coraline$skipWandering(EntitySugarGlider instance, int command) {
        instance.setCommand(command == 0 ? 1 : command);
    }

    @SuppressWarnings("UnresolvedMixinReference")
    @Inject(method = "m_8097_()V", at = @At("TAIL"))
    private void coraline$defineSleeping(CallbackInfo ci) {
        ((Entity) (Object) this).getEntityData().define(coraline$SLEEPING, false);
    }

    @SuppressWarnings("UnresolvedMixinReference")
    @Inject(method = "m_7380_(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void coraline$saveSleeping(CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean(SLEEPING_NBT_KEY, this.coraline$isSleeping());
    }

    @SuppressWarnings("UnresolvedMixinReference")
    @Inject(method = "m_7378_(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void coraline$loadSleeping(CompoundTag tag, CallbackInfo ci) {
        this.coraline$setSleeping(tag.getBoolean(SLEEPING_NBT_KEY));
    }

    @SuppressWarnings("UnresolvedMixinReference")
    @Inject(method = "m_7515_()Lnet/minecraft/sounds/SoundEvent;", at = @At("HEAD"), cancellable = true)
    private void coraline$purrWhileSleeping(CallbackInfoReturnable<SoundEvent> cir) {
        if (this.coraline$isSleeping()) {
            cir.setReturnValue(SoundEvents.FOX_SLEEP);
        }
    }

    @Override
    public boolean coraline$isSleeping() {
        return ((Entity) (Object) this).getEntityData().get(coraline$SLEEPING);
    }

    @Override
    public void coraline$setSleeping(boolean sleeping) {
        ((Entity) (Object) this).getEntityData().set(coraline$SLEEPING, sleeping);
    }

    @Override
    public Direction coraline$getPreviousAttachmentFacing() {
        return this.coraline$previousAttachmentFacing;
    }

    @Override
    public float coraline$getAttachmentTransitionProgress(float partialTicks) {
        return Mth.lerp(
                partialTicks,
                this.coraline$previousAttachmentTransitionProgress,
                this.coraline$attachmentTransitionProgress
        );
    }
}