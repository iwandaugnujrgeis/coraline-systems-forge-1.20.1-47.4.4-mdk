package net.zharok01.coralinesystems.worldgen.feature.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
@SuppressWarnings("null")
public record BeachConfiguration(@Nonnull BlockState block, @Nonnull IntProvider radius) implements FeatureConfiguration {
    public static final Codec<BeachConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockState.CODEC.fieldOf("block").forGetter(BeachConfiguration::block),
            IntProvider.codec(1, 16).fieldOf("radius").forGetter(BeachConfiguration::radius)
    ).apply(instance, BeachConfiguration::new));
}
