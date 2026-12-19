package net.zharok01.coralinesystems.client.fog;

import com.legacy.rediscovered.registry.RediscoveredDimensions;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.zharok01.coralinesystems.CoralineSystems;
import net.zharok01.coralinesystems.registry.CoralineParticles;

@Mod.EventBusSubscriber(modid = CoralineSystems.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class VoidFogEvents {

    private static final int VOID_FOG_START_Y = -35;
    private static final int PARTICLE_RADIUS = 16;
    private static final int PARTICLE_SPAWN_ATTEMPTS = 1000;
    private static final int PARTICLE_VERTICAL_CHANCE = 8;
    private static final int PARTICLE_LAYER_TOP_EXTENSION = 15;
    private static final int PARTICLE_MAX_RELATIVE_Y = PARTICLE_VERTICAL_CHANCE - 2;
    private static final int PARTICLE_LAYER_TOP_RELATIVE_Y = PARTICLE_MAX_RELATIVE_Y + PARTICLE_LAYER_TOP_EXTENSION;
    private static final float PARTICLE_BASE_SPAWN_CHANCE = (PARTICLE_VERTICAL_CHANCE - 1.0F) / PARTICLE_VERTICAL_CHANCE;
    private static final float PARTICLE_DENSITY_EXPONENT = 3.0F;
    private static final float VOID_FOG_DISTANCE_SCALE = 0.0578F;
    private static final float VOID_FOG_COLOR_FLOOR = 0.0064F;
    private static final RandomSource PARTICLE_RANDOM = RandomSource.create();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void coraline$applyVoidFogColor(ViewportEvent.ComputeFogColor event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || coraline$isSkylands(level) || !level.dimension().equals(Level.OVERWORLD)
                || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }

        float intensity = coraline$getVoidFogIntensity(level, event.getCamera().getPosition().y);
        event.setRed(Mth.lerp(intensity, event.getRed(), VOID_FOG_COLOR_FLOOR));
        event.setGreen(Mth.lerp(intensity, event.getGreen(), VOID_FOG_COLOR_FLOOR));
        event.setBlue(Mth.lerp(intensity, event.getBlue(), VOID_FOG_COLOR_FLOOR));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void coraline$applyVoidFogDistance(ViewportEvent.RenderFog event) {
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN || event.getType() != FogType.NONE) {
            return;
        }

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || coraline$isSkylands(level) || !level.dimension().equals(Level.OVERWORLD)) {
            return;
        }

        float intensity = coraline$getVoidFogIntensity(level, event.getCamera().getPosition().y);
        if (intensity <= 0.0F) {
            return;
        }

        float distanceScale = Mth.lerp(intensity, 1.0F, VOID_FOG_DISTANCE_SCALE);
        float currentStart = Math.min(event.getNearPlaneDistance(), RenderSystem.getShaderFogStart());
        float currentEnd = Math.min(event.getFarPlaneDistance(), RenderSystem.getShaderFogEnd());
        float fogStart = currentStart * distanceScale;
        float fogEnd = currentEnd * distanceScale;

        event.setNearPlaneDistance(fogStart);
        event.setFarPlaneDistance(fogEnd);
        event.setCanceled(true);
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
    }

    @SuppressWarnings("null")
    @SubscribeEvent
    public static void coraline$spawnVoidParticles(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        LocalPlayer player = minecraft.player;
        if (minecraft.isPaused() || level == null || player == null || coraline$isSkylands(level)
                || !level.dimension().equals(Level.OVERWORLD)) {
            return;
        }

        int minBuildHeight = level.getMinBuildHeight();
        if (Mth.floor(player.getY()) - (PARTICLE_RADIUS - 1)
                > minBuildHeight + PARTICLE_LAYER_TOP_RELATIVE_Y) {
            return;
        }

        for (int attempt = 0; attempt < PARTICLE_SPAWN_ATTEMPTS; attempt++) {
            int x = Mth.floor(player.getX()) + PARTICLE_RANDOM.nextInt(PARTICLE_RADIUS) - PARTICLE_RANDOM.nextInt(PARTICLE_RADIUS);
            int y = Mth.floor(player.getY()) + PARTICLE_RANDOM.nextInt(PARTICLE_RADIUS) - PARTICLE_RANDOM.nextInt(PARTICLE_RADIUS);
            int z = Mth.floor(player.getZ()) + PARTICLE_RANDOM.nextInt(PARTICLE_RADIUS) - PARTICLE_RANDOM.nextInt(PARTICLE_RADIUS);
            int relativeY = y - minBuildHeight;
            if (relativeY < 0 || relativeY > PARTICLE_LAYER_TOP_RELATIVE_Y) {
                continue;
            }

            float heightRatio = relativeY / (float) PARTICLE_LAYER_TOP_RELATIVE_Y;
            float spawnChance = PARTICLE_BASE_SPAWN_CHANCE
                    * (float) Math.exp(-PARTICLE_DENSITY_EXPONENT * heightRatio);
            if (PARTICLE_RANDOM.nextFloat() >= spawnChance) {
                continue;
            }

            BlockPos particlePosition = new BlockPos(x, y, z);
            if (!level.isLoaded(particlePosition)
                    || !level.getBlockState(particlePosition).isAir()
                    || !level.getFluidState(particlePosition).isEmpty()) {
                continue;
            }

            level.addParticle(
                    CoralineParticles.VOID_AURA.get(),
                    x + PARTICLE_RANDOM.nextFloat(),
                    y + PARTICLE_RANDOM.nextFloat(),
                    z + PARTICLE_RANDOM.nextFloat(),
                    0.0D,
                    0.0D,
                    0.0D
            );
        }
    }

    private static float coraline$getVoidFogIntensity(ClientLevel level, double cameraY) {
        int minBuildHeight = level.getMinBuildHeight();
        if (minBuildHeight >= VOID_FOG_START_Y) {
            return 0.0F;
        }

        return Mth.clamp((float) ((VOID_FOG_START_Y - cameraY) / (VOID_FOG_START_Y - minBuildHeight)), 0.0F, 1.0F);
    }

    private static boolean coraline$isSkylands(ClientLevel level) {
        return level.dimensionType().effectsLocation().equals(RediscoveredDimensions.skylandsKey().location());
    }
}
