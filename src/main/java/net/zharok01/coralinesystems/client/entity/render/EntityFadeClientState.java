package net.zharok01.coralinesystems.client.entity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.zharok01.coralinesystems.entity.EntitySpawnFadeAccess;
import net.zharok01.coralinesystems.util.interfaces.PigTntDuck;

import javax.annotation.Nonnull;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

public final class EntityFadeClientState {

    private static final long FADE_DURATION_NANOS = 500_000_000L;
    private static final long SPAWN_FADE_COMPLETE = Long.MIN_VALUE;
    private static final Map<Entity, Long> SPAWN_FADE_STARTS = new WeakHashMap<>();
    private static final Map<Entity, RemovedEntity> REMOVED_ENTITIES = new IdentityHashMap<>();

    private EntityFadeClientState() {
    }

    public static MultiBufferSource coraline$wrapBuffers(@Nonnull Entity entity, @Nonnull MultiBufferSource buffers) {
        if (entity instanceof ItemEntity itemEntity) {
            SPAWN_FADE_STARTS.remove(entity);
            int lifespan = itemEntity.lifespan;
            int age = itemEntity.getAge();
            if (lifespan <= 0 || age == -32768) {
                return buffers;
            }

            int fadeDuration = Math.max(1, lifespan / 5);
            float fadeProgress = (age + Minecraft.getInstance().getFrameTime() - (lifespan - fadeDuration))
                    / (float) fadeDuration;
            float alpha = 1.0F - Math.max(0.0F, Math.min(1.0F, fadeProgress));
            return alpha >= 1.0F ? buffers : new EntityFadeBufferSource(buffers, alpha);
        }

        if (entity instanceof LocalPlayer || entity instanceof Projectile || entity instanceof Boat
                || entity instanceof AbstractMinecart || entity instanceof FallingBlockEntity
                || entity instanceof PrimedTnt || entity instanceof LightningBolt
                || entity instanceof HangingEntity) {
            SPAWN_FADE_STARTS.remove(entity);
            return buffers;
        }

        RemovedEntity removed = REMOVED_ENTITIES.get(entity);
        if (removed != null) {
            return new EntityFadeBufferSource(buffers, coraline$removedAlpha(removed));
        }

        if (((EntitySpawnFadeAccess) entity).coraline$isSpawnFadeSuppressed()) {
            SPAWN_FADE_STARTS.put(entity, SPAWN_FADE_COMPLETE);
            return buffers;
        }

        long now = System.nanoTime();
        Long start = SPAWN_FADE_STARTS.get(entity);
        if (start == null) {
            start = now;
            SPAWN_FADE_STARTS.put(entity, start);
        } else if (start == SPAWN_FADE_COMPLETE) {
            return buffers;
        }

        float alpha = (float) (now - start) / FADE_DURATION_NANOS;
        if (alpha >= 1.0F) {
            SPAWN_FADE_STARTS.put(entity, SPAWN_FADE_COMPLETE);
            return buffers;
        }

        return new EntityFadeBufferSource(buffers, Math.max(0.0F, alpha));
    }

    @SuppressWarnings("null")
    public static <E extends Entity> void coraline$renderEntity(
            EntityRenderer<? super E> renderer,
            E entity,
            float rotationYaw,
            float partialTicks,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight
    ) {
        if (buffers instanceof EntityFadeBufferSource fadeBuffers) {
            fadeBuffers.coraline$renderWithDepthPrepass(
                    renderer,
                    entity,
                    rotationYaw,
                    partialTicks,
                    poseStack,
                    packedLight
            );
            return;
        }

        renderer.render(entity, rotationYaw, partialTicks, poseStack, buffers, packedLight);
    }

    public static void coraline$captureRemoval(ClientLevel level, Entity entity) {
        if (entity instanceof LocalPlayer || entity instanceof ItemEntity || entity instanceof Projectile
                || entity instanceof Boat || entity instanceof AbstractMinecart || entity instanceof FallingBlockEntity
                || entity instanceof PrimedTnt || entity instanceof HangingEntity
                || (entity instanceof Creeper creeper && creeper.getSwellDir() > 0
                && creeper.getSwelling(Minecraft.getInstance().getFrameTime()) >= 1.0F)
                || (entity instanceof PigTntDuck pigTnt && pigTnt.coraline$isTntPrimed())
                || Minecraft.getInstance().level != level) {
            SPAWN_FADE_STARTS.remove(entity);
            return;
        }

        long now = System.nanoTime();
        Long spawnStart = SPAWN_FADE_STARTS.remove(entity);
        float startAlpha = spawnStart == null || spawnStart == SPAWN_FADE_COMPLETE
                ? 1.0F
                : Math.max(0.0F, Math.min(1.0F, (float) (now - spawnStart) / FADE_DURATION_NANOS));
        REMOVED_ENTITIES.put(entity, new RemovedEntity(
                level,
                entity.getX(),
                entity.getY(),
                entity.getZ(),
                entity.getYRot(),
                Minecraft.getInstance().getFrameTime(),
                startAlpha,
                now
        ));
    }

    @SuppressWarnings("null")
    public static void coraline$renderRemovedEntities(@Nonnull PoseStack poseStack, Camera camera) {
        if (REMOVED_ENTITIES.isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            REMOVED_ENTITIES.clear();
            return;
        }

        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        long now = System.nanoTime();
        Iterator<Map.Entry<Entity, RemovedEntity>> iterator = REMOVED_ENTITIES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Entity, RemovedEntity> entry = iterator.next();
            Entity entity = entry.getKey();
            RemovedEntity removed = entry.getValue();
            if (removed.level() != level || now - removed.startNanos() >= FADE_DURATION_NANOS) {
                iterator.remove();
                continue;
            }

            if (removed.startAlpha() <= 0.0F) {
                continue;
            }

            double x = removed.x() - camera.getPosition().x;
            double y = removed.y() - camera.getPosition().y;
            double z = removed.z() - camera.getPosition().z;
            dispatcher.render(
                    entity,
                    x,
                    y,
                    z,
                    removed.yRot(),
                    removed.partialTick(),
                    poseStack,
                    buffers,
                    dispatcher.getPackedLightCoords(entity, removed.partialTick())
            );
        }
    }

    public static void coraline$clear() {
        SPAWN_FADE_STARTS.clear();
        REMOVED_ENTITIES.clear();
    }

    private static float coraline$removedAlpha(RemovedEntity removed) {
        float progress = (float) (System.nanoTime() - removed.startNanos()) / FADE_DURATION_NANOS;
        return removed.startAlpha() * (1.0F - Math.min(1.0F, progress));
    }

    private record RemovedEntity(ClientLevel level, double x, double y, double z, float yRot, float partialTick,
                                 float startAlpha, long startNanos) {
    }
}
