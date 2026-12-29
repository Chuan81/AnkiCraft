package io.github.chuan81.ankicraft

import com.mojang.logging.LogUtils
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerEvent

@Mod(AnkiCraft.MOD_ID)
object AnkiCraft {
    const val MOD_ID = "ankicraft"
    private val logger = LogUtils.getLogger()

    init {
        NeoForge.EVENT_BUS.addListener(::onPlayerLogin)
        logger.info("AnkiCraft initialized")
    }

    private fun onPlayerLogin(event: PlayerEvent.PlayerLoggedInEvent) {
        if (!event.entity.level().isClientSide) {
            logger.debug("AnkiCraft received a player login")
        }
    }
}
