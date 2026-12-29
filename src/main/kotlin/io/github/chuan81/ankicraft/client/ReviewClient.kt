package io.github.chuan81.ankicraft.client

import io.github.chuan81.ankicraft.review.AnkiConnectSource
import io.github.chuan81.ankicraft.review.OfflineSource
import io.github.chuan81.ankicraft.review.ReviewGate
import io.github.chuan81.ankicraft.review.ReviewSource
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
    private val worker = Executors.newSingleThreadExecutor { task ->
        Thread(task, "AnkiCraft reviews").apply { isDaemon = true }
    }

    fun register(container: ModContainer, bus: IEventBus) {
        container.registerConfig(ModConfig.Type.CLIENT, ReviewConfig.spec)
        container.registerExtensionPoint(IConfigScreenFactory::class.java,
            IConfigScreenFactory { _, parent -> ConfigurationScreen(container, parent) })
        bus.addListener { event: RegisterKeyMappingsEvent -> event.register(key) }
        ReviewEvents.register(
            onTrigger = { if (ReviewConfig.enabled(it)) request(false) },
            onTick = { while (key.consumeClick()) request(true) },
            onLogout = gate::reset
        )
    }

    private fun ready(manual: Boolean): Boolean {
        val player = client.player ?: return false
        if (client.screen != null || client.overlay != null || !client.isWindowActive ||
            !player.isAlive || player.isSleeping || player.isSpectator) return false
        return manual || (player.hurtTime == 0 && !player.isOnFire && !player.isUnderWater &&
            player.onGround() && !player.isPassenger && !player.isFallFlying)
    }

    private fun request(manual: Boolean) {
        if (!ready(manual)) return
        val token = gate.begin(Util.getMillis(), ReviewConfig.cooldown.get(), ReviewConfig.chance.get(),
            Random.nextInt(100), manual) ?: return
        // Never take over the controls automatically in a shared world.
        if (!manual && !client.isSingleplayer) {
            gate.finish(token)
            message("prompt", key.translatedKeyMessage)
            return
        }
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
                client.setScreen(ReviewScreen(card) { rating ->
                    // Bind the grade to the exact source used to fetch this card.
                    worker.execute {
                        val saved = runCatching { source.grade(card, rating) }.isSuccess
                        client.execute {
                            if (client.player === player) message(if (saved) "saved" else "save_error")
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
