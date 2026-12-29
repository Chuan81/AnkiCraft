package io.github.chuan81.ankicraft.client

import net.minecraft.client.player.LocalPlayer
import net.minecraft.core.Holder
import net.minecraft.world.effect.MobEffect

/** One instance per local player. The first live tick establishes the baseline. */
internal class EncounterEvents {
    private var initialized = false
    private var health = 0f
    private var belowMaxHealth = false
    private var hurtTime = 0
    private var lastHitTick: Int? = null
    private var hungry = false
    private val effects = ArrayList<Holder<MobEffect>>()

    fun tick(player: LocalPlayer, trigger: (String) -> Unit) {
        if (!player.isAlive) {
            initialized = false
            lastHitTick = null
            effects.clear()
            return
        }

        val now = player.tickCount
        val currentHealth = player.health
        val maxHealth = player.maxHealth
        val needsFood = player.foodData.needsFood()
        if (initialized) {
            if (belowMaxHealth && currentHealth > health && currentHealth >= maxHealth) {
                trigger("recover_health")
            }
            if (hungry && !needsFood) trigger("full_hunger")

            // Hurt animation also catches hits absorbed by temporary hearts.
            // A max-health reduction alone should not start the combat timer.
            if (player.hurtTime > hurtTime || currentHealth < minOf(health, maxHealth)) {
                lastHitTick = now
            }
            val hit = lastHitTick
            if (hit != null && now - hit >= 200) {
                lastHitTick = null
                trigger("combat_end")
            }
        }

        // Compare effect types, so a refresh is ignored and a same-size swap is detected.
        val active = player.activeEffectsMap
        var removed = false
        for (i in effects.indices) {
            if (!active.containsKey(effects[i])) {
                removed = true
                break
            }
        }
        if (removed || effects.size != active.size) {
            effects.clear()
            effects.addAll(active.keys)
        }
        if (removed) trigger("effect_end")

        health = currentHealth
        belowMaxHealth = currentHealth < maxHealth
        hurtTime = player.hurtTime
        hungry = needsFood
        initialized = true
    }
}
