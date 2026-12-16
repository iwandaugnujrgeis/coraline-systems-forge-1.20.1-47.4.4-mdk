package net.zharok01.coralinesystems.client;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.zharok01.coralinesystems.CoralineSystems;

import java.time.LocalDate;
import java.time.Month;
import java.util.Map;

@Mod.EventBusSubscriber(modid = CoralineSystems.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class FestiveSeason {

    private static final ResourceLocation FESTIVE_SACK_MODEL =
            new ResourceLocation(CoralineSystems.MOD_ID, "block/sack_christmas");

    private FestiveSeason() {
    }

    public static boolean coraline$isActive() {
        LocalDate today = LocalDate.now();
        return (today.getMonth() == Month.DECEMBER && today.getDayOfMonth() >= 10) // TODO: Bring back 20
                || (today.getMonth() == Month.JANUARY && today.getDayOfMonth() <= 10);
    }

    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(FESTIVE_SACK_MODEL);
    }

    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        if (!coraline$isActive()) {
            return;
        }

        BakedModel festiveModel = event.getModels().get(FESTIVE_SACK_MODEL);
        if (festiveModel == null) {
            throw new IllegalStateException("Festive sack model was not baked: " + FESTIVE_SACK_MODEL);
        }

        int replacedModels = 0;
        for (Map.Entry<ResourceLocation, BakedModel> entry : event.getModels().entrySet()) {
            ResourceLocation location = entry.getKey();
            if (location instanceof ModelResourceLocation modelLocation
                    && modelLocation.getNamespace().equals("supplementaries")
                    && modelLocation.getPath().equals("sack")) {
                entry.setValue(festiveModel);
                replacedModels++;
            }
        }

        if (replacedModels == 0) {
            CoralineSystems.LOGGER.warn("Could not find baked Supplementaries sack models to replace for festive season");
        }
    }
}
