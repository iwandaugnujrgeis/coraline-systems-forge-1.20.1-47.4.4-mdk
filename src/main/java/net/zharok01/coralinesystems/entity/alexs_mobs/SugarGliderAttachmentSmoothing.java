package net.zharok01.coralinesystems.entity.alexs_mobs;

import net.minecraft.core.Direction;

public interface SugarGliderAttachmentSmoothing {
    Direction coraline$getPreviousAttachmentFacing();

    float coraline$getAttachmentTransitionProgress(float partialTicks);
}
