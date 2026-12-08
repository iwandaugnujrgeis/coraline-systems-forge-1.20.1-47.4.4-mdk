package net.zharok01.coralinesystems.client.entity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.zharok01.coralinesystems.client.entity.render.monster.AlphaBufferSource;

import javax.annotation.Nonnull;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

public final class EntityFadeClientState {

    // ASSUMPTION: Half a second keeps entity transitions noticeable but brief.
    private static final long FADE_DURATION_NANOS = 500_000_000L;
    private static final long SPAWN_FADE_COMPLETE = Long.MIN_VALUE;
    private static final Map<Entity, Long> SPAWN_FADE_STARTS = new WeakHashMap<>();
    private static final Map<Entity, RemovedEntity> REMOVED_ENTITIES = new IdentityHashMap<>();

    private EntityFadeClientState() {
    }

    public static MultiBufferSource coraline$wrapBuffers(@Nonnull Entity entity, @Nonnull MultiBufferSource buffers) {
        if (entity instanceof LocalPlayer) {
            return buffers;
        }

        RemovedEntity removed = REMOVED_ENTITIES.get(entity);
        if (removed != null) {
            return new AlphaBufferSource(buffers, coraline$removedAlpha(removed));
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

        return new AlphaBufferSource(buffers, Math.max(0.0F, alpha));
    }

    public static void coraline$captureRemoval(ClientLevel level, Entity entity) {
        if (entity instanceof LocalPlayer || Minecraft.getInstance().level != level) {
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
