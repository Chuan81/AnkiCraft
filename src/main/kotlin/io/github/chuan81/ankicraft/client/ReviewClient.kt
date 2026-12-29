package io.github.chuan81.ankicraft.client

import io.github.chuan81.ankicraft.AnkiCraft
import io.github.chuan81.ankicraft.review.AnkiConnectSource
import io.github.chuan81.ankicraft.review.OfflineSource
import io.github.chuan81.ankicraft.review.ReviewGate
import io.github.chuan81.ankicraft.review.ReviewGroup
import io.github.chuan81.ankicraft.review.ReviewSource
import net.minecraft.Util
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.player.LocalPlayer
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.NeutralMob
import net.minecraft.world.entity.monster.EnderMan
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.monster.piglin.Piglin
import net.minecraft.resources.ResourceLocation
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.config.ModConfig
import net.neoforged.fml.loading.FMLPaths
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent
import net.neoforged.neoforge.client.gui.ConfigurationScreen
import net.neoforged.neoforge.client.gui.IConfigScreenFactory
import org.lwjgl.glfw.GLFW
import java.util.concurrent.Executors
import kotlin.random.Random

internal object ReviewClient {
    private val client get() = Minecraft.getInstance()
    private val key = KeyMapping("key.ankicraft.review", GLFW.GLFW_KEY_R, "key.categories.ankicraft")
    private val quietKey = KeyMapping("key.ankicraft.quiet", GLFW.GLFW_KEY_J, "key.categories.ankicraft")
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
            event.register(quietKey)
        }
        bus.addListener { event: RegisterGuiLayersEvent ->
            event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(AnkiCraft.MOD_ID, "quiet")) { gui, _ ->
                val seconds = gate.remainingSeconds(Util.getMillis())
                if (seconds > 0 && !client.options.hideGui && client.screen == null && client.player != null) {
                    val time = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
                    val label = Component.translatable("message.ankicraft.quiet_remaining", time)
                    gui.drawString(client.font, label, 6, 6, 0xFFE5A3)
                }
            }
        }
        ReviewEvents.register(
            onTrigger = { request(it) },
            onTick = {
                val now = Util.getMillis()
                val wasQuiet = gate.remainingSeconds(now) > 0
                while (quietKey.consumeClick()) {
                    if (client.player != null && client.screen == null) {
                        message(if (gate.toggleQuiet(now)) "quiet_on" else "quiet_off")
                    }
                }
                while (key.consumeClick()) request()
                val screen = client.screen
                if (screen is ReviewScreen && (client.player?.hurtTime ?: 0) > 0) screen.onClose()
                wasQuiet || gate.remainingSeconds(now) > 0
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
        val player = client.player ?: return
        val chance = event?.let(ReviewConfig::chanceFor) ?: 100
        val token = gate.begin(Util.getMillis(), ReviewConfig.cooldown.get(), chance,
            Random.nextInt(100), manual) ?: return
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
                    settings != ReviewConfig.source() ||
                    (!manual && player.hasThreat(ReviewConfig.alertRadius.get()))) return@show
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

internal fun LocalPlayer.hasThreat(radius: Int): Boolean {
    if (radius == 0 || isCreative) return false
    val range = radius.toDouble()
    return level().getEntitiesOfClass(Mob::class.java, boundingBox.inflate(range)).any { mob ->
        mob is Enemy && mob.isAlive && !mob.isNoAi && !isAlliedTo(mob) &&
            distanceToSqr(mob) <= range * range &&
            // Server AI targets aren't reliably available on the client.
            (mob !is NeutralMob && mob !is Piglin || mob.isAggressive || mob is EnderMan && mob.isCreepy) &&
            hasLineOfSight(mob)
    }
}
