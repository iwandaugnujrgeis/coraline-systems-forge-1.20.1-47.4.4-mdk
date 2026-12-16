package net.zharok01.coralinesystems.worldgen.feature;

import com.mojang.serialization.Codec;
import java.util.Random;
import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import mod.bluestaggo.modernerbeta.util.noise.SimplexNoise;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.material.Fluids;
import net.zharok01.coralinesystems.worldgen.feature.config.LargeLakeConfiguration;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
@SuppressWarnings("null")
public class LargeLakeFeature extends Feature<LargeLakeConfiguration> {

    private static final int LAKE_GRID_SPACING = 160;
    private static final int MAX_LAKE_RADIUS = 40;
    private static final int MIN_ELEVATION_ABOVE_SEA_LEVEL = 8;
    private static final int MIN_SURFACE_DROP = 2;
    private static final int SURFACE_DROP_VARIATION = 4;
    private static final int MIN_EDGE_DEPTH = 1;
    private static final int BASE_EDGE_DEPTH = 2;
    private static final double RADIUS_VARIATION = 0.05;
    private static final double SHAPE_NOISE_SCALE = 0.025;
    private static final double SHAPE_DETAIL_NOISE_SCALE = 0.075;
    private static final double SHAPE_NOISE_WEIGHT = 0.07;
    private static final double SHAPE_DETAIL_WEIGHT = 0.025;
    private static final double FLOOR_NOISE_SCALE = 0.035;
    private static final double FLOOR_DETAIL_NOISE_SCALE = 0.09;
    private static final double FLOOR_NOISE_AMPLITUDE = 2.5;
    private static final long LAKE_NOISE_SEED_SALT = 0x3C6EF372FE94F82BL;
    private static final long GRID_SEED_SALT = 0xA54FF53A5F1D36F1L;
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();

