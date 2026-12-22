package net.zharok01.coralinesystems.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.zharok01.coralinesystems.CoralineSystems;
import net.zharok01.coralinesystems.client.texture.AtlasTaggedLoader;
import net.zharok01.coralinesystems.client.texture.CoralineTextureOmissionConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

@Mixin(SpriteResourceLoader.class)
public abstract class SpriteResourceLoaderMixin implements AtlasTaggedLoader {

    @Unique
    private ResourceLocation coraline$atlasId;

    @ModifyReturnValue(method = "load", at = @At("RETURN"))
    private static SpriteResourceLoader coraline$tagWithAtlasId(
            SpriteResourceLoader loader,
            ResourceManager resourceManager,
            ResourceLocation atlasId
    ) {
        ((AtlasTaggedLoader) loader).coraline$setAtlasId(atlasId);
        return loader;
    }

    @Override
    public void coraline$setAtlasId(ResourceLocation atlasId) {
        this.coraline$atlasId = atlasId;
    }

    @WrapOperation(
            method = "list",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;")
    )
    private Collection<SpriteSource.SpriteSupplier> coraline$dropOmittedSprites(
            Map<ResourceLocation, SpriteSource.SpriteSupplier> sprites,
            Operation<Collection<SpriteSource.SpriteSupplier>> original
    ) {
        Set<ResourceLocation> omittedSprites = CoralineTextureOmissionConfig.getOmittedSprites(this.coraline$atlasId);
        if (omittedSprites.isEmpty()) {
            return original.call(sprites);
        }

        Set<ResourceLocation> unmatchedSprites = new HashSet<>(omittedSprites);
        Iterator<Map.Entry<ResourceLocation, SpriteSource.SpriteSupplier>> iterator = sprites.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<ResourceLocation, SpriteSource.SpriteSupplier> entry = iterator.next();
            if (omittedSprites.contains(entry.getKey())) {
                entry.getValue().discard();
                iterator.remove();
                unmatchedSprites.remove(entry.getKey());
            }
        }

        int omittedCount = omittedSprites.size() - unmatchedSprites.size();
        if (omittedCount > 0) {
            CoralineSystems.LOGGER.info(
                    "Omitted {} sprites from atlas {} by client config",
                    omittedCount,
                    this.coraline$atlasId
            );
        }
        if (!unmatchedSprites.isEmpty()) {
            CoralineSystems.LOGGER.warn(
                    "{} configured sprites were not found in atlas {} (first 10): {}",
                    unmatchedSprites.size(),
                    this.coraline$atlasId,
                    unmatchedSprites.stream().limit(10).toList()
            );
        }

        return original.call(sprites);
    }
}
