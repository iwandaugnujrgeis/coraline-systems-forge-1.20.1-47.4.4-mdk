package net.zharok01.coralinesystems.client.settings;

import com.mojang.serialization.Codec;
import net.minecraft.client.OptionInstance;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Arrays;

@OnlyIn(Dist.CLIENT)
public final class FadeEffectsSettings {

    @SuppressWarnings("null")
    public static final OptionInstance<FadeEffectsStatus> INSTANCE = new OptionInstance<>(
            "options.coraline_systems.fade_effects",
            OptionInstance.noTooltip(),
            (caption, value) -> Component.translatable(value.getKey()),
            new OptionInstance.Enum<>(
                    Arrays.asList(FadeEffectsStatus.values()),
                    Codec.INT.xmap(FadeEffectsStatus::byId, FadeEffectsStatus::getId)
            ),
            FadeEffectsStatus.ALL,
            value -> {}
    );

    private FadeEffectsSettings() {
    }
}
