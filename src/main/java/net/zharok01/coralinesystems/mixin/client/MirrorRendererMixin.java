package net.zharok01.coralinesystems.mixin.client;

import com.google.gson.JsonSyntaxException;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.server.packs.resources.ResourceManager;
import net.zharok01.coralinesystems.CoralineSystems;
import net.zharok01.coralinesystems.registry.CoralineEffects;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;

@Mixin(GameRenderer.class)
public class MirrorRendererMixin {

    @Shadow @Final Minecraft minecraft;
    @Shadow @Final private ResourceManager resourceManager;

    @Unique private PostChain coraline$mirrorChain;
    @Unique private boolean coraline$chainFailed;

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V", shift = At.Shift.AFTER))
    private void coraline$flipScreen(float partialTicks, long nanoTime, boolean renderLevel, CallbackInfo callbackInfo) {
        if (this.minecraft.player == null
                || !this.minecraft.player.hasEffect(CoralineEffects.MIRRORED.get())) {
            return;
        }
        if (this.coraline$mirrorChain == null) {
            if (this.coraline$chainFailed) {
                return;
            }
            try {
                this.coraline$mirrorChain = new PostChain(this.minecraft.getTextureManager(), this.resourceManager,
                        this.minecraft.getMainRenderTarget(), CoralineSystems.of("shaders/post/mirror.json"));
                this.coraline$mirrorChain.resize(this.minecraft.getWindow().getWidth(),
                        this.minecraft.getWindow().getHeight());
            } catch (IOException | JsonSyntaxException exception) {
                CoralineSystems.LOGGER.warn("Failed to load the mirror shader", exception);
                this.coraline$chainFailed = true;
                return;
            }
        }
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();
        this.coraline$mirrorChain.process(partialTicks);
    }

    @Inject(method = "resize", at = @At("TAIL"))
    private void coraline$resizeMirror(int width, int height, CallbackInfo callbackInfo) {
        if (this.coraline$mirrorChain != null) {
            this.coraline$mirrorChain.resize(width, height);
        }
    }
}
