package net.zharok01.coralinesystems.entity.ai;

import com.github.alexthe666.alexsmobs.entity.EntityBlueJay;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.zharok01.coralinesystems.util.helper.EatItemsHelper;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

public class BlueJayEatItemsGoal extends Goal {

    private static final double SEARCH_RADIUS = 16.0D;
    private static final double EAT_REACH_SQ = 1.0D;
    private static final double GIVE_UP_DISTANCE_SQ = 256.0D;
    private static final double WALK_DISTANCE_SQ = 64.0D;

    private final EntityBlueJay blueJay;
    private ItemEntity targetItem;
    private int eatCooldown;
    private int biteDelay;
    private int pathRecalcTicks;

    public BlueJayEatItemsGoal(EntityBlueJay blueJay) {
        this.blueJay = blueJay;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.blueJay.isPassenger() || this.blueJay.isVehicle() || this.blueJay.getTarget() != null) return false;
        if (!this.blueJay.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) return false;

        if (this.eatCooldown > 0) {
            this.eatCooldown--;
            return false;
        }

        List<ItemEntity> items = this.blueJay.level().getEntitiesOfClass(
                ItemEntity.class,
                this.blueJay.getBoundingBox().inflate(SEARCH_RADIUS),
                item -> item.tickCount > 40 && this.blueJay.canTargetItem(item.getItem()));
        items.sort(Comparator.comparingDouble(this.blueJay::distanceToSqr));
        if (items.isEmpty()) return false;

        this.targetItem = items.get(0);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.blueJay.isPassenger() || this.blueJay.isVehicle() || this.blueJay.getTarget() != null) return false;
        return this.targetItem != null
                && this.targetItem.isAlive()
                && this.blueJay.distanceToSqr(this.targetItem) < GIVE_UP_DISTANCE_SQ;
    }

    @Override
    public void start() {
        this.pathRecalcTicks = 0;
        this.blueJay.setItemFlag(true);
    }

    @Override
    public void stop() {
        this.targetItem = null;
        this.blueJay.getNavigation().stop();
        this.blueJay.setItemFlag(false);
        this.eatCooldown = reducedTickDelay(EatItemsHelper.COOLDOWN_TICKS);
    }

    @Override
    public void tick() {
        if (this.targetItem == null || !this.targetItem.isAlive()) return;

        this.blueJay.getLookControl().setLookAt(this.targetItem, 10.0F, (float) this.blueJay.getMaxHeadXRot());

        if (this.biteDelay > 0) this.biteDelay--;

        double distanceToItem = this.blueJay.distanceToSqr(this.targetItem);
        if (distanceToItem < EAT_REACH_SQ) {
            if (this.biteDelay == 0) {
                this.blueJay.onGetItem(this.targetItem);
                EatItemsHelper.eatOne(this.blueJay, this.targetItem, SoundEvents.GENERIC_EAT);
                this.blueJay.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                this.blueJay.peck();
                this.biteDelay = EatItemsHelper.BITE_DELAY_TICKS;
            }
        } else if (distanceToItem <= WALK_DISTANCE_SQ && !this.blueJay.isFlying()) {
            if (--this.pathRecalcTicks <= 0) {
                this.pathRecalcTicks = this.adjustedTickDelay(10);
                this.blueJay.getNavigation().moveTo(this.targetItem, 1.0D);
            }
        } else {
            double dx = this.blueJay.getX() - this.targetItem.getX();
            double dz = this.blueJay.getZ() - this.targetItem.getZ();
            float horizontalDistance = Mth.sqrt((float) (dx * dx + dz * dz));
            double hoverHeight = horizontalDistance < 5.0F ? 0.0D : 1.8D;

            this.blueJay.setFlying(true);
            this.blueJay.getMoveControl().setWantedPosition(
                    this.targetItem.getX(),
                    this.targetItem.getY() + hoverHeight,
                    this.targetItem.getZ(),
                    1.0D);
        }
    }
}
