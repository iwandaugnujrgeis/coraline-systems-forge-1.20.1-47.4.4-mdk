package net.zharok01.coralinesystems.mixin.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.zharok01.coralinesystems.registry.CoralineTags;
import net.zharok01.coralinesystems.util.access.CatEyeFadeAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Cat.class)
public class CatMixin implements CatEyeFadeAccess {

    @Unique private static final int EYE_DARKNESS_THRESHOLD = 7;
    @Unique private static final int EYE_FADE_TICKS = 40;
    @Unique private static final float EYE_FADE_STEP = 1.0F / EYE_FADE_TICKS;

    @Unique private float coraline$eyeFade;
    @Unique private float coraline$prevEyeFade;

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void coraline$targetCreepers(CallbackInfo ci) {
        Cat cat = (Cat) (Object) this;
        cat.targetSelector.addGoal(0, new NearestAttackableTargetGoal<>(cat, Creeper.class, true));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void coraline$tickEyeFade(CallbackInfo ci) {
        Cat cat = (Cat) (Object) this;
        if (!cat.level().isClientSide()) return;

        long dayTime = cat.level().getDayTime() % 24000L;
        boolean night = dayTime >= 13000L && dayTime <= 22000L;
        BlockPos feetPos = cat.blockPosition();
        BlockPos lightPos = cat.level().getBlockState(feetPos).canOcclude() ? feetPos : feetPos.above();
        int blockLight = cat.level().getBrightness(LightLayer.BLOCK, lightPos);
        int brightness = night ? blockLight : Math.max(cat.level().getBrightness(LightLayer.SKY, lightPos), blockLight);

        float target = brightness < EYE_DARKNESS_THRESHOLD ? 1.0F : 0.0F;
        this.coraline$prevEyeFade = this.coraline$eyeFade;
        this.coraline$eyeFade += Mth.clamp(target - this.coraline$eyeFade, -EYE_FADE_STEP, EYE_FADE_STEP);
    }

    @Override
    public float coraline$getEyeFade(float partialTick) {
        float linear = Mth.lerp(partialTick, this.coraline$prevEyeFade, this.coraline$eyeFade);
        return linear * linear;
    }

    @Inject(method = "isFood", at = @At("HEAD"), cancellable = true)
    private void coraline$isFood(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(CoralineTags.CAT_FOOD_ITEMS)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "mobInteract",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/animal/Cat;setCollarColor(Lnet/minecraft/world/item/DyeColor;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void coraline$playCollarDyeSound(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Cat cat = (Cat) (Object) this;
        cat.level().playSound(null, cat, SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}