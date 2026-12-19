package net.zharok01.coralinesystems.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.stats.StatsCounter;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

@OnlyIn(Dist.CLIENT)
public class CoralineMobsStatsList extends ObjectSelectionList<CoralineMobsStatsList.Entry> {

    private static final int LIST_ROW_WIDTH = 220;
    private static final int SCROLLBAR_OFFSET_FROM_CENTER = 124;
    private static final int STAT_TEXT_LEFT_OFFSET = 12;
    private static final int MOB_NAME_LEFT_OFFSET = 2;
    private static final int SCROLLBAR_GAP = 4;
    private static final int COLOR_BRIGHT = 16777215;
    private static final int COLOR_DIMMED = 9474192;
    private static final int COLOR_EMPTY = 6316128;

    private final Screen screen;

    public CoralineMobsStatsList(Minecraft minecraft, Screen screen, StatsCounter stats) {
        super(
                minecraft,
                screen.width,
                screen.height,
                CoralineScreenLayout.STATS_LIST_TOP,
                screen.height - CoralineScreenLayout.LIST_BOTTOM_OFFSET,
                minecraft.font.lineHeight
        );
        this.screen = screen;

        int textWidth = SCROLLBAR_OFFSET_FROM_CENTER - (-LIST_ROW_WIDTH / 2 + STAT_TEXT_LEFT_OFFSET) - SCROLLBAR_GAP;
        Font font = minecraft.font;
        for (EntityType<?> entityType : BuiltInRegistries.ENTITY_TYPE) {
            int kills = stats.getValue(Stats.ENTITY_KILLED, entityType);
            int killedBy = stats.getValue(Stats.ENTITY_KILLED_BY, entityType);
            if (kills > 0 || killedBy > 0) {
                Component mobName = entityType.getDescription();
                Component killsText = kills == 0
                        ? Component.translatable("stat_type.minecraft.killed.none", mobName)
                        : Component.translatable("stat_type.minecraft.killed", kills, mobName);
                Component killedByText = killedBy == 0
                        ? Component.translatable("stat_type.minecraft.killed_by.none", mobName)
                        : Component.translatable("stat_type.minecraft.killed_by", mobName, killedBy);

                this.coraline$addLines(font.split(mobName, textWidth), mobName, COLOR_BRIGHT, MOB_NAME_LEFT_OFFSET);
                this.coraline$addLines(font.split(killsText, textWidth), killsText, kills > 0 ? COLOR_DIMMED : COLOR_EMPTY, STAT_TEXT_LEFT_OFFSET);
                this.coraline$addLines(font.split(killedByText, textWidth), killedByText, killedBy > 0 ? COLOR_DIMMED : COLOR_EMPTY, STAT_TEXT_LEFT_OFFSET);
                this.addEntry(new Entry(CommonComponents.EMPTY, CommonComponents.EMPTY, COLOR_BRIGHT, MOB_NAME_LEFT_OFFSET));
            }
        }
    }

    private void coraline$addLines(List<FormattedCharSequence> lines, Component narration, int color, int leftOffset) {
        for (FormattedCharSequence line : lines) {
            this.addEntry(new Entry(line, narration, color, leftOffset));
        }
    }

    @Override
    public int getRowWidth() {
        return LIST_ROW_WIDTH;
    }

    @Override
    protected int getScrollbarPosition() {
        return this.width / 2 + SCROLLBAR_OFFSET_FROM_CENTER;
    }

    @Override
    protected void renderBackground(GuiGraphics guiGraphics) {
        this.screen.renderBackground(guiGraphics);
    }

    @OnlyIn(Dist.CLIENT)
    public class Entry extends ObjectSelectionList.Entry<Entry> {
        private final FormattedCharSequence text;
        private final Component narration;
        private final int color;
        private final int leftOffset;

        private Entry(Component text, Component narration, int color, int leftOffset) {
            this(text.getVisualOrderText(), narration, color, leftOffset);
        }

        private Entry(FormattedCharSequence text, Component narration, int color, int leftOffset) {
            this.text = text;
            this.narration = narration;
            this.color = color;
            this.leftOffset = leftOffset;
        }

        @Override
        public void render(GuiGraphics guiGraphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovering, float partialTick) {
            guiGraphics.drawString(
                    CoralineMobsStatsList.this.minecraft.font,
                    this.text,
                    left + this.leftOffset,
                    top + 1,
                    this.color
            );
        }

        @Override
        public Component getNarration() {
            return this.narration;
        }
    }
}
