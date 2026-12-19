package net.zharok01.coralinesystems.mixin.compat.rediscovered;

import com.legacy.rediscovered.block.RubyEyeBlock;
import javax.annotation.Nonnull;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RubyEyeBlock.class, remap = false)
public abstract class RubyEyeBlockMixin {

    @Inject(method = "m_6807_", at = @At("HEAD"), cancellable = true)
    private void coraline$preventSkylandsPortalInOverworld(
            BlockState state,
            Level level,
            @Nonnull BlockPos pos,
            BlockState oldState,
            boolean movedByPiston,
            CallbackInfo ci
    ) {
        if (level.dimension() == Level.OVERWORLD) {
            level.removeBlock(pos, false);
            ci.cancel();
        }
    }
}
