package net.zharok01.coralinesystems.mixin.client;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.zharok01.coralinesystems.client.FestiveSeason;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Sheets.class)
public abstract class FestiveChestSheetsMixin {

    @Inject(
            method = "chooseMaterial(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/level/block/state/properties/ChestType;Z)Lnet/minecraft/client/resources/model/Material;",
            at = @At("HEAD"),
            cancellable = true)
    private static void coraline$useFestiveMaterialForVanillaChests(
            BlockEntity blockEntity,
            ChestType chestType,
            boolean holiday,
            CallbackInfoReturnable<Material> cir) {
        if (!FestiveSeason.coraline$isActive()
                || (blockEntity.getType() != BlockEntityType.CHEST
                && blockEntity.getType() != BlockEntityType.TRAPPED_CHEST)) {
            return;
        }

        cir.setReturnValue(switch (chestType) {
            case LEFT -> Sheets.CHEST_XMAS_LOCATION_LEFT;
            case RIGHT -> Sheets.CHEST_XMAS_LOCATION_RIGHT;
            case SINGLE -> Sheets.CHEST_XMAS_LOCATION;
        });
    }
}
