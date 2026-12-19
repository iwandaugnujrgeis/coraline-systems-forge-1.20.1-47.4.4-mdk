package net.zharok01.coralinesystems.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.biome.Biome;
import net.zharok01.coralinesystems.util.helper.TextBackgroundHelper;
import org.jetbrains.annotations.NotNull;

public final class CoralineDebugOverlay {

    private static final int LINE_HEIGHT = 9;
    private static final int TEXT_COLOR = 0xE0E0E0;

    private CoralineDebugOverlay() {
    }

    public static void coraline$render(Minecraft minecraft, GuiGraphics graphics) {
        ClientLevel level = minecraft.level;
        Entity cameraEntity = minecraft.getCameraEntity();
        if (level == null || cameraEntity == null) {
            return;
        }

        List<@NotNull String> lines = new ArrayList<>();
        BlockPos position = cameraEntity.blockPosition();

        lines.add(String.format(
                Locale.ROOT,
                "Minecraft %s (%d fps)",
                SharedConstants.getCurrentVersion().getName(),
                minecraft.getFps()
        ));
        lines.add(minecraft.levelRenderer.getChunkStatistics());
        lines.add(minecraft.levelRenderer.getEntityStatistics());
        lines.add("P: " + minecraft.particleEngine.countParticles() + ". T: All: " + level.getEntityCount());

        if (!minecraft.showOnlyReducedInfo()
                && position.getY() >= level.getMinBuildHeight()
                && position.getY() < level.getMaxBuildHeight()) {
            Holder<Biome> biome = level.getBiome(position);
            String biomeName = biome.unwrap().map(
                    key -> key.location().toString(),
                    unregistered -> "[unregistered " + unregistered + "]"
            );
            lines.add("Biome: " + biomeName);
        }

        Runtime runtime = Runtime.getRuntime();
        long maximumMemory = runtime.maxMemory();
        long totalMemory = runtime.totalMemory();
        long usedMemory = totalMemory - runtime.freeMemory();
        List<@NotNull String> systemLines = List.of(
                String.format(
                        Locale.ROOT,
                        "Used memory: %2d%% (%03dMB) of %03dMB",
                        usedMemory * 100L / maximumMemory,
                        usedMemory / 1_048_576L,
                        maximumMemory / 1_048_576L
                ),
                String.format(
                        Locale.ROOT,
                        "Allocated memory: %2d%% (%03dMB)",
                        totalMemory * 100L / maximumMemory,
                        totalMemory / 1_048_576L
                )
        );

        coraline$drawLines(minecraft.font, graphics, lines, true);
        coraline$drawLines(minecraft.font, graphics, systemLines, false);
    }

    private static void coraline$drawLines(Font font, GuiGraphics graphics, List<@NotNull String> lines, boolean leftSide) {
        for (int index = 0; index < lines.size(); index++) {
            @NotNull String line = lines.get(index);
            int x = leftSide ? 2 : graphics.guiWidth() - 2 - font.width(line);
            int y = 2 + LINE_HEIGHT * index;
            graphics.fill(
                    x - 1,
                    y - 1,
                    x + font.width(line) + 1,
                    y + LINE_HEIGHT - 1,
                    TextBackgroundHelper.getColor()
            );
            graphics.drawString(font, line, x, y, TEXT_COLOR, true);
        }
    }
}
