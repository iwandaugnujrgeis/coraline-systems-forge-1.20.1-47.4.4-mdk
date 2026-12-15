package net.zharok01.coralinesystems.mixin.accessor;

import mod.bluestaggo.modernerbeta.api.level.chunk.ChunkProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ChunkProvider.class, remap = false)
public interface ChunkProviderSeedAccessor {

    @Accessor("seed")
    long coraline$getSeed();
}
