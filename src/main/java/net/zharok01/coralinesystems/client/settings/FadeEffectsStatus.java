package net.zharok01.coralinesystems.client.settings;

import net.minecraft.util.OptionEnum;
import org.jetbrains.annotations.NotNull;

public enum FadeEffectsStatus implements OptionEnum {
    ALL(0, "options.coraline_systems.fade_effects.all"),
    MINIMAL(1, "options.coraline_systems.fade_effects.minimal"),
    OFF(2, "options.coraline_systems.fade_effects.off");

    private final int id;
    private final String key;

    FadeEffectsStatus(int id, String key) {
        this.id = id;
        this.key = key;
    }

    @Override
    public int getId() {
        return this.id;
    }

    @Override
    public @NotNull String getKey() {
        return this.key;
    }

    public static FadeEffectsStatus byId(int id) {
        for (FadeEffectsStatus value : values()) {
            if (value.id == id) {
                return value;
            }
        }
        return ALL;
    }
}
