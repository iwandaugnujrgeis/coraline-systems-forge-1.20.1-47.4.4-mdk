package net.zharok01.coralinesystems.worldgen.feature;

import com.mojang.serialization.Codec;
import javax.annotation.Nonnull;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class MirrorDungeonFeature extends Feature<NoneFeatureConfiguration> {

    private static final int REGION_CHUNKS = 14;
    private static final int SEPARATION_CHUNKS = 4;
    private static final float REGION_GENERATION_CHANCE = 0.902F;
    private static final int MIN_CENTER_Y = -36;
    private static final int MAX_CENTER_Y = 0;
    private static final long REGION_X_SALT = 341873128712L;
    private static final long REGION_Z_SALT = 132897987541L;
    private static final long FEATURE_SALT = 0x4D1A2206L;

    public MirrorDungeonFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(@Nonnull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        int foldedX = chunkX < 0 ? -1 - chunkX : chunkX;
        int foldedZ = chunkZ < 0 ? -1 - chunkZ : chunkZ;
        int regionX = foldedX / REGION_CHUNKS;
        int regionZ = foldedZ / REGION_CHUNKS;
        RandomSource random = RandomSource.create(
                level.getSeed() + regionX * REGION_X_SALT + regionZ * REGION_Z_SALT + FEATURE_SALT);

        int chosenX = regionX * REGION_CHUNKS + 1 + random.nextInt(REGION_CHUNKS - SEPARATION_CHUNKS);
        int chosenZ = regionZ * REGION_CHUNKS + 1 + random.nextInt(REGION_CHUNKS - SEPARATION_CHUNKS);
        int hiddenY = random.nextInt(MIN_CENTER_Y, MAX_CENTER_Y + 1);
        Direction.Axis reflectionAxis = random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;

        boolean isWorldGeneration = level instanceof WorldGenRegion;
        if (isWorldGeneration && (foldedX != chosenX || foldedZ != chosenZ)) {
            return false;
        }
        if (isWorldGeneration && random.nextFloat() >= REGION_GENERATION_CHANCE) {
            return false;
        }

        int foldedCenterX = foldedX * 16 + 8;
        int foldedCenterZ = foldedZ * 16 + 8;
        BlockPos center = new BlockPos(
                chunkX < 0 ? -1 - foldedCenterX : foldedCenterX,
                isWorldGeneration ? hiddenY : origin.getY(),
                chunkZ < 0 ? -1 - foldedCenterZ : foldedCenterZ);

        MirrorDungeon.build(level, center, reflectionAxis);
        return true;
    }
}
