package net.zharok01.coralinesystems.mixin.client;

import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BoatModel.class)
public abstract class BoatModelMixin {

    @Inject(method = "createBodyModel", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings("null")
    private static void coraline$createOldBoatModel(CallbackInfoReturnable<LayerDefinition> callbackInfo) {
        MeshDefinition meshDefinition = new MeshDefinition();
        PartDefinition root = meshDefinition.getRoot();
        root.addOrReplaceChild(
                "bottom",
                CubeListBuilder.create().texOffs(0, 8).addBox(-12.0F, -8.0F, -3.0F, 24.0F, 16.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, (float) (Math.PI / 2.0F), 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
                "back",
                coraline$sideCube(),
                PartPose.offsetAndRotation(-11.0F, 4.0F, 0.0F, 0.0F, (float) (Math.PI * 1.5F), 0.0F)
        );
        root.addOrReplaceChild(
                "front",
                coraline$sideCube(),
                PartPose.offsetAndRotation(11.0F, 4.0F, 0.0F, 0.0F, (float) (Math.PI / 2.0F), 0.0F)
        );
        root.addOrReplaceChild(
                "right",
                coraline$sideCube(),
                PartPose.offsetAndRotation(0.0F, 4.0F, -9.0F, 0.0F, (float) Math.PI, 0.0F)
        );
        root.addOrReplaceChild(
                "left",
                coraline$sideCube(),
                PartPose.offset(0.0F, 4.0F, 9.0F)
        );
        root.addOrReplaceChild("left_paddle", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_paddle", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild(
                "water_patch",
                CubeListBuilder.create().texOffs(0, 8).addBox(-12.0F, -8.0F, -3.0F, 24.0F, 16.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, (float) (Math.PI / 2.0F), 0.0F, 0.0F)
        );
        callbackInfo.setReturnValue(LayerDefinition.create(meshDefinition, 64, 32));
    }

    @Unique
    @SuppressWarnings("null")
    private static CubeListBuilder coraline$sideCube() {
        return CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-10.0F, -7.0F, -1.0F, 20.0F, 6.0F, 2.0F);
    }
}
