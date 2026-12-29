package io.github.chuan81.ankicraft.client

import io.github.chuan81.ankicraft.review.ActivityBuffer
import io.github.chuan81.ankicraft.review.ThreatCheck
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ReceivingLevelScreen
import net.minecraft.client.player.LocalPlayer
import net.minecraft.world.item.FishingRodItem
import net.minecraft.world.item.UseAnim
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent

object ReviewEvents {
    private class Tracking(val player: LocalPlayer) {
        val travel = TravelEvents()
        val actions = ActionEvents()
        val encounters = EncounterEvents()
        val events = ActivityBuffer()
        val threats = ThreatCheck()
        var previousLevel = player.experienceLevel
        var wasSleeping = player.isSleeping
        val signal: (String) -> Unit = events::signal
    }

    private var tracking: Tracking? = null

    fun signal(event: String) { tracking?.events?.signal(event) }
    fun mined() { tracking?.events?.mined() }

    fun register(onTrigger: (String) -> Unit, onTick: () -> Boolean, onLogout: () -> Unit) {
        NeoForge.EVENT_BUS.addListener { event: ClientPlayerNetworkEvent.Clone ->
            val old = event.oldPlayer
            val next = event.newPlayer
            tracking = Tracking(next)
            if (old.level().dimension() != next.level().dimension()) signal("dimension_change")
            else if (old.isDeadOrDying) signal("respawn")
        }

        NeoForge.EVENT_BUS.addListener { _: ClientTickEvent.Post ->
            val client = Minecraft.getInstance()
            val quiet = onTick()
            val player = client.player
            if (player != null && player.isAlive && client.screen !is ReceivingLevelScreen) {
                val state = tracking?.takeIf { it.player === player }
                    ?: Tracking(player).also { tracking = it }
                if (player.experienceLevel > state.previousLevel) signal("level_up")
                if (state.wasSleeping && !player.isSleeping) signal("wake_up")
                state.previousLevel = player.experienceLevel
                state.wasSleeping = player.isSleeping
                state.travel.tick(player, state.signal)
                state.actions.tick(player, state.signal)
                state.encounters.tick(player, state.signal)
                val ready = !quiet && state.events.hasPending && ReviewClient.ready(false) &&
                    state.threats.safe(player.tickCount, ReviewConfig.alertRadius.get()) { radius ->
                        player.hasThreat(radius)
                    }
                state.events.tick(ready, quiet, onTrigger)
            }
        }

        NeoForge.EVENT_BUS.addListener { event: LivingEntityUseItemEvent.Finish ->
            if (event.entity is LocalPlayer && event.entity === tracking?.player) {
                when (event.item.useAnimation) {
                    UseAnim.EAT -> signal("eat")
                    UseAnim.DRINK -> signal("drink")
                    else -> Unit
                }
            }
        }
        NeoForge.EVENT_BUS.addListener { event: PlayerInteractEvent.RightClickItem ->
            val player = event.entity
            if (player is LocalPlayer && player === tracking?.player && player.fishing != null &&
                event.itemStack.item is FishingRodItem && !event.isCanceled) signal("fish")
        }
        NeoForge.EVENT_BUS.addListener { _: ClientPlayerNetworkEvent.LoggingOut ->
            tracking = null
            onLogout()
        }
    }
}
