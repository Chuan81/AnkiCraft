package io.github.chuan81.ankicraft.client

import io.github.chuan81.ankicraft.review.AnkiConnectSource
import io.github.chuan81.ankicraft.review.DailyGoal
import io.github.chuan81.ankicraft.review.OfflineSource
import io.github.chuan81.ankicraft.review.ReviewGate
import io.github.chuan81.ankicraft.review.ReviewGroup
import io.github.chuan81.ankicraft.review.ReviewSource
import net.minecraft.ChatFormatting
import net.minecraft.Util
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.config.ModConfig
import net.neoforged.fml.loading.FMLPaths
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent
import net.neoforged.neoforge.client.gui.ConfigurationScreen
import net.neoforged.neoforge.client.gui.IConfigScreenFactory
import org.lwjgl.glfw.GLFW
import java.util.concurrent.Executors
import kotlin.random.Random

internal object ReviewClient {
    private val client get() = Minecraft.getInstance()
    private val key = KeyMapping("key.ankicraft.review", GLFW.GLFW_KEY_R, "key.categories.ankicraft")
    private val gate = ReviewGate()
    private var group: ReviewGroup? = null
    private var groupSource: SourceSettings? = null
    private var saving = false
    private val worker = Executors.newSingleThreadExecutor { task ->
        Thread(task, "AnkiCraft reviews").apply { isDaemon = true }
    }

    fun register(container: ModContainer, bus: IEventBus) {
        container.registerConfig(ModConfig.Type.CLIENT, ReviewConfig.spec)
        container.registerExtensionPoint(IConfigScreenFactory::class.java,
            IConfigScreenFactory { _, parent -> ConfigurationScreen(container, parent) })
        bus.addListener { event: RegisterKeyMappingsEvent -> event.register(key) }
        ReviewEvents.register(
            onTrigger = { request(it) },
            onTick = {
                while (key.consumeClick()) request()
                val screen = client.screen
                if (screen is ReviewScreen && (client.player?.hurtTime ?: 0) > 0) screen.onClose()
            },
            onLogout = {
                gate.reset()
                group = null
                groupSource = null
            }
        )
    }

    internal fun ready(manual: Boolean): Boolean {
        val player = client.player ?: return false
        if (client.screen != null || client.overlay != null || !client.isWindowActive ||
            !player.isAlive || player.isSleeping || player.isSpectator) return false
        if (player.hurtTime > 0) return false
        return manual || (!player.isOnFire && !player.isUnderWater &&
            player.onGround() && !player.isPassenger && !player.isFallFlying)
    }

    private fun request(event: String? = null) {
        val manual = event == null
        if (saving || !ready(manual)) return
        val chance = event?.let(ReviewConfig::chanceFor) ?: 100
        val token = gate.begin(Util.getMillis(), ReviewConfig.cooldown.get(), chance,
            Random.nextInt(100), manual) ?: return
        val player = client.player
        val settings = ReviewConfig.source()
        val directory = FMLPaths.CONFIGDIR.get().resolve("ankicraft")
        worker.execute {
            val result = runCatching {
                val source: ReviewSource = when (settings.mode) {
                    Mode.OFFLINE -> OfflineSource(directory)
                    Mode.ANKI_CONNECT -> AnkiConnectSource(settings.deck, settings.port)
                }
                source to source.next()
            }
            client.execute show@{
                if (!gate.finish(token) || player !== client.player || !ready(manual) ||
                    settings != ReviewConfig.source()) return@show
                val (source, card) = result.getOrNull() ?: run {
                    message(if (settings.mode == Mode.OFFLINE) "offline_error" else "anki_error")
                    return@show
                }
                if (card == null) {
                    if (manual) message("empty")
                    return@show
                }
                val size = ReviewConfig.groupSize.get()
                val current = group?.takeIf { groupSource == settings && it.size == size }
                    ?: ReviewGroup(size).also { group = it; groupSource = settings }
                client.setScreen(ReviewScreen(card, current.completed, size) { rating ->
                    // Bind the grade to the exact source used to fetch this card.
                    saving = true
                    val target = ReviewConfig.dailyGoal.get()
                    worker.execute {
                        val saved = runCatching { source.grade(card, rating) }.isSuccess
                        // A goal file error must never cause a grade to be submitted again.
                        val progress = if (saved && target > 0) {
                            runCatching { DailyGoal(directory).record(target) }.getOrNull()
                        } else null
                        client.execute saved@{
                            saving = false
                            if (client.player !== player || group !== current) return@saved
                            if (!saved) {
                                message("save_error")
                                return@saved
                            }
                            val complete = current.record(card)
                            val status = if (complete) {
                                group = null
                                Component.translatable("message.ankicraft.complete", size)
                            } else {
                                Component.translatable("message.ankicraft.saved", current.completed, size)
                            }
                            if (target > 0) {
                                val goal = when {
                                    progress == null -> Component.translatable("message.ankicraft.goal_error")
                                        .withStyle(ChatFormatting.YELLOW)
                                    progress.reachedToday -> Component.translatable("message.ankicraft.goal_reached", progress.count)
                                        .withStyle(ChatFormatting.GREEN)
                                    else -> Component.translatable("message.ankicraft.goal_progress", progress.count, target)
                                }
                                status.append(" · ").append(goal)
                            }
                            client.player?.displayClientMessage(status, true)
                            if (complete && client.isSingleplayer && ReviewConfig.rewards.get()) ReviewRewards.give()
                        }
                    }
                })
            }
        }
    }

    private fun message(name: String, vararg args: Any) {
        client.player?.displayClientMessage(Component.translatable("message.ankicraft.$name", *args), true)
    }
}
