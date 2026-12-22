package net.zharok01.coralinesystems.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.zharok01.coralinesystems.event.CentrifugeEvent;
import net.zharok01.coralinesystems.event.time.TimeAccelerationManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelWeatherAccelerationMixin {

    @Shadow(aliases = "advanceWeatherCycle")
    private void advanceWeatherCycle() {
        throw new AssertionError();
    }

    @Inject(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;advanceWeatherCycle()V",
                    shift = At.Shift.AFTER
            )
    )
    private void coraline$accelerateWeather(CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (!level.dimension().equals(Level.OVERWORLD)) {
            return;
        }

        TimeAccelerationManager manager = CentrifugeEvent.getManager();
        if (manager == null) {
            return;
        }

        for (long extraTick = 0; extraTick < manager.getExtraTicksThisTick(); extraTick++) {
            advanceWeatherCycle();
        }
    }
}
