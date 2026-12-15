package net.zharok01.coralinesystems.client.entity.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.caffeinemc.mods.sodium.api.memory.MemoryIntrinsics;
import net.caffeinemc.mods.sodium.api.util.ColorABGR;
import net.caffeinemc.mods.sodium.api.vertex.attributes.CommonVertexAttribute;
import net.caffeinemc.mods.sodium.api.vertex.attributes.common.ColorAttribute;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatDescription;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.zharok01.coralinesystems.mixin.accessor.CompositeRenderTypeAccess;
import net.zharok01.coralinesystems.mixin.accessor.CompositeStateAccess;
import net.zharok01.coralinesystems.mixin.accessor.EmptyTextureStateShardAccess;
import net.zharok01.coralinesystems.mixin.accessor.RenderStateShardAccessor;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.system.MemoryStack;

import javax.annotation.Nonnull;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

final class EntityFadeBufferSource implements MultiBufferSource {

    private static final Map<RenderType, Optional<FadeRenderTypes>> FADE_RENDER_TYPES = new WeakHashMap<>();
    private static final VertexConsumer DISCARD_CONSUMER = new DiscardConsumer();

    private final MultiBufferSource delegate;
    private final float alpha;
    private Pass pass = Pass.NORMAL;
    private final Set<RenderType> depthRenderTypes = new HashSet<>();

    EntityFadeBufferSource(MultiBufferSource delegate, float alpha) {
        this.delegate = delegate;
        this.alpha = alpha;
    }

    @SuppressWarnings("null")
    <E extends Entity> void coraline$renderWithDepthPrepass(
            EntityRenderer<? super E> renderer,
            E entity,
            float rotationYaw,
            float partialTicks,
            PoseStack poseStack,
            int packedLight
    ) {
        if (!(this.delegate instanceof MultiBufferSource.BufferSource buffers)) {
            renderer.render(entity, rotationYaw, partialTicks, poseStack, this, packedLight);
            return;
        }

        this.depthRenderTypes.clear();
        try {
            this.pass = Pass.DEPTH;
            renderer.render(entity, rotationYaw, partialTicks, poseStack, this, packedLight);
            for (RenderType renderType : this.depthRenderTypes) {
                buffers.endBatch(renderType);
            }

            this.pass = Pass.COLOR;
            renderer.render(entity, rotationYaw, partialTicks, poseStack, this, packedLight);
        } finally {
            this.pass = Pass.NORMAL;
            this.depthRenderTypes.clear();
        }
    }

    @Override
    // ASSUMPTION: Vanilla entity fragment shaders pass vertex-color alpha to the fragment output.
    @SuppressWarnings("null")
    public @Nonnull VertexConsumer getBuffer(@Nonnull RenderType renderType) {
        Optional<FadeRenderTypes> fadeRenderTypes = coraline$resolveFadeRenderTypes(renderType);
        if (this.pass == Pass.DEPTH) {
            if (fadeRenderTypes.isEmpty()) {
                return DISCARD_CONSUMER;
            }
            RenderType depthType = fadeRenderTypes.get().depth();
            this.depthRenderTypes.add(depthType);
            return this.delegate.getBuffer(depthType);
        }

        RenderType fadeRenderType = this.pass == Pass.COLOR && fadeRenderTypes.isPresent()
                ? fadeRenderTypes.get().color()
                : coraline$toFadeRenderType(renderType, fadeRenderTypes);
        return new FadeAlphaConsumer(this.delegate.getBuffer(fadeRenderType), this.alpha);
    }

    @SuppressWarnings("null")
    private static RenderType coraline$toFadeRenderType(
            RenderType renderType,
            Optional<FadeRenderTypes> fadeRenderTypes
    ) {
        if (renderType.format() == DefaultVertexFormat.BLOCK) {
            return RenderType.translucent();
        }
        return fadeRenderTypes.map(FadeRenderTypes::color).orElse(renderType);
    }

    @SuppressWarnings("null")
    private static Optional<FadeRenderTypes> coraline$resolveFadeRenderTypes(RenderType renderType) {
        if (renderType.format() != DefaultVertexFormat.NEW_ENTITY
                || !(renderType instanceof CompositeRenderTypeAccess composite)) {
            return Optional.empty();
        }

        return FADE_RENDER_TYPES.computeIfAbsent(renderType, key -> {
            CompositeStateAccess compositeState =
                    (CompositeStateAccess) (Object) composite.coraline$getState();
            Optional<ResourceLocation> texture =
                    ((EmptyTextureStateShardAccess) (Object) compositeState.coraline$getTextureState())
                            .coraline$cutoutTexture();

            if (texture.isEmpty() || !coraline$isSupportedOpaqueType(renderType, texture.get())) {
                return Optional.empty();
            }
            return Optional.of(coraline$createFadeRenderTypes(renderType, compositeState));
        });
    }

    @SuppressWarnings("null")
    private static boolean coraline$isSupportedOpaqueType(RenderType renderType, ResourceLocation texture) {
        return renderType == RenderType.entitySolid(texture)
                || renderType == RenderType.entityCutout(texture)
                || renderType == RenderType.entityCutoutNoCull(texture)
                || renderType == RenderType.entityCutoutNoCull(texture, false)
                || renderType == RenderType.entityCutoutNoCullZOffset(texture)
                || renderType == RenderType.entityCutoutNoCullZOffset(texture, false)
                || renderType == RenderType.entitySmoothCutout(texture)
                || renderType == RenderType.armorCutoutNoCull(texture);
    }

