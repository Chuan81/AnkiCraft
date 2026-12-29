package io.github.chuan81.ankicraft.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ReceivingLevelScreen
import net.minecraft.client.player.LocalPlayer
import net.minecraft.world.item.UseAnim
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent

object ReviewEvents {
    /** Register once during client initialization. */
    fun register(onTrigger: (String) -> Unit, onTick: () -> Unit, onLogout: () -> Unit) {
        var trackedPlayer: LocalPlayer? = null
        var previousLevel = 0
        var wasSleeping = false

        NeoForge.EVENT_BUS.addListener { _: ClientTickEvent.Post ->
            val client = Minecraft.getInstance()
            val player = client.player
            if (player == null || client.screen is ReceivingLevelScreen) {
                trackedPlayer = null
            } else {
                // Initial sync and respawn establish a baseline, including retained XP.
                if (player === trackedPlayer && player.isAlive) {
                    if (player.experienceLevel > previousLevel) onTrigger("level_up")
                    if (wasSleeping && !player.isSleeping) onTrigger("wake_up")
                }
                trackedPlayer = player
                previousLevel = player.experienceLevel
                wasSleeping = player.isSleeping
            }
            onTick()
        }

        NeoForge.EVENT_BUS.addListener { event: LivingEntityUseItemEvent.Finish ->
            if (event.entity is LocalPlayer && event.entity === Minecraft.getInstance().player &&
                event.item.useAnimation == UseAnim.EAT
            ) {
                onTrigger("eat")
            }
        }

        NeoForge.EVENT_BUS.addListener { _: ClientPlayerNetworkEvent.LoggingOut ->
            trackedPlayer = null
            onLogout()
        }
    }
}
