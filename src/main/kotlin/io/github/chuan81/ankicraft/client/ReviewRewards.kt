package io.github.chuan81.ankicraft.client

import net.minecraft.client.Minecraft
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal object ReviewRewards {
    private data class Reward(val item: Item, val key: String, val fallback: String)

    private val rewards = listOf(
        Reward(Items.WHEAT_SEEDS, "reward.ankicraft.seeds", "Seeds of Knowledge"),
        Reward(Items.FEATHER, "reward.ankicraft.feather", "Quill of Total Recall"),
        Reward(Items.STICK, "reward.ankicraft.stick", "Memory Stick"),
        Reward(Items.PAPER, "reward.ankicraft.paper", "Flashcard in Training")
    )

    fun give() {
        val client = Minecraft.getInstance()
        val server = client.singleplayerServer ?: return
        val localPlayer = client.player ?: return
        if (!client.isLocalServer || server.isPublished || !localPlayer.isAlive) return
        val uuid = localPlayer.uuid

        server.execute {
            // The world may have closed or opened to LAN while this task was queued.
            if (client.singleplayerServer !== server || !client.isLocalServer ||
                server.isPublished || !server.isRunning || client.player?.uuid != uuid
            ) return@execute

            val player = server.playerList.players.singleOrNull() ?: return@execute
            if (player.uuid != uuid || !server.isSingleplayerOwner(player.gameProfile) ||
                !player.isAlive || player.hasDisconnected()
            ) return@execute

            val reward = rewards.random()
            val stack = ItemStack(reward.item)
            stack.set(DataComponents.CUSTOM_NAME, Component.translatableWithFallback(reward.key, reward.fallback))
            player.inventory.placeItemBackInInventory(stack)
        }
    }
}