    @SuppressWarnings("null")
    private static FadeRenderTypes coraline$createFadeRenderTypes(
            RenderType original,
            CompositeStateAccess state
    ) {
        boolean affectsOutline = original.outline().isPresent();
        RenderType.CompositeState depthState = coraline$copyState(state)
                .setTransparencyState(RenderStateShardAccessor.coraline$getNoTransparency())
                .setWriteMaskState(RenderStateShardAccessor.coraline$getDepthWrite())
                .createCompositeState(affectsOutline);
        RenderType.CompositeState colorState = coraline$copyState(state)
                .setTransparencyState(RenderStateShardAccessor.coraline$getTranslucentTransparency())
                .setDepthTestState(RenderStateShardAccessor.coraline$getEqualDepthTest())
                .setWriteMaskState(RenderStateShardAccessor.coraline$getColorWrite())
                .createCompositeState(affectsOutline);

        return new FadeRenderTypes(
                coraline$createRenderType("depth", original, depthState, false),
                coraline$createRenderType("color", original, colorState, true)
        );
    }

    @SuppressWarnings("null")
    private static RenderType.CompositeState.CompositeStateBuilder coraline$copyState(CompositeStateAccess state) {
        return RenderType.CompositeState.builder()
                .setTextureState(state.coraline$getTextureState())
                .setShaderState(state.coraline$getShaderState())
                .setDepthTestState(state.coraline$getDepthTestState())
                .setCullState(state.coraline$getCullState())
                .setLightmapState(state.coraline$getLightmapState())
                .setOverlayState(state.coraline$getOverlayState())
                .setLayeringState(state.coraline$getLayeringState())
                .setOutputState(state.coraline$getOutputState())
                .setTexturingState(state.coraline$getTexturingState());
    }

    @SuppressWarnings("null")
    private static RenderType coraline$createRenderType(
            String pass,
            RenderType original,
            RenderType.CompositeState state,
            boolean sortOnUpload
    ) {
        return RenderType.create(
                "coraline_entity_fade_" + pass + "_" + Integer.toHexString(System.identityHashCode(original)),
                original.format(),
                original.mode(),
                original.bufferSize(),
                original.affectsCrumbling(),
                sortOnUpload,
                state
        );
    }

    private enum Pass {
        NORMAL,
        DEPTH,
        COLOR
    }

    private record FadeRenderTypes(RenderType depth, RenderType color) {
    }

    private record FadeAlphaConsumer(VertexConsumer delegate, float alpha)
            implements VertexConsumer, VertexBufferWriter {

        @Override
        public boolean canUseIntrinsics() {
            return this.delegate instanceof VertexBufferWriter writer && writer.canUseIntrinsics();
        }

        @Override
        public void push(
                MemoryStack stack,
                long pointer,
                int count,
                VertexFormatDescription format
        ) {
            if (!(this.delegate instanceof VertexBufferWriter writer) || !writer.canUseIntrinsics()) {
                throw new IllegalStateException("Embeddium vertex data was pushed through an unsupported entity fade consumer.");
            }

            int stride = format.stride();
            int byteLength = Math.multiplyExact(count, stride);
            long copy = stack.nmalloc(byteLength);
            MemoryIntrinsics.copyMemory(pointer, copy, byteLength);
            if (format.containsElement(CommonVertexAttribute.COLOR)) {
                int colorOffset = format.getElementOffset(CommonVertexAttribute.COLOR);
                for (int vertex = 0; vertex < count; vertex++) {
                    long colorPointer = copy + (long) vertex * stride + colorOffset;
                    int color = ColorAttribute.get(colorPointer);
                    int fadedAlpha = (int) (ColorABGR.unpackAlpha(color) * this.alpha);
                    ColorAttribute.set(colorPointer, ColorABGR.withAlpha(color, fadedAlpha));
                }
            }
            writer.push(stack, copy, count, format);
        }

        @Override
        public @NotNull VertexConsumer vertex(double x, double y, double z) {
            this.delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public @NotNull VertexConsumer color(int red, int green, int blue, int alpha) {
            this.delegate.color(red, green, blue, (int) (alpha * this.alpha));
            return this;
        }

        @Override
        public @NotNull VertexConsumer uv(float u, float v) {
            this.delegate.uv(u, v);
            return this;
        }

        @Override
        public @NotNull VertexConsumer overlayCoords(int u, int v) {
            this.delegate.overlayCoords(u, v);
            return this;
        }

        @Override
        public @NotNull VertexConsumer uv2(int u, int v) {
            this.delegate.uv2(u, v);
            return this;
        }

        @Override
        public @NotNull VertexConsumer normal(float x, float y, float z) {
            this.delegate.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            this.delegate.endVertex();
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            this.delegate.defaultColor(red, green, blue, (int) (alpha * this.alpha));
        }

        @Override
        public void unsetDefaultColor() {
            this.delegate.unsetDefaultColor();
        }
    }

    private static final class DiscardConsumer implements VertexConsumer {

        @Override
        public @NotNull VertexConsumer vertex(double x, double y, double z) {
            return this;
        }

        @Override
        public @NotNull VertexConsumer color(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public @NotNull VertexConsumer uv(float u, float v) {
            return this;
        }

        @Override
        public @NotNull VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public @NotNull VertexConsumer uv2(int u, int v) {
            return this;
        }

        @Override
        public @NotNull VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        @Override
        public void endVertex() {
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
        }

        @Override
        public void unsetDefaultColor() {
        }
    }
}
