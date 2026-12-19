package net.zharok01.coralinesystems.mixin.compat.foglooksgoodnow;

import com.legacy.rediscovered.registry.RediscoveredDimensions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "birsy.foglooksgoodnow.client.FoggySkyRenderer", remap = false)
public abstract class FoggySkyRendererMixin {

    @WrapOperation(
            method = "renderSky",
            at = @At(
                    value = "INVOKE",
                    target = "Lbirsy/foglooksgoodnow/client/FogManager;shouldRenderCaveFog()Z",
                    remap = false
            ),
            remap = false,
            require = 1
    )
    private static boolean coraline$disableSkylandsCaveFogInSkyRenderer(Operation<Boolean> original) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null
                && minecraft.level.dimensionType().effectsLocation().equals(RediscoveredDimensions.skylandsKey().location())
                ? false
                : original.call();
    }
}
