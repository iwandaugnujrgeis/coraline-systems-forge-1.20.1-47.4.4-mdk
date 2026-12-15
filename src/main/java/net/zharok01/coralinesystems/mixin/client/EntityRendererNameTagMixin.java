package net.zharok01.coralinesystems.mixin.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.ForgeHooksClient;
import net.zharok01.coralinesystems.registry.CoralineEffects;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererNameTagMixin {

    @Unique
    private static final int SEE_THROUGH_TEXT_ALPHA = 0x80;

    @Unique
    private static final float NAME_TAG_SCALE_MULTIPLIER = 1.2F;

    @Redirect(
            method = "renderNameTag",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/client/ForgeHooksClient;isNameplateInRenderDistance(Lnet/minecraft/world/entity/Entity;D)Z",
                    remap = false
            )
    )
    private boolean coraline$allowCustomNameTagAtAnyDistance(Entity entity, double squareDistance) {
        if (!(entity instanceof Player) && entity.hasCustomName()) {
            return true;
        }

        double adjustedSquareDistance = entity instanceof LivingEntity ? squareDistance * 0.25D : squareDistance;
        return ForgeHooksClient.isNameplateInRenderDistance(entity, adjustedSquareDistance);
    }

    @ModifyArgs(
            method = "renderNameTag",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"
            )
    )
    private void coraline$increaseNameTagScale(Args args, @Local(argsOnly = true) Entity entity) {
        boolean mirrored = entity instanceof LivingEntity livingEntity
                && livingEntity.hasEffect(CoralineEffects.MIRRORED.get());
        float horizontalScale = NAME_TAG_SCALE_MULTIPLIER * (mirrored ? -1.0F : 1.0F);
        args.set(0, (float) args.get(0) * horizontalScale);
        args.set(1, (float) args.get(1) * NAME_TAG_SCALE_MULTIPLIER);
        args.set(2, (float) args.get(2) * NAME_TAG_SCALE_MULTIPLIER);
    }

    @ModifyArgs(
            method = "renderNameTag",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I"
            )
    )
    private void coraline$increaseSeeThroughNameTagOpacity(Args args) {
        if (args.get(7) == Font.DisplayMode.SEE_THROUGH) {
            int textColor = args.get(3);
            args.set(3, (textColor & 0x00FFFFFF) | (SEE_THROUGH_TEXT_ALPHA << 24));
        }
    }
}