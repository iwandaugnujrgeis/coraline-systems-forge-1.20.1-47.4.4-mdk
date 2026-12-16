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

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class CoralineMobsStatsList extends ObjectSelectionList<CoralineMobsStatsList.Entry> {

    private static final int VANILLA_ROW_HEIGHT = 36;
    private static final int LIST_ROW_WIDTH = 220;
    private static final int SCROLLBAR_OFFSET_FROM_CENTER = 124;
    private static final int STAT_TEXT_LEFT_OFFSET = 12;
    private static final int MOB_NAME_LEFT_OFFSET = 2;
    private static final int MOB_NAME_WRAP_WIDTH = 56;
    private static final int STAT_TEXT_WRAP_WIDTH = 136;
    private static final int TEXT_SECTION_SPACING = 2;
    private static final int ROW_BOTTOM_SPACING = 9;
    private static final int COLOR_BRIGHT = 16777215;
    private static final int COLOR_DIMMED = 9474192;
    private static final int COLOR_EMPTY = 6316128;

    private final Screen screen;

    public CoralineMobsStatsList(Minecraft minecraft, Screen screen, StatsCounter stats) {
        this(minecraft, screen, CoralineMobsStatsList.coraline$prepareRows(minecraft, stats));
    }

    private CoralineMobsStatsList(Minecraft minecraft, Screen screen, List<PreparedRow> rows) {
        super(
                minecraft,
                screen.width,
                screen.height,
                CoralineScreenLayout.STATS_LIST_TOP,
                screen.height - CoralineScreenLayout.LIST_BOTTOM_OFFSET,
                CoralineMobsStatsList.coraline$calculateRowHeight(minecraft.font, rows)
        );
        this.screen = screen;
        for (PreparedRow row : rows) {
            this.addEntry(new Entry(row));
        }
    }

    private static List<PreparedRow> coraline$prepareRows(Minecraft minecraft, StatsCounter stats) {
        List<PreparedRow> rows = new ArrayList<>();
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

                rows.add(new PreparedRow(
                        font.split(mobName, MOB_NAME_WRAP_WIDTH),
                        font.split(killsText, STAT_TEXT_WRAP_WIDTH),
                        kills > 0,
                        font.split(killedByText, STAT_TEXT_WRAP_WIDTH),
                        killedBy > 0,
                        killsText,
                        killedByText
                ));
            }
        }

        return rows;
    }

    private static int coraline$calculateRowHeight(Font font, List<PreparedRow> rows) {
        int maxRowHeight = VANILLA_ROW_HEIGHT;
        for (PreparedRow row : rows) {
            int contentHeight = 1 + row.coraline$lineCount() * font.lineHeight + TEXT_SECTION_SPACING * 2;
            if (contentHeight > VANILLA_ROW_HEIGHT) {
                maxRowHeight = Math.max(maxRowHeight, contentHeight + ROW_BOTTOM_SPACING);
            }
        }
        return maxRowHeight;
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
        private final PreparedRow row;

        private Entry(PreparedRow row) {
            this.row = row;
        }

        @Override
        public void render(GuiGraphics guiGraphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovering, float partialTick) {
            Font font = CoralineMobsStatsList.this.minecraft.font;
            int y = top + 1;
            y = this.coraline$drawLines(guiGraphics, font, this.row.mobName(), left + MOB_NAME_LEFT_OFFSET, y, COLOR_BRIGHT, TEXT_SECTION_SPACING);
            y = this.coraline$drawLines(guiGraphics, font, this.row.kills(), left + STAT_TEXT_LEFT_OFFSET, y, this.row.hasKills() ? COLOR_DIMMED : COLOR_EMPTY, TEXT_SECTION_SPACING);
            this.coraline$drawLines(guiGraphics, font, this.row.killedBy(), left + STAT_TEXT_LEFT_OFFSET, y, this.row.wasKilledBy() ? COLOR_DIMMED : COLOR_EMPTY, 0);
        }

        private int coraline$drawLines(GuiGraphics guiGraphics, Font font, List<FormattedCharSequence> lines, int x, int y, int color, int spacingAfter) {
            for (FormattedCharSequence line : lines) {
                guiGraphics.drawString(font, line, x, y, color);
                y += font.lineHeight;
            }
            return y + spacingAfter;
        }

        @Override
        public Component getNarration() {
            Component statsNarration = Component.empty()
                    .append(this.row.killsText())
                    .append(CommonComponents.SPACE)
                    .append(this.row.killedByText());
            return Component.translatable("narrator.select", statsNarration);
        }
    }

    private record PreparedRow(
            List<FormattedCharSequence> mobName,
            List<FormattedCharSequence> kills,
            boolean hasKills,
            List<FormattedCharSequence> killedBy,
            boolean wasKilledBy,
            Component killsText,
            Component killedByText
    ) {
        private int coraline$lineCount() {
            return this.mobName.size() + this.kills.size() + this.killedBy.size();
        }
    }
}
