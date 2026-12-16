package net.zharok01.coralinesystems.worldgen.feature.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

public record LargeLakeConfiguration(IntProvider radius, IntProvider depth, int spawnChance)
        implements FeatureConfiguration {
    public static final Codec<LargeLakeConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            IntProvider.codec(30, 34).fieldOf("radius").forGetter(LargeLakeConfiguration::radius),
            IntProvider.codec(6, 14).fieldOf("depth").forGetter(LargeLakeConfiguration::depth),
            Codec.intRange(1, 128).fieldOf("spawn_chance").forGetter(LargeLakeConfiguration::spawnChance)
    ).apply(instance, LargeLakeConfiguration::new));
}
