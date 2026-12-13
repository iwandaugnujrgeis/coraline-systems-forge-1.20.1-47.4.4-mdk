package net.zharok01.coralinesystems.mixin.client;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.zharok01.coralinesystems.client.FestiveSeason;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChestRenderer.class)
public abstract class FestiveChestRendererMixin {

    @Shadow
    private boolean xmasTextures;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void coraline$extendFestiveChestTextures(BlockEntityRendererProvider.Context context, CallbackInfo ci) {
        this.xmasTextures = FestiveSeason.coraline$isActive();
    }
}
