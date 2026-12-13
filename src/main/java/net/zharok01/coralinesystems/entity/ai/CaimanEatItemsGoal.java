package net.zharok01.coralinesystems.entity.ai;

import com.github.alexthe666.alexsmobs.entity.EntityCaiman;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodProperties;
import net.zharok01.coralinesystems.util.helper.EatItemsHelper;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

public class CaimanEatItemsGoal extends Goal {

    private static final double SEARCH_RADIUS = 10.0D;
    private static final double EAT_REACH_SQ = 2.25D;
    private static final double GIVE_UP_DISTANCE_SQ = 144.0D;

    private final EntityCaiman caiman;
    private ItemEntity targetItem;
    private int eatCooldown;
    private int biteDelay;
    private int pathRecalcTicks;

    public CaimanEatItemsGoal(EntityCaiman caiman) {
        this.caiman = caiman;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.caiman.isSitting() || this.caiman.getTarget() != null) return false;

        if (this.eatCooldown > 0) {
            this.eatCooldown--;
            return false;
        }

        List<ItemEntity> items = this.caiman.level().getEntitiesOfClass(
                ItemEntity.class,
                this.caiman.getBoundingBox().inflate(SEARCH_RADIUS),
                this::coraline$isMeat);
        items.sort(Comparator.comparingDouble(this.caiman::distanceToSqr));
        if (items.isEmpty()) return false;

        this.targetItem = items.get(0);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.caiman.isSitting() || this.caiman.getTarget() != null) return false;
        return this.targetItem != null
                && this.targetItem.isAlive()
                && this.coraline$isMeat(this.targetItem)
                && this.caiman.distanceToSqr(this.targetItem) < GIVE_UP_DISTANCE_SQ;
    }

    @Override
    public void start() {
        this.pathRecalcTicks = 0;
    }

    @Override
    public void stop() {
        this.targetItem = null;
        this.caiman.getNavigation().stop();
        this.eatCooldown = reducedTickDelay(EatItemsHelper.COOLDOWN_TICKS);
    }

    @Override
    public void tick() {
        if (this.targetItem == null || !this.targetItem.isAlive()) return;

        this.caiman.getLookControl().setLookAt(this.targetItem, 10.0F, (float) this.caiman.getMaxHeadXRot());

        if (this.biteDelay > 0) this.biteDelay--;

        if (this.caiman.distanceToSqr(this.targetItem) < EAT_REACH_SQ) {
            if (this.biteDelay == 0) {
                FoodProperties food = this.targetItem.getItem().getFoodProperties(this.caiman);
                if (food == null || !food.isMeat()) return;

                EatItemsHelper.eatOne(this.caiman, this.targetItem, SoundEvents.GENERIC_EAT);
                this.caiman.heal(food.getNutrition());
                this.biteDelay = EatItemsHelper.BITE_DELAY_TICKS;
            }
        } else if (--this.pathRecalcTicks <= 0) {
            this.pathRecalcTicks = this.adjustedTickDelay(10);
            this.caiman.getNavigation().moveTo(this.targetItem, 1.0D);
        }
    }

    private boolean coraline$isMeat(ItemEntity item) {
        FoodProperties food = item.getItem().getFoodProperties(this.caiman);
        return food != null && food.isMeat();
    }
}
