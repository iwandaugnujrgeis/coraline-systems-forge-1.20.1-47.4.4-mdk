package net.zharok01.coralinesystems.mixin.client.gui.screens;

import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(Screen.class)
public abstract class StatsScreenKeyboardMixin {

    @Shadow
    public abstract List<? extends GuiEventListener> children();

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void coraline$navigateStatsTabs(int keyCode, int scanCode, int modifiers,
            CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof StatsScreen) {
            for (GuiEventListener child : this.children()) {
                if (child instanceof TabNavigationBar tabNavigationBar && tabNavigationBar.keyPressed(keyCode)) {
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
    }
}
