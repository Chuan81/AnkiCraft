package io.github.chuan81.ankicraft.client

import net.minecraft.client.player.LocalPlayer
import net.minecraft.world.level.biome.Biome
import kotlin.math.hypot

internal class TravelEvents {
    private var lastTick: Int? = null
    private var biome: Biome? = null
    private var candidate: Biome? = null
    private var candidateSince = 0
    private var walked = 0.0
    private var grounded = false
    private var fallDistance = 0f
    private var riding = false
    private var swimming = false
    private var gliding = false
    private val lastEdge = mutableMapOf<String, Int>()

    fun tick(player: LocalPlayer, trigger: (String) -> Unit) {
        val now = player.tickCount
        if (lastTick == now) return // Client ticks continue while the world is paused.
        val first = lastTick == null
        lastTick = now
        checkBiome(player, trigger)

        val onGround = player.onGround()
        val passenger = player.isPassenger
        val isSwimming = player.isSwimming
        val isGliding = player.isFallFlying
        if (!first) {
            fun edge(id: String) {
                val previous = lastEdge[id]
                if (previous != null && now - previous < 10) return
                lastEdge[id] = now
                trigger(id)
            }

            if (riding && !passenger) edge("dismount")
            if (swimming && !isSwimming) edge("stop_swimming")
            if (gliding && !isGliding) edge("stop_gliding")

            if (!riding && !passenger && !player.abilities.flying && !player.isInWaterOrBubble &&
                !player.isInLava && !isGliding && !gliding && onGround
            ) {
                // Vanilla clears fallDistance on contact, before the last downward step is added.
                val drop = fallDistance + (player.yo - player.y).toFloat()
                if (!grounded && fallDistance > 0f && drop >= 3f) {
                    edge("land")
                }
                val input = player.input
                if (grounded && (input.forwardImpulse != 0f || input.leftImpulse != 0f) &&
                    player.walkDist > player.walkDistO
                ) {
                    // Position packets adjust xo/zo. Only count actual movement within this tick.
                    val step = hypot(player.x - player.xo, player.z - player.zo)
                    if (step <= 1.0) walked += step
                    if (walked >= 500.0) {
                        walked -= 500.0
                        trigger("walk_distance")
                    }
                }
            }
        }
        grounded = onGround
        fallDistance = player.fallDistance
        riding = passenger
        swimming = isSwimming
        gliding = isGliding
    }

    private fun checkBiome(player: LocalPlayer, trigger: (String) -> Unit) {
        val level = player.level()
        val pos = player.blockPosition()
        if (level.chunkSource.getChunkNow(pos.x shr 4, pos.z shr 4) == null) {
            candidate = null
            return
        }
        val current = level.getBiome(pos).value()
        when {
            biome == null -> biome = current
            current === biome -> candidate = null
            current !== candidate -> {
                candidate = current
                candidateSince = player.tickCount
            }
            player.tickCount - candidateSince >= 100 -> {
                biome = current
                candidate = null
                trigger("biome_change")
            }
        }
    }
}
