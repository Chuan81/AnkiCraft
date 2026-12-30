package io.github.chuan81.ankicraft.client

import io.github.chuan81.ankicraft.review.Card
import io.github.chuan81.ankicraft.review.Rating
import io.github.chuan81.ankicraft.review.recallMatches
import io.github.chuan81.ankicraft.review.answerHints
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.util.FormattedCharSequence
import org.lwjgl.glfw.GLFW

private const val KEY = "screen.ankicraft.review"

class ReviewScreen private constructor(
    title: Component,
    private val cards: List<Card>,
    private val onGrade: ((Rating) -> Unit)?
) : Screen(title) {
    constructor(card: Card, completed: Int, groupSize: Int, onGrade: (Rating) -> Unit) :
        this(Component.translatable("$KEY.title", completed, groupSize), listOf(card), onGrade)

    internal constructor(cards: List<Card>) :
        this(Component.translatable("$KEY.practice"), cards, null)

    private var index = 0
    private val card get() = cards[index]
    private var showingBack = false
    private var attempt = ""
    private var enterDown = false
    private val studyMode = if (onGrade == null) StudyMode.CLASSIC else ReviewConfig.studyMode.get()
    private val hints = if (studyMode == StudyMode.GUIDED) answerHints(card.recallAnswer) else emptyList()
    private var revealed = 0
    private var hintDown = false
    private var hintButton: Button? = null
    private var submitted = false
    private var spaceDown = false
    private var lines = emptyList<FormattedCharSequence>()
    private var firstLine = 0
    private val panelWidth get() = minOf(360, width - 20)
    private val panelHeight get() = minOf(210, height - 20)
    private val left get() = (width - panelWidth) / 2
    private val top get() = (height - panelHeight) / 2
    private val bottom get() = top + panelHeight
    private val lineStep get() = font.lineHeight + 4
    private val visibleLines get() = ((panelHeight - 98) / lineStep).coerceAtLeast(1)
    private val maxScroll get() = (lines.size - visibleLines).coerceAtLeast(0)

    override fun isPauseScreen() = minecraft?.isSingleplayer == true && ReviewConfig.pauseSingleplayer.get()

    override fun setInitialFocus() {
        val input = children().filterIsInstance<EditBox>().firstOrNull()
        if (input != null) setInitialFocus(input) else super.setInitialFocus()
    }

    override fun init() {
        val text = if (showingBack) card.back else card.front
        val content = Component.literal(text.replace("\r\n", "\n").replace('\r', '\n'))
        if (showingBack) {
            recallMatches(attempt, card.recallAnswer)?.let { matches ->
                val result = if (matches) "match" else "different"
                val color = if (matches) ChatFormatting.GREEN else ChatFormatting.GOLD
                content.append("\n\n").append(Component.translatable("$KEY.$result", attempt).withStyle(color))
            }
        }
        lines = font.split(content, panelWidth - 36)
        firstLine = firstLine.coerceIn(0, maxScroll)

        val flipKey = if (showingBack) "show_front" else "show_back"
        val flipButton = addRenderableWidget(
            Button.builder(Component.translatable("$KEY.$flipKey")) { flip() }
                .bounds(width / 2 - 70, bottom - 66, 140, 20).build()
        )

        if (!showingBack && studyMode == StudyMode.TYPING) {
            val prompt = Component.translatable("$KEY.type")
            val input = object : EditBox(font, left + 13, bottom - 41, panelWidth - 26, 18, prompt) {
                override fun setFocused(focused: Boolean) {
                    super.setFocused(focused)
                    flipButton.message = Component.translatable(if (focused) "$KEY.enter" else "$KEY.show_back")
                }
            }
            input.setHint(prompt)
            input.setMaxLength(256)
            input.value = attempt
            input.setResponder { attempt = it }
            addRenderableWidget(input)
            return
        }

        hintButton = null
        if (!showingBack && hints.isNotEmpty()) {
            hintButton = addRenderableWidget(
                Button.builder(hintLabel()) { revealHint() }
                    .bounds(left + 12, bottom - 42, panelWidth - 24, 20).build()
            )
            hintButton?.active = revealed < hints.size
            return
        }

        if (onGrade == null) {
            val size = minOf(112, (panelWidth - 28) / 2)
            fun navigation(label: String, x: Int, step: Int) {
                val button = Button.builder(Component.translatable("$KEY.$label")) { moveCard(step) }
                    .bounds(x, bottom - 42, size, 20).build()
                button.active = index + step in cards.indices
                addRenderableWidget(button)
            }
            navigation("previous", width / 2 - size - 2, -1)
            navigation("next", width / 2 + 2, 1)
            return
        }

        val gap = 4
        val size = (panelWidth - 24 - 3 * gap) / 4
        Rating.entries.forEachIndexed { index, rating ->
            val color = when (rating) {
                Rating.AGAIN -> ChatFormatting.RED
                Rating.HARD -> ChatFormatting.GOLD
                Rating.GOOD -> ChatFormatting.GREEN
                Rating.EASY -> ChatFormatting.AQUA
            }
            val label = Component.translatable("$KEY.${rating.name.lowercase()}", rating.ease)
            if (showingBack) label.withStyle(color)
            val button = Button.builder(label) { grade(rating) }
                .bounds(left + 12 + index * (size + gap), bottom - 42, size, 20).build()
            button.active = showingBack
            addRenderableWidget(button)
        }
    }

    private fun hintLabel(): Component {
        if (revealed == 0) return Component.translatable("$KEY.reveal")
        val clue = hints.take(revealed).joinToString(" · ")
        val key = if (revealed < hints.size) "more" else "last"
        return Component.translatable("$KEY.$key", clue)
    }

    private fun revealHint() {
        if (showingBack || revealed >= hints.size) return
        revealed++
        hintButton?.apply {
            message = hintLabel()
            active = revealed < hints.size
        }
    }

    private fun moveCard(step: Int) {
        if (index + step !in cards.indices) return
        index += step
        showingBack = false
        firstLine = 0
        rebuildWidgets()
    }

    private fun flip() {
        showingBack = !showingBack
        firstLine = 0
        rebuildWidgets()
    }

    private fun grade(rating: Rating) {
        val submit = onGrade ?: return
        val client = minecraft ?: return
        if (!showingBack || submitted || client.screen !== this) return
        submitted = true
        onClose()
        // A NeoForge listener can cancel closing the screen.
        if (client.screen === this) {
            submitted = false
            return
        }
        submit(rating)
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (enterDown && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) return true
        if (focused is EditBox) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                enterDown = true
                flip()
                return true
            }
            // Let the field handle spaces, numbers and cursor movement.
            return super.keyPressed(keyCode, scanCode, modifiers)
        }
        if (onGrade == null && (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT)) {
            moveCard(if (keyCode == GLFW.GLFW_KEY_LEFT) -1 else 1)
            return true
        }
        when (keyCode) {
            GLFW.GLFW_KEY_H -> {
                if (!hintDown) revealHint()
                hintDown = true
            }
            GLFW.GLFW_KEY_SPACE -> {
                if (!spaceDown) flip()
                spaceDown = true
            }
            in GLFW.GLFW_KEY_1..GLFW.GLFW_KEY_4 ->
                grade(Rating.entries[keyCode - GLFW.GLFW_KEY_1])
            GLFW.GLFW_KEY_PAGE_UP -> scroll(-visibleLines)
            GLFW.GLFW_KEY_PAGE_DOWN -> scroll(visibleLines)
            GLFW.GLFW_KEY_HOME -> firstLine = 0
            GLFW.GLFW_KEY_END -> firstLine = maxScroll
            else -> return super.keyPressed(keyCode, scanCode, modifiers)
        }
        return true
    }

    override fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) enterDown = false
        if (keyCode == GLFW.GLFW_KEY_H) {
            hintDown = false
            return true
        }
        if (keyCode != GLFW.GLFW_KEY_SPACE) return super.keyReleased(keyCode, scanCode, modifiers)
        spaceDown = false
        return true
    }

    private fun scroll(delta: Int) {
        firstLine = (firstLine + delta).coerceIn(0, maxScroll)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontal: Double, vertical: Double): Boolean {
        if (vertical != 0.0) scroll(if (vertical > 0) -2 else 2)
        return true
    }

    override fun renderBackground(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val right = left + panelWidth
        val accent = if (showingBack) 0x79E4BF else 0x8ACBFF
        graphics.fill(0, 0, width, height, 0x78060910)
        graphics.fill(left + 3, top + 4, right + 3, bottom + 4, 0x60000000)
        graphics.fillGradient(left, top, right, bottom, 0xFA1C2A3B.toInt(), 0xFA101722.toInt())
        graphics.renderOutline(left, top, panelWidth, panelHeight, 0xFF40546A.toInt())
        graphics.fill(left + 1, top + 1, right - 1, top + 3, accent or 0xFF000000.toInt())
        graphics.drawString(font, title, left + 12, top + 10, 0xEEF4FF)
        val side = Component.translatable(if (showingBack) "$KEY.back" else "$KEY.front")
        graphics.drawString(font, side, right - 12 - font.width(side), top + 10, accent)
        graphics.fill(left + 12, top + 24, right - 12, top + 25, 0x504F7399)

        val count = minOf(lines.size, visibleLines)
        val startY = top + 30 + (panelHeight - 98 - count * lineStep) / 2 + 2
        for (i in 0 until count) {
            val line = lines[firstLine + i]
            val x = if (maxScroll == 0) (width - font.width(line)) / 2 else left + 16
            graphics.drawString(font, line, x, startY + i * lineStep, 0xF2F5FB)
        }
        if (maxScroll > 0) {
            val track = panelHeight - 98
            val thumb = maxOf(6, track * visibleLines / lines.size)
            val y = top + 30 + ((track - thumb) * firstLine.toLong() / maxScroll).toInt()
            graphics.fill(right - 10, top + 30, right - 8, top + 30 + track, 0x504F7399)
            graphics.fill(right - 10, y, right - 8, y + thumb, accent or 0xFF000000.toInt())
        }
        val hint = if (onGrade == null) Component.translatable("$KEY.practice_hint", index + 1, cards.size)
            else Component.translatable("$KEY.hint")
        graphics.drawCenteredString(font, hint, width / 2, bottom - 15, 0xADBFD3)
    }
}
