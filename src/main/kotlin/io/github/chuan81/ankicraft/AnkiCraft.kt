package io.github.chuan81.ankicraft

import com.mojang.logging.LogUtils
import io.github.chuan81.ankicraft.client.ReviewClient
import net.neoforged.fml.common.Mod
import thedarkcolour.kotlinforforge.neoforge.forge.DIST
import thedarkcolour.kotlinforforge.neoforge.forge.LOADING_CONTEXT
import thedarkcolour.kotlinforforge.neoforge.forge.MOD_BUS

@Mod(AnkiCraft.MOD_ID)
object AnkiCraft {
    const val MOD_ID = "ankicraft"

    init {
        if (DIST.isClient) ReviewClient.register(LOADING_CONTEXT.activeContainer, MOD_BUS)
        LogUtils.getLogger().info("AnkiCraft initialized")
    }
}
