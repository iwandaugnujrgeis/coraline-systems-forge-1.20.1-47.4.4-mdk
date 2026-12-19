package net.zharok01.coralinesystems.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.zharok01.coralinesystems.CoralineSystems;
import net.zharok01.coralinesystems.registry.CoralineBlocks;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = CoralineSystems.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MirrorReflectionRenderer {

    private static final boolean MIRROR_REFLECTION_ENABLED = false; // Disabled this for now, getting some framerate drop issues :(
    
    private static final int MIRROR_SCAN_RADIUS = 6;
    private static final int REFLECTION_DEPTH = 6;
    private static final double MIRROR_FACE_INSET = 2.0 / 16.0;
    private static final double MIRROR_OVERLAY_CLEARANCE = 0.001;
    private static final double FADE_START_DISTANCE = 4.0;
    private static final float REFLECTION_OPACITY = 0.5F;

    private static ShaderInstance coraline$reflectionShader;
    private static TextureTarget coraline$reflectionTarget;
    private static boolean coraline$renderingReflectionScene;

    private MirrorReflectionRenderer() {
    }

    @SubscribeEvent
    public static void coraline$registerShaders(RegisterShadersEvent event) throws IOException {
        if (!MIRROR_REFLECTION_ENABLED) {
            return;
        }
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), CoralineSystems.of("mirror_reflection"),
                        DefaultVertexFormat.POSITION_COLOR),
                shader -> coraline$reflectionShader = shader);
    }

    @SubscribeEvent
    public static void coraline$onClientSetup(FMLClientSetupEvent event) {
        if (!MIRROR_REFLECTION_ENABLED) {
            return;
        }
        event.enqueueWork(() -> MinecraftForge.EVENT_BUS.addListener(
                MirrorReflectionRenderer::coraline$onRenderLevelStage));
    }

    public static RenderTarget coraline$getActiveReflectionTarget() {
        return coraline$renderingReflectionScene ? coraline$reflectionTarget : null;
    }

    private static void coraline$onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (minecraft.level == null || player == null) {
            return;
        }

        Camera camera = event.getCamera();
        Vec3 fadeOrigin = player.getEyePosition(event.getPartialTick());
        Map<MirrorPlane, List<BlockPos>> surfaces = coraline$findVisibleSurfaces(
                minecraft.level, camera, event, fadeOrigin);

        for (Map.Entry<MirrorPlane, List<BlockPos>> entry : surfaces.entrySet()) {
            MirrorPlane plane = entry.getKey();
            List<BlockPos> mirrorBlocks = entry.getValue();
            List<SceneBlock> sceneBlocks = coraline$collectSceneBlocks(
                    minecraft.level, plane, mirrorBlocks);
            if (sceneBlocks.isEmpty()) {
                continue;
            }
            if (coraline$reflectionShader == null) {
                throw new IllegalStateException("Mirror reflection shader was not registered");
            }

            coraline$prepareReflectionTarget(minecraft.getMainRenderTarget());
            coraline$renderReflectionScene(
                    minecraft, minecraft.level, plane, sceneBlocks, camera, player,
                    event.getPartialTick());
            minecraft.getMainRenderTarget().bindWrite(true);
            coraline$renderMirrorFaces(
                    fadeOrigin, plane, mirrorBlocks, camera,
                    coraline$reflectionTarget);
        }
    }

    private static Map<MirrorPlane, List<BlockPos>> coraline$findVisibleSurfaces(
            ClientLevel level, Camera camera, RenderLevelStageEvent event, Vec3 playerPosition) {
        Map<MirrorPlane, List<BlockPos>> surfaces = new LinkedHashMap<>();
        BlockPos.MutableBlockPos scanPosition = new BlockPos.MutableBlockPos();
        Vec3 cameraPosition = camera.getPosition();
        int centerX = Mth.floor(playerPosition.x);
        int centerY = Mth.floor(playerPosition.y);
        int centerZ = Mth.floor(playerPosition.z);

        for (int x = centerX - MIRROR_SCAN_RADIUS; x <= centerX + MIRROR_SCAN_RADIUS; x++) {
            for (int y = centerY - MIRROR_SCAN_RADIUS; y <= centerY + MIRROR_SCAN_RADIUS; y++) {
                for (int z = centerZ - MIRROR_SCAN_RADIUS; z <= centerZ + MIRROR_SCAN_RADIUS; z++) {
                    scanPosition.set(x, y, z);
                    if (!level.hasChunkAt(scanPosition)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(scanPosition);
                    if (!state.is(CoralineBlocks.MIRROR.get())
                            || !event.getFrustum().isVisible(new AABB(scanPosition))) {
                        continue;
                    }

                    Direction.Axis portalAxis = state.getValue(BlockStateProperties.HORIZONTAL_AXIS);
                    Direction.Axis normalAxis = coraline$normalAxis(portalAxis);
                    int coordinate = normalAxis == Direction.Axis.X ? x : z;
                    double cameraCoordinate = normalAxis == Direction.Axis.X
                            ? cameraPosition.x
                            : cameraPosition.z;
                    int side = cameraCoordinate >= coordinate + 0.5 ? 1 : -1;
                    MirrorPlane plane = new MirrorPlane(normalAxis, coordinate, side);
                    double distance = coraline$distanceToMirror(
                            scanPosition, normalAxis, side, playerPosition);
                    if (distance >= MIRROR_SCAN_RADIUS) {
                        continue;
                    }
                    surfaces.computeIfAbsent(plane, ignored -> new ArrayList<>()).add(scanPosition.immutable());
                }
            }
        }
        return surfaces;
    }

    private static Direction.Axis coraline$normalAxis(Direction.Axis portalAxis) {
        return portalAxis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
    }

    private static double coraline$distanceToMirror(
            BlockPos pos, Direction.Axis axis, int side, Vec3 point) {
        double x = axis == Direction.Axis.X
                ? coraline$mirrorSurfacePosition(pos.getX(), side)
                : Mth.clamp(point.x, pos.getX(), pos.getX() + 1.0);
        double y = Mth.clamp(point.y, pos.getY(), pos.getY() + 1.0);
        double z = axis == Direction.Axis.Z
                ? coraline$mirrorSurfacePosition(pos.getZ(), side)
                : Mth.clamp(point.z, pos.getZ(), pos.getZ() + 1.0);
        return point.distanceTo(new Vec3(x, y, z));
    }

    private static double coraline$mirrorSurfacePosition(int blockCoordinate, int side) {
        return blockCoordinate + 0.5 + side * MIRROR_FACE_INSET;
    }

    private static double coraline$reflectionPlanePosition(MirrorPlane plane) {
        return coraline$mirrorSurfacePosition(plane.coordinate(), plane.side());
    }

    private static List<SceneBlock> coraline$collectSceneBlocks(
            ClientLevel level, MirrorPlane plane, List<BlockPos> mirrorBlocks) {
        int minimumY = mirrorBlocks.stream().mapToInt(BlockPos::getY).min().orElseThrow();
        int maximumY = mirrorBlocks.stream().mapToInt(BlockPos::getY).max().orElseThrow();
        int minimumTangent = mirrorBlocks.stream()
                .mapToInt(pos -> plane.axis() == Direction.Axis.X ? pos.getZ() : pos.getX())
                .min()
                .orElseThrow();
        int maximumTangent = mirrorBlocks.stream()
                .mapToInt(pos -> plane.axis() == Direction.Axis.X ? pos.getZ() : pos.getX())
                .max()
                .orElseThrow();
        int side = plane.side();
        int minimumX;
        int maximumX;
        int minimumZ;
        int maximumZ;
        if (plane.axis() == Direction.Axis.X) {
            minimumX = side > 0 ? plane.coordinate() : plane.coordinate() - REFLECTION_DEPTH;
            maximumX = side > 0 ? plane.coordinate() + REFLECTION_DEPTH : plane.coordinate();
            minimumZ = minimumTangent - REFLECTION_DEPTH;
            maximumZ = maximumTangent + REFLECTION_DEPTH;
        } else {
            minimumZ = side > 0 ? plane.coordinate() : plane.coordinate() - REFLECTION_DEPTH;
            maximumZ = side > 0 ? plane.coordinate() + REFLECTION_DEPTH : plane.coordinate();
            minimumX = minimumTangent - REFLECTION_DEPTH;
            maximumX = maximumTangent + REFLECTION_DEPTH;
        }
        minimumY -= REFLECTION_DEPTH;
        maximumY += REFLECTION_DEPTH;

        List<SceneBlock> blocks = new ArrayList<>();
        Map<ChunkPos, Map<BlockPos, ModelData>> modelDataByChunk = new HashMap<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minimumX; x <= maximumX; x++) {
            for (int y = minimumY; y <= maximumY; y++) {
                for (int z = minimumZ; z <= maximumZ; z++) {
                    pos.set(x, y, z);
                    if (!level.hasChunkAt(pos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.is(CoralineBlocks.MIRROR.get())) {
                        continue;
                    }

                    ChunkPos chunkPos = new ChunkPos(pos);
                    Map<BlockPos, ModelData> chunkModelData = modelDataByChunk.computeIfAbsent(
                            chunkPos, level.getModelDataManager()::getAt);
                    ModelData modelData = chunkModelData.get(pos);
                    blocks.add(new SceneBlock(pos.immutable(), state,
                            modelData == null ? ModelData.EMPTY : modelData));
                }
            }
        }
        return blocks;
    }

    private static void coraline$prepareReflectionTarget(RenderTarget mainTarget) {
        if (coraline$reflectionTarget == null) {
            coraline$reflectionTarget = new TextureTarget(
                    mainTarget.width, mainTarget.height, true, Minecraft.ON_OSX);
            coraline$reflectionTarget.setFilterMode(9729);
            coraline$reflectionTarget.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
        } else if (coraline$reflectionTarget.width != mainTarget.width
                || coraline$reflectionTarget.height != mainTarget.height) {
            coraline$reflectionTarget.resize(mainTarget.width, mainTarget.height, Minecraft.ON_OSX);
            coraline$reflectionTarget.setFilterMode(9729);
        }
    }

    private static void coraline$renderReflectionScene(
            Minecraft minecraft,
            ClientLevel level,
            MirrorPlane plane,
            List<SceneBlock> sceneBlocks,
            Camera camera,
            Entity viewerEntity,
            float partialTick) {
        TextureTarget target = coraline$reflectionTarget;
        target.bindWrite(true);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);

        PoseStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushPose();
        modelViewStack.setIdentity();
        RenderSystem.applyModelViewMatrix();
        Matrix4f originalProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting originalSorting = RenderSystem.getVertexSorting();
        coraline$renderingReflectionScene = true;

        try {
            Matrix3f viewRotation = new Matrix3f(RenderSystem.getInverseViewRotationMatrix()).invert();
            boolean axisX = plane.axis() == Direction.Axis.X;
            Vector3f clipNormal = viewRotation.transform(new Vector3f(
                    axisX ? -plane.side() : 0.0F,
                    0.0F,
                    axisX ? 0.0F : -plane.side()));
            double cameraAxis = axisX ? camera.getPosition().x : camera.getPosition().z;
            Vector4f clipPlane = new Vector4f(
                    clipNormal,
                    (float) (plane.side() * (coraline$reflectionPlanePosition(plane) - cameraAxis)));
            Vector4f farCorner = new Vector4f(
                    Math.signum(clipPlane.x),
                    Math.signum(clipPlane.y),
                    1.0F,
                    1.0F);
            new Matrix4f(originalProjection).invert().transform(farCorner);
            // ASSUMPTION: the active world projection is perspective, as in the normal GameRenderer camera pass.
            float clipPlaneDot = clipPlane.dot(farCorner);
            if (!Float.isFinite(clipPlaneDot) || clipPlaneDot <= 1.0E-6F) {
                throw new IllegalStateException("Unable to clip the mirror plane against the active projection");
            }
            float clipScale = 2.0F / clipPlaneDot;
            Matrix4f obliqueProjection = new Matrix4f(originalProjection)
                    .m02(clipScale * clipPlane.x - originalProjection.m03())
                    .m12(clipScale * clipPlane.y - originalProjection.m13())
                    .m22(clipScale * clipPlane.z - originalProjection.m23())
                    .m32(clipScale * clipPlane.w - originalProjection.m33());
            RenderSystem.setProjectionMatrix(obliqueProjection, originalSorting);

            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            PoseStack cameraPose = coraline$createCameraPose(camera);
            ReflectionBufferSource buffers = new ReflectionBufferSource();
            BlockRenderDispatcher blockRenderer = minecraft.getBlockRenderer();

            for (RenderType renderType : RenderType.chunkBufferLayers()) {
                if (Minecraft.useShaderTransparency()
                        && (renderType == RenderType.translucent() || renderType == RenderType.tripwire())) {
                    continue;
                }

                for (SceneBlock sceneBlock : sceneBlocks) {
                    BlockState state = sceneBlock.state();
                    if (state.getRenderShape() != RenderShape.MODEL
                            || !ItemBlockRenderTypes.getRenderLayers(state).contains(renderType)) {
                        continue;
                    }
                    coraline$applyReflectedBlockPose(
                            cameraPose, plane, sceneBlock.pos(), camera.getPosition());
                    blockRenderer.renderBatched(
                            state,
                            sceneBlock.pos(),
                            level,
                            cameraPose,
                            buffers.getBuffer(renderType),
                            true,
                            RandomSource.create(state.getSeed(sceneBlock.pos())),
                            sceneBlock.modelData(),
                            renderType);
                    cameraPose.popPose();
                }
                buffers.coraline$endBatch(renderType);
                coraline$renderFluids(minecraft, level, plane, sceneBlocks, renderType, camera, buffers);
            }

            // ASSUMPTION: Fabulous transparency uses a separate target this scratch pass cannot composite.
            if (!Minecraft.useShaderTransparency()) {
                coraline$renderEntities(
                        minecraft, level, plane, sceneBlocks, camera, viewerEntity,
                        partialTick, cameraPose, buffers);
                coraline$renderBlockEntities(
                        minecraft, level, plane, sceneBlocks, camera, partialTick, cameraPose, buffers);
            }
            buffers.coraline$endBatch();
        } finally {
            coraline$renderingReflectionScene = false;
            RenderSystem.setProjectionMatrix(originalProjection, originalSorting);
            modelViewStack.popPose();
            RenderSystem.applyModelViewMatrix();
            minecraft.getMainRenderTarget().bindWrite(true);
        }
    }

    private static PoseStack coraline$createCameraPose(Camera camera) {
        Matrix3f cameraRotation = new Matrix3f(RenderSystem.getInverseViewRotationMatrix()).invert();
        PoseStack poseStack = new PoseStack();
        poseStack.mulPoseMatrix(new Matrix4f().set(cameraRotation));
        poseStack.last().normal().set(cameraRotation);
        return poseStack;
    }

    private static void coraline$applyReflectedBlockPose(
            PoseStack poseStack, MirrorPlane plane, BlockPos pos, Vec3 cameraPosition) {
        poseStack.pushPose();
        double reflectedX = pos.getX();
        double reflectedZ = pos.getZ();
        if (plane.axis() == Direction.Axis.X) {
            reflectedX = 2.0 * coraline$reflectionPlanePosition(plane) - pos.getX();
        } else {
            reflectedZ = 2.0 * coraline$reflectionPlanePosition(plane) - pos.getZ();
        }

        poseStack.translate(
                reflectedX - cameraPosition.x,
                pos.getY() - cameraPosition.y,
                reflectedZ - cameraPosition.z);
        poseStack.mulPoseMatrix(new Matrix4f().scaling(
                plane.axis() == Direction.Axis.X ? -1.0F : 1.0F,
                1.0F,
                plane.axis() == Direction.Axis.Z ? -1.0F : 1.0F));
    }

    private static void coraline$renderFluids(
            Minecraft minecraft,
            ClientLevel level,
            MirrorPlane plane,
            List<SceneBlock> sceneBlocks,
            RenderType renderType,
            Camera camera,
            ReflectionBufferSource buffers) {
        for (SceneBlock sceneBlock : sceneBlocks) {
            FluidState fluidState = sceneBlock.state().getFluidState();
            if (fluidState.isEmpty() || ItemBlockRenderTypes.getRenderLayer(fluidState) != renderType) {
                continue;
            }

            BlockPos pos = sceneBlock.pos();
            BlockPos sectionOrigin = new BlockPos(pos.getX() & -16, pos.getY() & -16, pos.getZ() & -16);
            PoseStack modelViewStack = RenderSystem.getModelViewStack();
            modelViewStack.pushPose();
            modelViewStack.setIdentity();
            Matrix3f cameraRotation = new Matrix3f(RenderSystem.getInverseViewRotationMatrix()).invert();
            modelViewStack.mulPoseMatrix(new Matrix4f().set(cameraRotation));
            Vec3 cameraPosition = camera.getPosition();
            modelViewStack.translate(-cameraPosition.x, -cameraPosition.y, -cameraPosition.z);
            double planePosition = coraline$reflectionPlanePosition(plane);
            if (plane.axis() == Direction.Axis.X) {
                modelViewStack.translate(2.0 * planePosition, 0.0, 0.0);
                modelViewStack.mulPoseMatrix(new Matrix4f().scaling(-1.0F, 1.0F, 1.0F));
            } else {
                modelViewStack.translate(0.0, 0.0, 2.0 * planePosition);
                modelViewStack.mulPoseMatrix(new Matrix4f().scaling(1.0F, 1.0F, -1.0F));
            }
            modelViewStack.translate(sectionOrigin.getX(), sectionOrigin.getY(), sectionOrigin.getZ());
            RenderSystem.applyModelViewMatrix();

            BufferBuilder builder = new BufferBuilder(renderType.bufferSize());
            builder.begin(renderType.mode(), renderType.format());
            minecraft.getBlockRenderer().renderLiquid(
                    pos, level, builder, sceneBlock.state(), fluidState);
            buffers.coraline$drawBuffer(renderType, builder);

            modelViewStack.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private static void coraline$renderEntities(
            Minecraft minecraft,
            ClientLevel level,
            MirrorPlane plane,
            List<SceneBlock> sceneBlocks,
            Camera camera,
            Entity viewerEntity,
            float partialTick,
            PoseStack poseStack,
            ReflectionBufferSource buffers) {
        AABB sceneBounds = coraline$sceneBounds(sceneBlocks);
        AABB entitySearchBounds = sceneBounds.inflate(REFLECTION_DEPTH, 0.0, REFLECTION_DEPTH);
        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        dispatcher.prepare(level, camera, viewerEntity);
        Vec3 cameraPosition = camera.getPosition();
        double planePosition = coraline$reflectionPlanePosition(plane);
        int viewerSide = plane.side();

        for (Entity entity : level.entitiesForRendering()) {
            if (entity != viewerEntity && !entitySearchBounds.intersects(entity.getBoundingBox())) {
                continue;
            }
            AABB entityBounds = entity.getBoundingBox();
            double minimumAxis = plane.axis() == Direction.Axis.X ? entityBounds.minX : entityBounds.minZ;
            double maximumAxis = plane.axis() == Direction.Axis.X ? entityBounds.maxX : entityBounds.maxZ;
            double nearestSceneDepth = viewerSide > 0.0
                    ? Math.max(0.0, minimumAxis - planePosition)
                    : Math.max(0.0, planePosition - maximumAxis);
            double farthestSceneDepth = viewerSide > 0.0
                    ? maximumAxis - planePosition
                    : planePosition - minimumAxis;
            if (farthestSceneDepth <= 0.0 || nearestSceneDepth > REFLECTION_DEPTH) {
                continue;
            }

            double x = Mth.lerp(partialTick, entity.xOld, entity.getX());
            double y = Mth.lerp(partialTick, entity.yOld, entity.getY());
            double z = Mth.lerp(partialTick, entity.zOld, entity.getZ());
            Vec3 reflectedPosition = coraline$reflectPosition(new Vec3(x, y, z), plane);
            poseStack.pushPose();
            poseStack.translate(
                    reflectedPosition.x - cameraPosition.x,
                    reflectedPosition.y - cameraPosition.y,
                    reflectedPosition.z - cameraPosition.z);
            coraline$applyReflectionScale(poseStack, plane);
            dispatcher.render(
                    entity,
                    0.0,
                    0.0,
                    0.0,
                    Mth.lerp(partialTick, entity.yRotO, entity.getYRot()),
                    partialTick,
                    poseStack,
                    buffers,
                    dispatcher.getPackedLightCoords(entity, partialTick));
            poseStack.popPose();
        }
    }

    private static void coraline$renderBlockEntities(
            Minecraft minecraft,
            ClientLevel level,
            MirrorPlane plane,
            List<SceneBlock> sceneBlocks,
            Camera camera,
            float partialTick,
            PoseStack poseStack,
            ReflectionBufferSource buffers) {
        BlockEntityRenderDispatcher dispatcher = minecraft.getBlockEntityRenderDispatcher();
        dispatcher.prepare(level, camera, minecraft.hitResult);
        Vec3 cameraPosition = camera.getPosition();

        for (SceneBlock sceneBlock : sceneBlocks) {
            var blockEntity = level.getBlockEntity(sceneBlock.pos());
            if (blockEntity == null) {
                continue;
            }

            Vec3 reflectedPosition = coraline$reflectPosition(
                    Vec3.atLowerCornerOf(sceneBlock.pos()), plane);
            poseStack.pushPose();
            poseStack.translate(
                    reflectedPosition.x - cameraPosition.x,
                    reflectedPosition.y - cameraPosition.y,
                    reflectedPosition.z - cameraPosition.z);
            coraline$applyReflectionScale(poseStack, plane);
            dispatcher.render(blockEntity, partialTick, poseStack, buffers);
            poseStack.popPose();
        }
    }

    private static void coraline$applyReflectionScale(PoseStack poseStack, MirrorPlane plane) {
        poseStack.mulPoseMatrix(new Matrix4f().scaling(
                plane.axis() == Direction.Axis.X ? -1.0F : 1.0F,
                1.0F,
                plane.axis() == Direction.Axis.Z ? -1.0F : 1.0F));
    }

    private static Vec3 coraline$reflectPosition(Vec3 position, MirrorPlane plane) {
        double planePosition = coraline$reflectionPlanePosition(plane);
        return plane.axis() == Direction.Axis.X
                ? new Vec3(2.0 * planePosition - position.x, position.y, position.z)
                : new Vec3(position.x, position.y, 2.0 * planePosition - position.z);
    }

    private static AABB coraline$sceneBounds(List<SceneBlock> sceneBlocks) {
        int minimumX = sceneBlocks.stream().mapToInt(block -> block.pos().getX()).min().orElseThrow();
        int minimumY = sceneBlocks.stream().mapToInt(block -> block.pos().getY()).min().orElseThrow();
        int minimumZ = sceneBlocks.stream().mapToInt(block -> block.pos().getZ()).min().orElseThrow();
        int maximumX = sceneBlocks.stream().mapToInt(block -> block.pos().getX()).max().orElseThrow();
        int maximumY = sceneBlocks.stream().mapToInt(block -> block.pos().getY()).max().orElseThrow();
        int maximumZ = sceneBlocks.stream().mapToInt(block -> block.pos().getZ()).max().orElseThrow();
        return new AABB(minimumX, minimumY, minimumZ, maximumX + 1.0, maximumY + 1.0, maximumZ + 1.0);
    }

    private static void coraline$renderMirrorFaces(
            Vec3 playerPosition,
            MirrorPlane plane,
            List<BlockPos> mirrorBlocks,
            Camera camera,
            TextureTarget reflectionTarget) {
        int previousTexture = RenderSystem.getShaderTexture(0);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ZERO,
                GlStateManager.DestFactor.ONE);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, REFLECTION_OPACITY);
        RenderSystem.setShader(() -> coraline$reflectionShader);
        RenderSystem.setShaderTexture(0, reflectionTarget.getColorTextureId());

        Matrix3f viewRotation = new Matrix3f(RenderSystem.getInverseViewRotationMatrix()).invert();
        Vec3 cameraPosition = camera.getPosition();
        coraline$reflectionShader.safeGetUniform("GameTime").set(RenderSystem.getShaderGameTime());
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (BlockPos pos : mirrorBlocks) {
            double distance = coraline$distanceToMirror(
                    pos, plane.axis(), plane.side(), playerPosition);
            float fade = coraline$fade(distance);
            if (fade <= 0.0F) {
                continue;
            }

            double surfaceCoordinate = coraline$reflectionPlanePosition(plane);
            double drawCoordinate = surfaceCoordinate + plane.side() * MIRROR_OVERLAY_CLEARANCE;
            if (plane.axis() == Direction.Axis.X) {
                coraline$addMirrorQuad(
                        buffer, pos, drawCoordinate, viewRotation, cameraPosition, fade, true);
            } else {
                coraline$addMirrorQuad(
                        buffer, pos, drawCoordinate, viewRotation, cameraPosition, fade, false);
            }
        }

        tesselator.end();
        ShaderInstance resetShader = GameRenderer.getPositionShader();
        resetShader.apply();
        resetShader.clear();
        RenderSystem.setShaderTexture(0, previousTexture);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static float coraline$fade(double distance) {
        double progress = Mth.clamp(
                (distance - FADE_START_DISTANCE) / (MIRROR_SCAN_RADIUS - FADE_START_DISTANCE), 0.0, 1.0);
        return (float)(1.0 - progress * progress * (3.0 - 2.0 * progress));
    }

    private static void coraline$addMirrorQuad(
            BufferBuilder buffer,
            BlockPos pos,
            double drawCoordinate,
            Matrix3f viewRotation,
            Vec3 cameraPosition,
            float fade,
            boolean axisX) {
        if (axisX) {
            coraline$addMirrorVertex(
                    buffer, drawCoordinate, pos.getY(), pos.getZ(), viewRotation, cameraPosition, fade);
            coraline$addMirrorVertex(
                    buffer, drawCoordinate, pos.getY(), pos.getZ() + 1.0, viewRotation, cameraPosition, fade);
            coraline$addMirrorVertex(
                    buffer, drawCoordinate, pos.getY() + 1.0, pos.getZ() + 1.0,
                    viewRotation, cameraPosition, fade);
            coraline$addMirrorVertex(
                    buffer, drawCoordinate, pos.getY() + 1.0, pos.getZ(), viewRotation, cameraPosition, fade);
        } else {
            coraline$addMirrorVertex(
                    buffer, pos.getX(), pos.getY(), drawCoordinate, viewRotation, cameraPosition, fade);
            coraline$addMirrorVertex(
                    buffer, pos.getX() + 1.0, pos.getY(), drawCoordinate, viewRotation, cameraPosition, fade);
            coraline$addMirrorVertex(
                    buffer, pos.getX() + 1.0, pos.getY() + 1.0, drawCoordinate,
                    viewRotation, cameraPosition, fade);
            coraline$addMirrorVertex(
                    buffer, pos.getX(), pos.getY() + 1.0, drawCoordinate, viewRotation, cameraPosition, fade);
        }
    }

    private static void coraline$addMirrorVertex(
            BufferBuilder buffer,
            double drawX,
            double drawY,
            double drawZ,
            Matrix3f viewRotation,
            Vec3 cameraPosition,
            float fade) {
        Vector3f viewPosition = new Vector3f(
                (float)(drawX - cameraPosition.x),
                (float)(drawY - cameraPosition.y),
                (float)(drawZ - cameraPosition.z));
        viewRotation.transform(viewPosition);
        buffer.vertex(viewPosition.x(), viewPosition.y(), viewPosition.z())
                .color(255, 255, 255, Mth.floor(fade * 255.0F))
                .endVertex();
    }

    private static final class ReflectionBufferSource implements MultiBufferSource {
        private final Map<RenderType, BufferBuilder> coraline$builders = new LinkedHashMap<>();

        @Override
        public VertexConsumer getBuffer(RenderType renderType) {
            BufferBuilder builder = this.coraline$builders.computeIfAbsent(
                    renderType, type -> new BufferBuilder(type.bufferSize()));
            if (!builder.building()) {
                builder.begin(renderType.mode(), renderType.format());
            }
            return builder;
        }

        private void coraline$endBatch(RenderType renderType) {
            BufferBuilder builder = this.coraline$builders.remove(renderType);
            if (builder != null && builder.building()) {
                this.coraline$drawBuffer(renderType, builder);
            }
        }

        private void coraline$endBatch() {
            for (Map.Entry<RenderType, BufferBuilder> entry : new ArrayList<>(this.coraline$builders.entrySet())) {
                this.coraline$endBatch(entry.getKey());
            }
        }

        private void coraline$drawBuffer(RenderType renderType, BufferBuilder builder) {
            BufferBuilder.RenderedBuffer renderedBuffer = builder.end();
            renderType.setupRenderState();
            try {
                RenderSystem.disableCull();
                BufferUploader.drawWithShader(renderedBuffer);
            } finally {
                renderType.clearRenderState();
            }
        }
    }

    private record MirrorPlane(Direction.Axis axis, int coordinate, int side) {
    }

    private record SceneBlock(BlockPos pos, BlockState state, ModelData modelData) {
    }
}
