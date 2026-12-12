package net.zharok01.coralinesystems.worldgen.feature;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class MirrorDungeonFeature extends Feature<NoneFeatureConfiguration> {

    private static final int SURFACE_COVER = 4;

    public MirrorDungeonFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        BlockPos center = new BlockPos((origin.getX() & ~15) + 8, origin.getY(), (origin.getZ() & ~15) + 8);

        if (center.getX() <= MirrorDungeon.RADIUS + 1
                || center.getY() - MirrorDungeon.SLAB_THICKNESS <= level.getMinBuildHeight()) {
            return false;
        }

        int top = center.getY() + MirrorDungeon.OPEN_HEIGHT + MirrorDungeon.SLAB_THICKNESS;
        for (int offsetX = -MirrorDungeon.RADIUS; offsetX <= MirrorDungeon.RADIUS; offsetX += MirrorDungeon.RADIUS) {
            for (int offsetZ = -MirrorDungeon.RADIUS; offsetZ <= MirrorDungeon.RADIUS; offsetZ += MirrorDungeon.RADIUS) {
                if (top + SURFACE_COVER >= level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,
                        center.getX() + offsetX, center.getZ() + offsetZ)) {
                    return false;
                }
            }
        }

        MirrorDungeon.build(level, center);
        return true;
    }
}
