package net.zharok01.coralinesystems.entity.ai;

import com.github.alexthe666.alexsmobs.entity.EntityShoebill;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.zharok01.coralinesystems.util.helper.EatItemsHelper;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

public class ShoebillEatItemsGoal extends Goal {

    private static final double SEARCH_RADIUS = 9.0D;
    private static final double EAT_REACH_SQ = 2.0D;
    private static final double GIVE_UP_DISTANCE_SQ = 256.0D;

    private final EntityShoebill shoebill;
    private ItemEntity targetItem;
    private int eatCooldown;
    private int biteDelay;
    private int pathRecalcTicks;

    public ShoebillEatItemsGoal(EntityShoebill shoebill) {
        this.shoebill = shoebill;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.eatCooldown > 0) {
            this.eatCooldown--;
            return false;
        }

        List<ItemEntity> items = this.shoebill.level().getEntitiesOfClass(
                ItemEntity.class,
                this.shoebill.getBoundingBox().inflate(SEARCH_RADIUS),
                item -> item.tickCount > 10 && this.shoebill.canTargetItem(item.getItem()));
        items.sort(Comparator.comparingDouble(this.shoebill::distanceToSqr));
        if (items.isEmpty()) return false;

        this.targetItem = items.get(0);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return this.targetItem != null
                && this.targetItem.isAlive()
                && this.shoebill.canTargetItem(this.targetItem.getItem())
                && this.shoebill.distanceToSqr(this.targetItem) < GIVE_UP_DISTANCE_SQ;
    }

    @Override
    public void start() {
        this.pathRecalcTicks = 0;
    }

    @Override
    public void stop() {
        this.targetItem = null;
        this.shoebill.getNavigation().stop();
        this.eatCooldown = reducedTickDelay(EatItemsHelper.COOLDOWN_TICKS);
    }

    @Override
    public void tick() {
        if (this.targetItem == null || !this.targetItem.isAlive()) return;

        this.shoebill.getLookControl().setLookAt(this.targetItem, 10.0F, (float) this.shoebill.getMaxHeadXRot());

        if (this.biteDelay > 0) this.biteDelay--;

        if (this.shoebill.distanceToSqr(this.targetItem) < EAT_REACH_SQ) {
            if (this.biteDelay == 0) {
                this.shoebill.onGetItem(this.targetItem);
                EatItemsHelper.coraline$eatOneWithoutSound(this.shoebill, this.targetItem);
                this.biteDelay = EatItemsHelper.BITE_DELAY_TICKS;
            }
        } else if (--this.pathRecalcTicks <= 0) {
            this.pathRecalcTicks = this.adjustedTickDelay(10);
            this.shoebill.getNavigation().moveTo(this.targetItem, 1.0D);
        }
    }
}
