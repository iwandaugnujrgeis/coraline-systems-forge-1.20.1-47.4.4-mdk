package net.zharok01.coralinesystems.util.interfaces;

public interface PigTntDuck {
    // ASSUMPTION: Use a creeper-length fuse and vanilla TNT explosion strength.
    int TNT_FUSE_TICKS = 30;

    boolean coraline$hasEatenTnt();

    boolean coraline$isTntPrimed();

    int coraline$getTntFuse();

    void coraline$eatTnt();

    void coraline$primeTnt();
}
