package io.github.chuan81.ankicraft.client

import io.github.chuan81.ankicraft.review.AnkiConnectSource
import io.github.chuan81.ankicraft.review.OfflineSource
import io.github.chuan81.ankicraft.review.ReviewGate
import io.github.chuan81.ankicraft.review.ReviewGroup
import io.github.chuan81.ankicraft.review.ReviewSource
import io.github.chuan81.ankicraft.review.SessionStats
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
    private val reportKey = KeyMapping("key.ankicraft.stats", GLFW.GLFW_KEY_J, "key.categories.ankicraft")
    private var stats = SessionStats()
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
        bus.addListener { event: RegisterKeyMappingsEvent ->
            event.register(key)
            event.register(reportKey)
        }
        ReviewEvents.register(
            onTrigger = { request(it) },
            onTick = {
                while (reportKey.consumeClick()) {
                    if (ready(true)) client.setScreen(SessionStatsScreen(stats))
                }
                while (key.consumeClick()) request()
                val screen = client.screen
                if ((screen is ReviewScreen || screen is SessionStatsScreen) &&
                    (client.player?.hurtTime ?: 0) > 0
                ) screen.onClose()
            },
            onLogout = {
                stats = SessionStats()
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
                val session = stats
                val openedAt = Util.getMillis()
                client.setScreen(ReviewScreen(card, current.completed, size) { rating ->
                    val elapsed = Util.getMillis() - openedAt
                    // Bind the grade to the exact source used to fetch this card.
                    saving = true
                    worker.execute {
                        val saved = runCatching { source.grade(card, rating) }.isSuccess
                        client.execute saved@{
                            saving = false
                            // Respawns can replace the player. Only logout replaces the session.
                            if (saved && session === stats) session.record(rating, elapsed)
                            if (client.player !== player || group !== current) return@saved
                            if (!saved) {
                                message("save_error")
                            } else if (current.record(card)) {
                                group = null
                                message("complete", size)
                                if (client.isSingleplayer && ReviewConfig.rewards.get()) ReviewRewards.give()
                            } else {
                                message("saved", current.completed, size)
                            }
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
