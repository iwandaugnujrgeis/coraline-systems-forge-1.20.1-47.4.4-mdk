package net.zharok01.coralinesystems.mixin.client.gui.screens;

import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.zharok01.coralinesystems.client.gui.CoralineDragEnd;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AdvancementsScreen.class)
public abstract class AdvancementsScreenMixin implements CoralineDragEnd {

    @Shadow private boolean isScrolling;

    @Unique private boolean coraline$dragStartedInsideWindow;

    @Inject(method = "mouseClicked", at = @At("HEAD"))
    private void coraline$trackDragStart(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button == 0) {
            AdvancementsScreen screen = (AdvancementsScreen) (Object) this;
            int left = (screen.width - 252) / 2;
            int top = (screen.height - 140) / 2;
            this.coraline$dragStartedInsideWindow = mouseX >= left && mouseX < left + 252
                    && mouseY >= top && mouseY < top + 140;
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void coraline$restrictDraggingToWindow(double mouseX, double mouseY, int button, double dragX, double dragY,
            CallbackInfoReturnable<Boolean> cir) {
        if (button == 0 && !this.coraline$dragStartedInsideWindow) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public void coraline$endDrag() {
        this.isScrolling = false;
        this.coraline$dragStartedInsideWindow = false;
    }
}
