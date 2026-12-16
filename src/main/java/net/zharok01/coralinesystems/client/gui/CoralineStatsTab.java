package net.zharok01.coralinesystems.client.gui;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class CoralineStatsTab implements Tab {

    private final Component title;
    private final int index;
    private final Runnable onSelected;
    private final IntConsumer selectionChanged;

    public CoralineStatsTab(Component title, int index, Runnable onSelected, IntConsumer selectionChanged) {
        this.title = title;
        this.index = index;
        this.onSelected = onSelected;
        this.selectionChanged = selectionChanged;
    }

    @Override
    public Component getTabTitle() {
        return this.title;
    }

    @Override
    public void visitChildren(Consumer<AbstractWidget> consumer) {
    }

    @Override
    public void doLayout(ScreenRectangle rectangle) {
        this.selectionChanged.accept(this.index);
        this.onSelected.run();
    }
}
