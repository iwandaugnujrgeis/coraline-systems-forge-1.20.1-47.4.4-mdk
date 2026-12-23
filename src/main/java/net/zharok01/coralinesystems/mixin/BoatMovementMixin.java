package net.zharok01.coralinesystems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Boat.class)
public abstract class BoatMovementMixin {

    @Unique private static final float BOAT_SPEED_SCALE = 0.85F;
    // ASSUMPTION: The speed cap is the equilibrium from scaled vanilla thrust and water friction.
    @Unique private static final double BOAT_WATER_FRICTION = 0.9D;
    @Unique private static final double FULL_SPEED_BREAK_RATIO = 0.9D;
    @Unique private static final double MAX_HORIZONTAL_SPEED =
            0.04D * BOAT_SPEED_SCALE / (1.0D - BOAT_WATER_FRICTION);
    @Unique private static final double FULL_SPEED_BREAK_THRESHOLD =
            MAX_HORIZONTAL_SPEED * FULL_SPEED_BREAK_RATIO;
    @Unique private static final double COLLISION_PROBE_DISTANCE = 0.01D;

    @ModifyConstant(method = "controlBoat", constant = @Constant(floatValue = 0.04F))
    private float coraline$slowForwardThrust(float thrust) {
        return thrust * BOAT_SPEED_SCALE;
    }

    @ModifyConstant(method = "controlBoat", constant = @Constant(floatValue = 0.005F, ordinal = 0))
    private float coraline$slowSteeringThrust(float thrust) {
        return thrust * BOAT_SPEED_SCALE;
    }

    @ModifyConstant(method = "controlBoat", constant = @Constant(floatValue = 0.005F, ordinal = 1))
    private float coraline$slowReverseThrust(float thrust) {
        return thrust * BOAT_SPEED_SCALE;
    }

    @Inject(method = "getMaxPassengers", at = @At("RETURN"), cancellable = true)
    private void coraline$limitPassengers(CallbackInfoReturnable<Integer> callbackInfo) {
        callbackInfo.setReturnValue(1);
    }

    @Inject(method = "getPassengersRidingOffset", at = @At("HEAD"), cancellable = true)
    private void coraline$useOldPassengerHeight(CallbackInfoReturnable<Double> callbackInfo) {
        callbackInfo.setReturnValue(0.0D);
    }

    @Inject(method = "getSinglePassengerXOffset", at = @At("HEAD"), cancellable = true)
    private void coraline$useOldPassengerSeatPosition(CallbackInfoReturnable<Float> callbackInfo) {
        callbackInfo.setReturnValue(-0.4F);
    }

    @WrapOperation(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/vehicle/Boat;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"
            )
    )
    @SuppressWarnings("null")
    private void coraline$breakOnFastFullBlockImpact(
            Boat boat,
            MoverType moverType,
            Vec3 movement,
            Operation<Void> original
    ) {
        original.call(boat, moverType, movement);
        if (boat.level().isClientSide || !boat.horizontalCollision
                || Math.hypot(movement.x, movement.z) < FULL_SPEED_BREAK_THRESHOLD
                || !coraline$hasFullBlockImpact(boat, movement)) {
            return;
        }

        boat.kill();
        if (boat.level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            for (int plankIndex = 0; plankIndex < 3; plankIndex++) {
                boat.spawnAtLocation(boat.getVariant().getPlanks());
            }
            for (int stickIndex = 0; stickIndex < 2; stickIndex++) {
                boat.spawnAtLocation(Items.STICK);
            }
        }
    }

    @Unique
    @SuppressWarnings("null")
    private static boolean coraline$hasFullBlockImpact(Boat boat, Vec3 movement) {
        AABB impactBounds = boat.getBoundingBox().move(
                Math.signum(movement.x) * COLLISION_PROBE_DISTANCE,
                0.0D,
                Math.signum(movement.z) * COLLISION_PROBE_DISTANCE
        );
        BlockPos min = BlockPos.containing(impactBounds.minX, impactBounds.minY, impactBounds.minZ);
        BlockPos max = BlockPos.containing(
                Math.nextDown(impactBounds.maxX),
                Math.nextDown(impactBounds.maxY),
                Math.nextDown(impactBounds.maxZ)
        );
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int y = min.getY(); y <= max.getY(); y++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    pos.set(x, y, z);
                    BlockState state = boat.level().getBlockState(pos);
                    if (state.is(Blocks.LILY_PAD) || !state.isCollisionShapeFullBlock(boat.level(), pos)) {
                        continue;
                    }

                    AABB blockBounds = state.getCollisionShape(boat.level(), pos).bounds()
                            .move(x, y, z);
                    if (impactBounds.intersects(blockBounds)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }
}
