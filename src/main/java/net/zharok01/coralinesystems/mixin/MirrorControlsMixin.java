package net.zharok01.coralinesystems.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.zharok01.coralinesystems.registry.CoralineEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Entity.class)
public class MirrorControlsMixin {

    @ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double coraline$mirrorTurn(double yRot) {
        return coraline$isMirrored() ? -yRot : yRot;
    }

    @ModifyVariable(method = "moveRelative", at = @At("HEAD"), argsOnly = true)
    private Vec3 coraline$mirrorStrafe(Vec3 relative) {
        return coraline$isMirrored() ? new Vec3(-relative.x, relative.y, relative.z) : relative;
    }

    @Unique
    private boolean coraline$isMirrored() {
        return (Object) this instanceof Player player && player.isLocalPlayer()
                && player.hasEffect(CoralineEffects.MIRRORED.get());
    }
}
