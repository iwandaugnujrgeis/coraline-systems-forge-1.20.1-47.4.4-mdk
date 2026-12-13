package net.zharok01.coralinesystems.mixin.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.zharok01.coralinesystems.entity.EntitySpawnFadeAccess;
import net.zharok01.coralinesystems.util.CoralineSpawnCategories;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

@Mixin(EntityType.class)
public abstract class EntityTypeMixin {

    @Inject(
            method = "create(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/nbt/CompoundTag;Ljava/util/function/Consumer;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/MobSpawnType;ZZ)Lnet/minecraft/world/entity/Entity;",
            at = @At("RETURN")
    )
    private void coraline$suppressSpawnEggFadeIn(
            ServerLevel level,
            CompoundTag nbt,
            Consumer<Entity> consumer,
            BlockPos pos,
            MobSpawnType spawnType,
            boolean shouldOffsetY,
            boolean shouldOffsetYMore,
            CallbackInfoReturnable<Entity> callbackInfo
    ) {
        Entity entity = callbackInfo.getReturnValue();
        if (entity != null && spawnType == MobSpawnType.SPAWN_EGG) {
            EntitySpawnFadeAccess.coraline$markSpawnTree(entity);
        }
    }

    @Inject(method = "getCategory", at = @At("HEAD"), cancellable = true)
    private void coraline$useMonsterSpawnCategoryForMooshrooms(CallbackInfoReturnable<MobCategory> cir) {
        if (CoralineSpawnCategories.coraline$isMooshroom((EntityType<?>) (Object) this)) {
            cir.setReturnValue(MobCategory.MONSTER);
        }
    }
}
