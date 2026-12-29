package io.github.chuan81.ankicraft.client

import io.github.chuan81.ankicraft.review.AnkiConnectSource
import io.github.chuan81.ankicraft.review.OfflineSource
import io.github.chuan81.ankicraft.review.ReviewGate
import io.github.chuan81.ankicraft.review.ReviewGroup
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
import net.neoforged.neoforge.client.event.RenderGuiEvent
import net.neoforged.neoforge.common.NeoForge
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
        NeoForge.EVENT_BUS.addListener(::renderInvite)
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

    private fun renderInvite(event: RenderGuiEvent.Post) {
        val remaining = gate.secondsLeft(Util.getMillis())
        if (remaining == 0L || client.options.hideGui || !ready(false) || key.isUnbound) return
        val text = Component.translatable("message.ankicraft.invite", key.translatedKeyMessage, remaining)
        val gui = event.guiGraphics
        val x = gui.guiWidth() / 2
        val y = gui.guiHeight() / 2 + 24
        val half = client.font.width(text) / 2 + 6
        gui.fill(x - half, y - 4, x + half, y + 12, 0xC0101722.toInt())
        gui.drawCenteredString(client.font, text, x, y, 0x79E4BF)
    }

    private fun request(event: String? = null) {
        val manual = event == null
        if (saving || !ready(manual)) return
        val chance = event?.let(ReviewConfig::chanceFor) ?: 100
        val now = Util.getMillis()
        val cooldown = ReviewConfig.cooldown.get()
        val roll = Random.nextInt(100)
        if (!manual && ReviewConfig.inviteOnly.get()) {
            if (!key.isUnbound && !client.options.hideGui) gate.invite(now, cooldown, chance, roll)
            return
        }
        val token = gate.begin(now, cooldown, chance, roll, manual) ?: return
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
                    worker.execute {
                        val saved = runCatching { source.grade(card, rating) }.isSuccess
                        client.execute saved@{
                            saving = false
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
