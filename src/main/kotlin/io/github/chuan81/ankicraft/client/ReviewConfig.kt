package io.github.chuan81.ankicraft.client

import net.neoforged.neoforge.common.ModConfigSpec

internal enum class Mode { OFFLINE, ANKI_CONNECT }

internal data class SourceSettings(val mode: Mode, val deck: String, val port: Int)

internal object ReviewConfig {
    private val builder = ModConfigSpec.Builder()
    private val mode = builder.comment("OFFLINE uses config/ankicraft/cards.tsv. ANKI_CONNECT grades real Anki cards.")
        .defineEnum("mode", Mode.OFFLINE)
    private val deck = builder.comment("Anki deck name. Empty selects all decks.")
        .define("deck", "")
    private val port = builder.comment("AnkiConnect on 127.0.0.1 only.")
        .defineInRange("port", 8765, 1, 65535)
    val chance = builder.comment("Chance per event in percent. Zero disables automatic reviews.")
        .defineInRange("chance", 20, 0, 100)
    val cooldown = builder.comment("Minimum seconds between automatic prompts.")
        .defineInRange("cooldown", 180, 0, 86400)
    private val levelUp = builder.define("levelUp", true)
    private val eat = builder.define("eat", true)
    private val wakeUp = builder.define("wakeUp", true)
    val spec: ModConfigSpec = builder.build()

    fun source() = SourceSettings(mode.get(), deck.get().trim(), port.get())

    fun enabled(event: String) = when (event) {
        "level_up" -> levelUp.get()
        "eat" -> eat.get()
        "wake_up" -> wakeUp.get()
        else -> false
    }
}
