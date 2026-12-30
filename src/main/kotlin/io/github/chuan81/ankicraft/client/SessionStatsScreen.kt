package io.github.chuan81.ankicraft.client

import io.github.chuan81.ankicraft.review.Rating
import io.github.chuan81.ankicraft.review.SessionStats
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

private const val STATS = "screen.ankicraft.stats"

internal class SessionStatsScreen(private val stats: SessionStats) :
    Screen(Component.translatable("$STATS.title")) {

    override fun isPauseScreen() = false

    override fun init() {
        addRenderableWidget(
            Button.builder(Component.translatable("gui.done")) { onClose() }
                .bounds(width / 2 - 50, height / 2 + 65, 100, 20).build()
        )
    }

    override fun renderBackground(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val cx = width / 2
        val cy = height / 2
        val x = cx - 126
        val total = stats.total
        graphics.fill(0, 0, width, height, 0x78060910)
        graphics.fillGradient(cx - 140, cy - 94, cx + 140, cy + 94, 0xFA1C2A3B.toInt(), 0xFA101722.toInt())
        graphics.renderOutline(cx - 140, cy - 94, 280, 188, 0xFF40546A.toInt())
        graphics.drawCenteredString(font, title, cx, cy - 82, 0x8ACBFF)
        graphics.drawCenteredString(font, Component.translatable("$STATS.total", total), cx, cy - 64, 0xFFFFFF)

        val seconds = stats.elapsedMillis / 1000
        val duration = Component.translatable("$STATS.time", seconds / 60, seconds % 60, stats.averageMillis / 1000)
        graphics.drawCenteredString(font, duration, cx, cy - 49, 0xBDD0E5)

        Rating.entries.forEachIndexed { index, rating ->
            val y = cy - 27 + index * 18
            val count = stats.count(rating)
            val color = when (rating) {
                Rating.AGAIN -> 0xFFFF8787.toInt()
                Rating.HARD -> 0xFFFFC36B.toInt()
                Rating.GOOD -> 0xFF79E4BF.toInt()
                Rating.EASY -> 0xFF8ACBFF.toInt()
            }
            val label = Component.translatable("$STATS.${rating.name.lowercase()}")
            graphics.drawString(font, label, x, y, color)
            val start = x + 44
            graphics.fill(start, y + 1, start + 156, y + 7, 0xFF344255.toInt())
            if (count > 0) {
                val length = (156L * count / total).toInt().coerceAtLeast(1)
                graphics.fill(start, y + 1, start + length, y + 7, color)
            }
            val number = count.toString()
            graphics.drawString(font, number, cx + 126 - font.width(number), y, 0xFFFFFF)
        }
        graphics.drawCenteredString(font, Component.translatable("$STATS.reset"), cx, cy + 48, 0xADBFD3)
    }
}