    public LargeLakeFeature(Codec<LargeLakeConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(@Nonnull FeaturePlaceContext<LargeLakeConfiguration> context) {
        WorldGenLevel level = context.level();
        LargeLakeConfiguration config = context.config();
        BlockPos origin = context.origin();
        int chunkStartX = origin.getX() & ~15;
        int chunkStartZ = origin.getZ() & ~15;
        int chunkEndX = chunkStartX + 15;
        int chunkEndZ = chunkStartZ + 15;
        int minCellX = Math.floorDiv(chunkStartX - MAX_LAKE_RADIUS, LAKE_GRID_SPACING);
        int maxCellX = Math.floorDiv(chunkEndX + MAX_LAKE_RADIUS, LAKE_GRID_SPACING);
        int minCellZ = Math.floorDiv(chunkStartZ - MAX_LAKE_RADIUS, LAKE_GRID_SPACING);
        int maxCellZ = Math.floorDiv(chunkEndZ + MAX_LAKE_RADIUS, LAKE_GRID_SPACING);
        boolean placedAny = false;

        for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
            for (int cellZ = minCellZ; cellZ <= maxCellZ; cellZ++) {
                long lakeSeed = coraline$lakeSeed(level.getSeed(), cellX, cellZ);
                RandomSource lakeRandom = RandomSource.create(lakeSeed);
                if (lakeRandom.nextInt(config.spawnChance()) != 0) {
                    continue;
                }

                int centerX = cellX * LAKE_GRID_SPACING + LAKE_GRID_SPACING / 2
                        + lakeRandom.nextInt(-20, 21);
                int centerZ = cellZ * LAKE_GRID_SPACING + LAKE_GRID_SPACING / 2
                        + lakeRandom.nextInt(-20, 21);
                if (centerX + MAX_LAKE_RADIUS < chunkStartX || centerX - MAX_LAKE_RADIUS > chunkEndX
                        || centerZ + MAX_LAKE_RADIUS < chunkStartZ || centerZ - MAX_LAKE_RADIUS > chunkEndZ) {
                    continue;
                }

                BlockPos centerSurface = new BlockPos(
                        centerX,
                        level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, centerX, centerZ),
                        centerZ
                );
                if (level.getBiome(centerSurface).is(BiomeTags.IS_OCEAN)
                        || level.getBiome(centerSurface).is(BiomeTags.IS_RIVER)) {
                    continue;
                }

                int radius = config.radius().sample(lakeRandom);
                double radiusX = radius * (1.0 + lakeRandom.nextDouble() * RADIUS_VARIATION * 2.0 - RADIUS_VARIATION);
                double radiusZ = radius * (1.0 + lakeRandom.nextDouble() * RADIUS_VARIATION * 2.0 - RADIUS_VARIATION);
                int surfaceY = centerSurface.getY() - 1;
                int waterY = surfaceY - MIN_SURFACE_DROP - lakeRandom.nextInt(SURFACE_DROP_VARIATION + 1);
                if (waterY < level.getSeaLevel() + MIN_ELEVATION_ABOVE_SEA_LEVEL
                        || waterY >= level.getMaxBuildHeight() - 1) {
                    continue;
                }

                int depth = config.depth().sample(lakeRandom);
                SimplexNoise lakeNoise = new SimplexNoise(new Random(lakeSeed ^ LAKE_NOISE_SEED_SALT));
                for (int x = chunkStartX; x <= chunkEndX; x++) {
                    for (int z = chunkStartZ; z <= chunkEndZ; z++) {
                        double offsetX = (x + 0.5 - centerX) / radiusX;
                        double offsetZ = (z + 0.5 - centerZ) / radiusZ;
                        double distance = Math.sqrt(offsetX * offsetX + offsetZ * offsetZ);
                        double shapeNoise = lakeNoise.sample(x, z, SHAPE_NOISE_SCALE, SHAPE_NOISE_SCALE);
                        double detailNoise = lakeNoise.sample(
                                x,
                                z,
                                SHAPE_DETAIL_NOISE_SCALE,
                                SHAPE_DETAIL_NOISE_SCALE
                        );
                        double edge = 1.0 + shapeNoise * SHAPE_NOISE_WEIGHT
                                + detailNoise * SHAPE_DETAIL_WEIGHT;
                        if (distance > edge) {
                            continue;
                        }

                        double floorNoise = lakeNoise.sample(x, z, FLOOR_NOISE_SCALE, FLOOR_NOISE_SCALE) * 0.7
                                + lakeNoise.sample(
                                        x,
                                        z,
                                        FLOOR_DETAIL_NOISE_SCALE,
                                        FLOOR_DETAIL_NOISE_SCALE
                                ) * 0.3;
                        double basinShape = Math.sqrt(Math.max(0.0, 1.0 - (distance / edge) * (distance / edge)));
                        int floorDepth = Math.max(
                                MIN_EDGE_DEPTH,
                                BASE_EDGE_DEPTH + (int) Math.round(depth * basinShape + floorNoise * FLOOR_NOISE_AMPLITUDE)
                        );
                        int floorY = Math.max(level.getMinBuildHeight(), waterY - floorDepth);
                        int columnSurfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                        int fillStartY = Math.max(
                                level.getMinBuildHeight(),
                                Math.min(floorY, columnSurfaceY) + 1
                        );
                        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, fillStartY, z);
                        for (int y = fillStartY; y <= waterY; y++) {
                            pos.setY(y);
                            BlockState state = level.getBlockState(pos);
                            if (this.coraline$canReplace(state) && level.setBlock(pos, WATER, 2)) {
                                placedAny = true;
                            }
                        }

                        BlockPos surfaceWater = new BlockPos(x, waterY, z);
                        if (level.getBlockState(surfaceWater).is(Blocks.WATER)) {
                            level.scheduleTick(surfaceWater, Fluids.WATER, 1);
                        }
                    }
                }
            }
        }

        return placedAny;
    }

    private boolean coraline$canReplace(BlockState state) {
        return !state.is(BlockTags.FEATURES_CANNOT_REPLACE)
                && (state.isAir()
                || state.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES)
                || state.getFluidState().is(FluidTags.WATER));
    }

    private static long coraline$lakeSeed(long worldSeed, int cellX, int cellZ) {
        long seed = worldSeed ^ GRID_SEED_SALT;
        seed ^= (long) cellX * 341873128712L;
        seed ^= (long) cellZ * 132897987541L;
        seed = (seed ^ (seed >>> 30)) * 0xBF58476D1CE4E5B9L;
        seed = (seed ^ (seed >>> 27)) * 0x94D049BB133111EBL;
        return seed ^ (seed >>> 31);
    }
}
