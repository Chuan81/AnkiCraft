package io.github.chuan81.ankicraft.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen
import net.minecraft.client.gui.screens.inventory.AnvilScreen
import net.minecraft.client.gui.screens.inventory.BookEditScreen
import net.minecraft.client.gui.screens.inventory.BookViewScreen
import net.minecraft.client.gui.screens.inventory.ContainerScreen
import net.minecraft.client.gui.screens.inventory.CraftingScreen
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.DispenserScreen
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen
import net.minecraft.client.gui.screens.inventory.HopperScreen
import net.minecraft.client.gui.screens.inventory.HorseInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.client.gui.screens.inventory.MerchantScreen
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen
import net.minecraft.client.player.LocalPlayer

internal class ActionEvents {
    private var pendingClose: String? = null

    fun tick(player: LocalPlayer, trigger: (String) -> Unit) {
        val client = Minecraft.getInstance()
        val previous = pendingClose
        pendingClose = null
        if (client.player !== player || client.level !== player.level() ||
            client.overlay != null || !player.isAlive
        ) return

        // Only a direct return to gameplay counts. Switching screens replaces
        // or clears the pending action, including during level loading.
        pendingClose = when (client.screen) {
            is InventoryScreen, is CreativeModeInventoryScreen -> "close_inventory"
            is ContainerScreen, is ShulkerBoxScreen, is HopperScreen,
            is DispenserScreen, is HorseInventoryScreen -> "close_container"
            is CraftingScreen -> "close_crafting"
            is AbstractFurnaceScreen<*> -> "close_furnace"
            is MerchantScreen -> "close_trade"
            is EnchantmentScreen -> "close_enchant"
            is AnvilScreen -> "close_anvil"
            is BookViewScreen, is BookEditScreen -> "close_book"
            null -> {
                if (previous != null && player.containerMenu === player.inventoryMenu) trigger(previous)
                return
            }
            else -> null
        }
    }
}
