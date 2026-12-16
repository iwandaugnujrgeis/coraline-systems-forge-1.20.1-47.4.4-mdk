package net.zharok01.coralinesystems.mixin.client.gui.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.StatsCounter;
import net.zharok01.coralinesystems.client.gui.CoralineGeneralStatsList;
import net.zharok01.coralinesystems.client.gui.CoralineMobsStatsList;
import net.zharok01.coralinesystems.client.gui.CoralineScreenLayout;
import net.zharok01.coralinesystems.client.gui.CoralineStatsTab;
import net.zharok01.coralinesystems.util.CoralineLoadingUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(StatsScreen.class)
public abstract class StatsScreenMixin extends Screen {

    @Shadow @Final StatsCounter stats;
    @Shadow public abstract void setActiveList(@Nullable ObjectSelectionList<?> activeList);
    @Shadow @Nullable public abstract ObjectSelectionList<?> getActiveList();
    @Shadow public abstract void initLists();
    @Shadow public abstract void initButtons();

    @Unique private CoralineGeneralStatsList coraline$generalList;
    @Unique private CoralineMobsStatsList coraline$mobsList;
    @Unique private TabManager coraline$tabManager;
    @Unique private TabNavigationBar coraline$tabNavigationBar;
    @Unique private boolean coraline$loading = true;
    @Unique private int coraline$selectedTabIndex;

    protected StatsScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void coraline$beginStatsLoading(CallbackInfo ci) {
        this.coraline$loading = true;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void coraline$initializeBeforeStatsArrive(CallbackInfo ci) {
        this.coraline$rebuildScreen();
    }

    @Inject(method = "initLists", at = @At("TAIL"))
    private void coraline$createGeneralList(CallbackInfo ci) {
        this.coraline$generalList = new CoralineGeneralStatsList(this.minecraft, this, this.stats);
        this.coraline$mobsList = new CoralineMobsStatsList(this.minecraft, this, this.stats);
    }

    @ModifyVariable(method = "setActiveList", at = @At("HEAD"), argsOnly = true)
    private ObjectSelectionList<?> coraline$useGeneralList(ObjectSelectionList<?> activeList) {
        if (activeList != null) {
            String listClassName = activeList.getClass().getName();
            if (listClassName.endsWith("StatsScreen$GeneralStatisticsList")) {
                return this.coraline$generalList;
            }
            if (listClassName.endsWith("StatsScreen$MobsStatisticsList")) {
                return this.coraline$mobsList;
            }
        }
        return activeList;
    }

    @Inject(method = "initButtons", at = @At("TAIL"))
    private void coraline$replaceFooterTabs(CallbackInfo ci) {
        Button generalButton = (Button) this.children().get(0);
        Button itemButton = (Button) this.children().get(1);
        Button mobsButton = (Button) this.children().get(2);
        Button doneButton = (Button) this.children().get(3);
        boolean itemTabEnabled = itemButton.active;
        boolean mobsTabEnabled = mobsButton.active;

        this.removeWidget(generalButton);
        this.removeWidget(itemButton);
        this.removeWidget(mobsButton);

        this.coraline$tabManager = new TabManager(this::addRenderableWidget, this::removeWidget);
        CoralineStatsTab generalTab = new CoralineStatsTab(
                Component.translatable("stat.generalButton"), 0, generalButton::onPress, this::coraline$selectTab);
        CoralineStatsTab itemTab = new CoralineStatsTab(
                Component.translatable("stat.itemsButton"), 1, itemButton::onPress, this::coraline$selectTab);
        CoralineStatsTab mobsTab = new CoralineStatsTab(
                Component.translatable("stat.mobsButton"), 2, mobsButton::onPress, this::coraline$selectTab);
        this.coraline$tabNavigationBar = TabNavigationBar.builder(this.coraline$tabManager, this.width)
                .addTabs(generalTab, itemTab, mobsTab)
                .build();
        this.addRenderableWidget(this.coraline$tabNavigationBar);

        ((TabButton) this.coraline$tabNavigationBar.children().get(1)).active = itemTabEnabled;
        ((TabButton) this.coraline$tabNavigationBar.children().get(2)).active = mobsTabEnabled;

        doneButton.setX(this.width / 2 - CoralineScreenLayout.FOOTER_BUTTON_WIDTH / 2);
        doneButton.setY(this.height - CoralineScreenLayout.FOOTER_BUTTON_BOTTOM_OFFSET);
        doneButton.setWidth(CoralineScreenLayout.FOOTER_BUTTON_WIDTH);
        doneButton.setHeight(CoralineScreenLayout.FOOTER_BUTTON_HEIGHT);

        this.coraline$tabNavigationBar.setWidth(this.width);
        this.coraline$tabNavigationBar.arrangeElements();
        this.coraline$tabManager.setTabArea(this.coraline$tabNavigationBar.getRectangle());
        this.coraline$tabNavigationBar.selectTab(this.coraline$selectedTabIndex, false);
    }

    @Unique
    private void coraline$selectTab(int tabIndex) {
        this.coraline$selectedTabIndex = tabIndex;
    }

    @Unique
    private void coraline$rebuildScreen() {
        this.clearWidgets();
        this.initLists();
        this.initButtons();
    }

    @Inject(method = "onStatsUpdated", at = @At("HEAD"), cancellable = true)
    private void coraline$finishStatsLoading(CallbackInfo ci) {
        if (!this.coraline$loading) {
            ci.cancel();
            return;
        }

        this.coraline$loading = false;
        this.coraline$rebuildScreen();
        ci.cancel();
    }

    @Inject(method = "isPauseScreen", at = @At("HEAD"), cancellable = true)
    private void coraline$pauseWhenStatsAreReady(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(!this.coraline$loading);
    }

    @Inject(method = "setActiveList", at = @At("TAIL"))
    private void coraline$resizeActiveList(@Nullable ObjectSelectionList<?> activeList, CallbackInfo ci) {
        ObjectSelectionList<?> currentList = this.getActiveList();
        if (currentList != null) {
            currentList.updateSize(
                    this.width,
                    this.height,
                    CoralineScreenLayout.STATS_LIST_TOP,
                    this.height - CoralineScreenLayout.LIST_BOTTOM_OFFSET
            );
        }
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void coraline$renderImmediatelyWithLoadingDots(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ObjectSelectionList<?> activeList = this.getActiveList();
        if (activeList != null) {
            activeList.render(guiGraphics, mouseX, mouseY, partialTick);
        } else {
            this.renderBackground(guiGraphics);
        }

        if (this.coraline$loading) {
            int dotsCanvasHeight = CoralineScreenLayout.STATS_LIST_TOP + this.height - CoralineScreenLayout.LIST_BOTTOM_OFFSET;
            CoralineLoadingUtils.renderDots(guiGraphics, this.font, this.width, dotsCanvasHeight, 255);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
        ci.cancel();
    }
}