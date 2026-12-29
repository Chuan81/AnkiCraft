package io.github.chuan81.ankicraft.client

import net.minecraft.network.chat.Component
import net.neoforged.neoforge.common.ModConfigSpec
import net.neoforged.neoforge.common.TranslatableEnum

internal enum class Mode : TranslatableEnum {
    OFFLINE, ANKI_CONNECT;

    override fun getTranslatedName(): Component =
        Component.translatable("ankicraft.configuration.mode.${name.lowercase()}")
}

private enum class Risk : TranslatableEnum {
    OFF, LOW, MEDIUM, HIGH;

    override fun getTranslatedName(): Component =
        Component.translatable("ankicraft.configuration.risk.${name.lowercase()}")
}

internal data class SourceSettings(val mode: Mode, val deck: String, val port: Int)

internal object ReviewConfig {
    private val builder = ModConfigSpec.Builder()
    private val mode = builder.comment("OFFLINE uses config/ankicraft/cards.tsv. ANKI_CONNECT grades real Anki cards.")
        .defineEnum("mode", Mode.OFFLINE)
    private val deck = builder.comment("Anki deck name. Empty selects all decks.")
        .define("deck", "")
    private val port = builder.comment("AnkiConnect on 127.0.0.1 only.")
        .defineInRange("port", 8765, 1, 65535)
    val groupSize = builder.comment("Cards per review group.")
        .defineInRange("groupSize", 3, 1, 20)
    val pauseSingleplayer = builder.comment("Pause while reviewing in singleplayer.")
        .define("pauseSingleplayer", true)
    val rewards = builder.comment("Enable review rewards.")
        .define("rewards", false)
    val cooldown = builder.comment("Minimum seconds between automatic prompts.")
        .defineInRange("cooldown", 180, 0, 86400)

    private val wakeUp = builder.comment("Risk after waking up. OFF disables this event.")
        .defineEnum("wakeUp", Risk.LOW)
    private val eat = builder.comment("Risk after eating. OFF disables this event.")
        .defineEnum("eat", Risk.MEDIUM)
    private val levelUp = builder.comment("Risk after gaining a level. OFF disables this event.")
        .defineEnum("levelUp", Risk.HIGH)

    private val lowChance = builder.comment("Review chance (%) for low-risk events.")
        .defineInRange("lowChance", 30, 0, 100)
    private val mediumChance = builder.comment("Review chance (%) for medium-risk events.")
        .defineInRange("mediumChance", 15, 0, 100)
    private val highChance = builder.comment("Review chance (%) for high-risk events.")
        .defineInRange("highChance", 5, 0, 100)
    val spec: ModConfigSpec = builder.build()

    fun source() = SourceSettings(mode.get(), deck.get().trim(), port.get())

    fun chanceFor(event: String): Int {
        val risk = when (event) {
            "wake_up" -> wakeUp.get()
            "eat" -> eat.get()
            "level_up" -> levelUp.get()
            else -> Risk.OFF
        }
        return when (risk) {
            Risk.OFF -> 0
            Risk.LOW -> lowChance.get()
            Risk.MEDIUM -> mediumChance.get()
            Risk.HIGH -> highChance.get()
        }
    }
}
