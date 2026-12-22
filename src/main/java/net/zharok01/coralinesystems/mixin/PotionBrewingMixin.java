package net.zharok01.coralinesystems.mixin;

import javax.annotation.Nonnull;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.zharok01.coralinesystems.registry.CoralineItems;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PotionBrewing.class)
public class PotionBrewingMixin {

    @Inject(method = "hasMix", at = @At("HEAD"), cancellable = true)
    private static void coraline$disableSoulstealBrewing(@Nonnull ItemStack input, @Nonnull ItemStack reagent, CallbackInfoReturnable<Boolean> cir) {
        if (coraline$isSoulstealBrewing(input, reagent)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "mix", at = @At("HEAD"), cancellable = true)
    private static void coraline$blockSoulstealMix(@Nonnull ItemStack reagent, @Nonnull ItemStack potion, CallbackInfoReturnable<ItemStack> cir) {
        if (coraline$isSoulstealBrewing(potion, reagent)) {
            cir.setReturnValue(potion);
        }
    }

    private static boolean coraline$isSoulstealBrewing(@Nonnull ItemStack input, @Nonnull ItemStack reagent) {
        return coraline$isSoulstealPotion(input)
                || (PotionUtils.getPotion(input) == Potions.AWKWARD && reagent.is(CoralineItems.SOUL_HEART.get()));
    }

    // ASSUMPTION: Alex's Mobs stores potion registry IDs in the standard Potion item tag.
    private static boolean coraline$isSoulstealPotion(@Nonnull ItemStack itemStack) {
        net.minecraft.nbt.CompoundTag potionTag = itemStack.getTag();
        if (potionTag == null) {
            return false;
        }

        return switch (potionTag.getString("Potion")) {
            case "alexsmobs:soulsteal", "alexsmobs:long_soulsteal", "alexsmobs:strong_soulsteal" -> true;
            default -> false;
        };
    }
}