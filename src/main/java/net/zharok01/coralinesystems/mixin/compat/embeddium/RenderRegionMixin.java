package net.zharok01.coralinesystems.mixin.compat.embeddium;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import me.jellysquid.mods.sodium.client.gl.arena.staging.StagingBuffer;
import me.jellysquid.mods.sodium.client.gl.device.CommandList;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.region.RenderRegion;
import net.zharok01.coralinesystems.client.render.compat.embeddium.CoralineFadeRenderRegionAccess;
import net.zharok01.coralinesystems.client.settings.FadeEffectsSettings;
import net.zharok01.coralinesystems.client.settings.FadeEffectsStatus;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL31C;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderRegion.class, remap = false)
public abstract class RenderRegionMixin implements CoralineFadeRenderRegionAccess {

    @Unique private static final int SECTION_COUNT = 256;
    @Unique private static final int FADE_BUFFER_STRIDE = 16;
    @Unique private static final long FADE_DURATION_NANOS = 600_000_000L;
    @Unique private static final long MIN_FADE_UPDATE_INTERVAL_NANOS = 4_000_000L;
    @Unique private static final int FADE_UNIFORM_BINDING = 7;

    @Unique private final RenderSection[] coraline$trackedSections = new RenderSection[SECTION_COUNT];
    @Unique private final float[] coraline$fadeProgress = new float[SECTION_COUNT];
    @Unique private final long[] coraline$lastFadeUpdate = new long[SECTION_COUNT];
    @Unique private ByteBuffer coraline$fadeBufferData;
    @Unique private int coraline$fadeBuffer;
    @Unique private boolean coraline$fadeBufferDirty;

    @Shadow
    public abstract RenderSection getSection(int sectionIndex);

    @Inject(method = "<init>", at = @At("TAIL"))
    private void coraline$createFadeBuffer(int x, int y, int z, StagingBuffer stagingBuffer, CallbackInfo ci) {
        coraline$fadeBufferData = MemoryUtil.memCalloc(SECTION_COUNT * FADE_BUFFER_STRIDE).order(ByteOrder.nativeOrder());
        for (int sectionIndex = 0; sectionIndex < SECTION_COUNT; sectionIndex++) {
            coraline$fadeBufferData.putFloat(sectionIndex * FADE_BUFFER_STRIDE + 12, 1.0F);
        }

        coraline$fadeBuffer = GL15C.glGenBuffers();
        GL15C.glBindBuffer(GL31C.GL_UNIFORM_BUFFER, coraline$fadeBuffer);
        GL15C.glBufferData(GL31C.GL_UNIFORM_BUFFER, coraline$fadeBufferData, GL15C.GL_DYNAMIC_DRAW);
        GL15C.glBindBuffer(GL31C.GL_UNIFORM_BUFFER, 0);
        coraline$fadeBufferDirty = false;
    }

    @Inject(method = "delete", at = @At("TAIL"))
    private void coraline$deleteFadeBuffer(CommandList commandList, CallbackInfo ci) {
        GL15C.glDeleteBuffers(coraline$fadeBuffer);
        MemoryUtil.memFree(coraline$fadeBufferData);
    }

    @Override
    public void coraline$processFadeSection(int sectionIndex) {
        RenderSection section = getSection(sectionIndex);
        if (section == null) {
            return;
        }

        int fadeOffset = sectionIndex * FADE_BUFFER_STRIDE + 12;
        if (FadeEffectsSettings.INSTANCE.get() != FadeEffectsStatus.ALL) {
            coraline$trackedSections[sectionIndex] = section;
            coraline$fadeProgress[sectionIndex] = 1.0F;
            coraline$lastFadeUpdate[sectionIndex] = System.nanoTime();
            if (coraline$fadeBufferData.getFloat(fadeOffset) != 1.0F) {
                coraline$fadeBufferData.putFloat(fadeOffset, 1.0F);
                coraline$fadeBufferDirty = true;
            }
            return;
        }

        long now = System.nanoTime();
        if (coraline$trackedSections[sectionIndex] != section) {
            coraline$trackedSections[sectionIndex] = section;
            coraline$fadeProgress[sectionIndex] = 0.0F;
            coraline$lastFadeUpdate[sectionIndex] = now;
            coraline$fadeBufferData.putFloat(fadeOffset, 0.0F);
            coraline$fadeBufferDirty = true;
            return;
        }

        float progress = coraline$fadeProgress[sectionIndex];
        if (progress < 1.0F) {
            long elapsed = Math.max(0L, now - coraline$lastFadeUpdate[sectionIndex]);
            if (elapsed < MIN_FADE_UPDATE_INTERVAL_NANOS) {
                return;
            }

            coraline$lastFadeUpdate[sectionIndex] = now;
            progress = Math.min(1.0F, progress + elapsed / (float) FADE_DURATION_NANOS);
            coraline$fadeProgress[sectionIndex] = progress;
            coraline$fadeBufferData.putFloat(fadeOffset, progress);
            coraline$fadeBufferDirty = true;
        }
    }

    @Override
    public void coraline$bindFadeBuffer() {
        if (coraline$fadeBufferDirty) {
            GL15C.glBindBuffer(GL31C.GL_UNIFORM_BUFFER, coraline$fadeBuffer);
            GL15C.glBufferSubData(GL31C.GL_UNIFORM_BUFFER, 0L, coraline$fadeBufferData);
            GL15C.glBindBuffer(GL31C.GL_UNIFORM_BUFFER, 0);
            coraline$fadeBufferDirty = false;
        }

        GL30C.glBindBufferBase(GL31C.GL_UNIFORM_BUFFER, FADE_UNIFORM_BINDING, coraline$fadeBuffer);
    }
}
