package net.zharok01.coralinesystems.mixin.compat.nostalgic_tweaks;

import mod.adrenix.nostalgic.tweak.config.CandyTweak;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.ResourceLocation;
import net.zharok01.coralinesystems.client.FestiveSeason;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = ModelBakery.class, priority = 1000)
public abstract class FestiveChestModelBakeryMixin {

    private static final boolean ENABLE_FESTIVE_TRAPPED_AND_ENDER_CHESTS = false;

    @ModifyVariable(method = "loadBlockModel", argsOnly = true, ordinal = 0, at = @At("HEAD"))
    private ResourceLocation coraline$useFestiveModelForNostalgicChestVariants(ResourceLocation modelLocation) {
        if (!ENABLE_FESTIVE_TRAPPED_AND_ENDER_CHESTS || !FestiveSeason.coraline$isActive()) {
            return modelLocation;
        }

        String path = modelLocation.getPath();
        boolean isTrappedChest = path.startsWith("block/trapped_chest")
                || path.equals("item/trapped_chest");
        boolean isEnderChest = path.equals("block/ender_chest")
                || path.equals("item/ender_chest");
        boolean isConfiguredNostalgicChest = modelLocation.getNamespace().equals("nostalgic_tweaks")
                || (modelLocation.getNamespace().equals("minecraft")
                && ((isTrappedChest && CandyTweak.OLD_TRAPPED_CHEST.get())
                || (isEnderChest && CandyTweak.OLD_ENDER_CHEST.get())));
        if (!isConfiguredNostalgicChest) {
            return modelLocation;
        }

        String festivePath = switch (modelLocation.getPath()) {
            case "block/trapped_chest" -> "block/christmas_trapped_chest";
            case "block/trapped_chest_left" -> "block/christmas_trapped_chest_left";
            case "block/trapped_chest_right" -> "block/christmas_trapped_chest_right";
            case "block/ender_chest" -> "block/christmas_ender_chest";
            case "item/trapped_chest" -> "item/christmas_trapped_chest";
            case "item/ender_chest" -> "item/christmas_ender_chest";
            default -> null;
        };

        return festivePath == null
                ? modelLocation
                : new ResourceLocation("coraline_systems", festivePath);
    }
}
