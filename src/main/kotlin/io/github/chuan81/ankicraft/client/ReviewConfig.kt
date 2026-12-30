package io.github.chuan81.ankicraft.client

import net.minecraft.network.chat.Component
import net.neoforged.neoforge.common.ModConfigSpec
import net.neoforged.neoforge.common.TranslatableEnum

internal enum class Mode : TranslatableEnum {
    OFFLINE, ANKI_CONNECT;

    override fun getTranslatedName(): Component =
        Component.translatable("ankicraft.configuration.mode.${name.lowercase()}")
}

internal enum class StudyMode : TranslatableEnum {
    CLASSIC, TYPING, GUIDED;

    override fun getTranslatedName(): Component =
        Component.translatable("ankicraft.configuration.studyMode.${name.lowercase()}")
}

private enum class Risk : TranslatableEnum {
    OFF, LOW, MEDIUM, HIGH;

    override fun getTranslatedName(): Component =
        Component.translatable("ankicraft.configuration.risk.${name.lowercase()}")
}

internal data class SourceSettings(val mode: Mode, val deck: String, val port: Int, val reverseCards: Boolean, val offlineDeck: String, val tag: String = "")

internal object ReviewConfig {
    private val builder = ModConfigSpec.Builder()
    private val mode = builder.comment("OFFLINE uses the selected local deck. ANKI_CONNECT grades real Anki cards.")
        .defineEnum("mode", Mode.OFFLINE)
    private val reverseCards = builder.comment("Review offline cards in both directions with separate schedules.")
        .define("reverseCards", false)
    private val offlineDeck = builder.comment("Offline deck ID (1-32 Unicode letters, digits, _ or -). Empty uses the original files.")
        .define("offlineDeck", "")
    private val deck = builder.comment("Anki deck name. Empty selects all decks.")
        .define("deck", "")
    private val tag = builder.comment("One exact Anki tag without spaces. Empty disables tag filtering.")
        .define("tag", "")
    private val port = builder.comment("AnkiConnect on 127.0.0.1 only.")
        .defineInRange("port", 8765, 1, 65535)
    val studyMode = builder.comment("Card front style: CLASSIC, TYPING or GUIDED.")
        .defineEnum("studyMode", StudyMode.CLASSIC)
    val groupSize = builder.comment("Cards per review group.")
        .defineInRange("groupSize", 3, 1, 20)
    val dailyGoal = builder.comment("Saved grades per local day across worlds. Zero disables tracking.")
        .defineInRange("dailyGoal", 10, 0, 1000)
    val pauseSingleplayer = builder.comment("Pause while reviewing in singleplayer.")
        .define("pauseSingleplayer", true)
    val rewards = builder.comment("Enable review rewards.")
        .define("rewards", true)
    val cooldown = builder.comment("Minimum seconds between automatic prompts.")
        .defineInRange("cooldown", 180, 0, 86400)
    val alertRadius = builder.comment("Delay automatic reviews near visible enemies (blocks, 0 disables).")
        .defineInRange("alertRadius", 0, 0, 32)
    val quietMinutes = builder.comment("Minutes to silence automatic reviews when using the quiet key.")
        .defineInRange("quietMinutes", 10, 1, 120)
    val inviteOnly = builder.comment("Show a six-second reminder instead of automatically opening cards.")
        .define("inviteOnly", false)

    // New events use their ID as the TOML key. Only the original keys need aliases.
    private val risks = buildMap<String, ModConfigSpec.EnumValue<Risk>> {
        fun register(id: String, default: Risk, key: String = id) {
            check(id !in this) { "Duplicate review event: $id" }
            put(id, builder.defineEnum(key, default))
        }

        register("wake_up", Risk.LOW, "wakeUp")
        register("eat", Risk.MEDIUM)
        register("level_up", Risk.HIGH, "levelUp")

        builder.push("exploration")
        register("biome_change", Risk.HIGH)
        register("walk_distance", Risk.OFF)
        register("dismount", Risk.MEDIUM)
        register("land", Risk.OFF)
        register("stop_swimming", Risk.OFF)
        register("stop_gliding", Risk.OFF)
        register("dimension_change", Risk.OFF)
        register("respawn", Risk.OFF)
        builder.pop()

        builder.push("interaction")
        register("close_inventory", Risk.OFF)
        register("close_container", Risk.OFF)
        register("close_crafting", Risk.OFF)
        register("close_furnace", Risk.OFF)
        register("close_trade", Risk.MEDIUM)
        register("close_enchant", Risk.LOW)
        register("close_anvil", Risk.LOW)
        register("close_book", Risk.LOW)
        builder.pop()

        builder.push("survival")
        register("combat_end", Risk.HIGH)
        register("recover_health", Risk.OFF)
        register("effect_end", Risk.OFF)
        register("tool_break", Risk.OFF)
        register("full_hunger", Risk.OFF)
        register("drink", Risk.OFF)
        builder.pop()

        builder.push("gathering")
        register("mine_blocks", Risk.OFF)
        register("pickup", Risk.OFF)
        register("fish", Risk.OFF)
        builder.pop()
    }

    private val lowChance = builder.comment("Review chance (%) for low-risk events.")
        .defineInRange("lowChance", 30, 0, 100)
    private val mediumChance = builder.comment("Review chance (%) for medium-risk events.")
        .defineInRange("mediumChance", 15, 0, 100)
    private val highChance = builder.comment("Review chance (%) for high-risk events.")
        .defineInRange("highChance", 5, 0, 100)
    val spec: ModConfigSpec = builder.build()

    fun source(): SourceSettings {
        val selected = mode.get()
        return if (selected == Mode.OFFLINE) {
            SourceSettings(selected, "", 0, reverseCards.get(), offlineDeck.get())
        } else {
            SourceSettings(selected, deck.get().trim(), port.get(), false, "", tag.get().trim())
        }
    }

    fun chanceFor(event: String): Int {
        return when (risks[event]?.get() ?: Risk.OFF) {
            Risk.OFF -> 0
            Risk.LOW -> lowChance.get()
            Risk.MEDIUM -> mediumChance.get()
            Risk.HIGH -> highChance.get()
        }
    }
}
