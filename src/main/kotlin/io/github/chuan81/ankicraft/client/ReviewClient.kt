package io.github.chuan81.ankicraft.client

import io.github.chuan81.ankicraft.AnkiCraft
import io.github.chuan81.ankicraft.review.AnkiConnectSource
import io.github.chuan81.ankicraft.review.DailyGoal
import io.github.chuan81.ankicraft.review.OfflineSource
import io.github.chuan81.ankicraft.review.RetryDeck
import io.github.chuan81.ankicraft.review.ReviewGate
import io.github.chuan81.ankicraft.review.ReviewGroup
import io.github.chuan81.ankicraft.review.ReviewSource
import io.github.chuan81.ankicraft.review.SessionStats
import net.minecraft.ChatFormatting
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
    private val quietKey = KeyMapping("key.ankicraft.quiet", GLFW.GLFW_KEY_J, "key.categories.ankicraft")
    private val reportKey = KeyMapping("key.ankicraft.stats", GLFW.GLFW_KEY_U, "key.categories.ankicraft")
    private var stats = SessionStats()
    private val gate = ReviewGate()
    private val retryKey = KeyMapping("key.ankicraft.retry", GLFW.GLFW_KEY_K, "key.categories.ankicraft")
    private val retries = RetryDeck()
    private var retrySource: SourceSettings? = null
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
            event.register(retryKey)
            event.register(reportKey)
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
        NeoForge.EVENT_BUS.addListener(::renderInvite)
        ReviewEvents.register(
            onTrigger = { request(it) },
            onTick = {
                val now = Util.getMillis()
                val wasQuiet = gate.remainingSeconds(now) > 0
                while (quietKey.consumeClick()) {
                    if (client.player != null && client.screen == null) {
                        val minutes = ReviewConfig.quietMinutes.get()
                        if (gate.toggleQuiet(now, minutes)) message("quiet_on", minutes)
                        else message("quiet_off")
                    }
                }
                if (retrySource != null && retrySource != ReviewConfig.source()) clearRetries()
                while (key.consumeClick()) request()
                while (retryKey.consumeClick()) practice()
                while (reportKey.consumeClick()) {
                    if (!saving && !gate.busy && ready(true)) {
                        val directory = FMLPaths.CONFIGDIR.get().resolve("ankicraft")
                        client.setScreen(SessionStatsScreen(stats, DailyGoal(directory), worker))
                    }
                }
                val screen = client.screen
                if ((screen is ReviewScreen || screen is SessionStatsScreen) && (client.player?.hurtTime ?: 0) > 0) screen.onClose()
                wasQuiet || gate.remainingSeconds(now) > 0
            },
            onLogout = {
                stats = SessionStats()
                gate.reset()
                clearRetries()
                group = null
                groupSource = null
            }
        )
    }

    private fun clearRetries() {
        retries.clear()
        retrySource = null
    }

    private fun practice() {
        if (saving || gate.busy || !ready(true)) return
        val cards = retries.snapshot()
        if (cards.isEmpty()) message("retry_empty")
        else client.setScreen(ReviewScreen(cards))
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
        val player = client.player ?: return
        val chance = event?.let(ReviewConfig::chanceFor) ?: 100
        val now = Util.getMillis()
        val cooldown = ReviewConfig.cooldown.get()
        val roll = Random.nextInt(100)
        if (!manual && ReviewConfig.inviteOnly.get()) {
            if (!key.isUnbound && !client.options.hideGui) gate.invite(now, cooldown, chance, roll)
            return
        }
        val token = gate.begin(now, cooldown, chance, roll, manual) ?: return
        val settings = ReviewConfig.source()
        val directory = FMLPaths.CONFIGDIR.get().resolve("ankicraft")
        worker.execute {
            val result = runCatching {
                val source: ReviewSource = when (settings.mode) {
                    Mode.OFFLINE -> OfflineSource(directory, settings.offlineDeck, settings.reverseCards)
                    Mode.ANKI_CONNECT -> AnkiConnectSource(settings.deck, settings.port, settings.tag)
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
                val session = stats
                val openedAt = Util.getMillis()
                client.setScreen(ReviewScreen(card, current.completed, size) { rating ->
                    val elapsed = Util.getMillis() - openedAt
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
                            // Respawns can replace the player. Only logout replaces the session.
                            if (saved && session === stats) session.record(rating, elapsed)
                            if (client.player !== player || group !== current) return@saved
                            if (!saved) {
                                message("save_error")
                                return@saved
                            }
                            if (settings == ReviewConfig.source()) {
                                if (retrySource != settings) clearRetries()
                                retrySource = settings
                                retries.record(card, rating)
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
