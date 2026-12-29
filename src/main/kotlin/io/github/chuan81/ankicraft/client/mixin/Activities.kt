package io.github.chuan81.ankicraft.client.mixin

import io.github.chuan81.ankicraft.client.ReviewEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientPacketListener
import net.minecraft.client.multiplayer.MultiPlayerGameMode
import net.minecraft.core.BlockPos
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket
import net.minecraft.world.entity.EntityEvent
import net.minecraft.world.entity.item.ItemEntity
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

/** Read-only client observations. No custom network channel or server installation. */
@Mixin(ClientPacketListener::class)
abstract class PickupMixin {
    @Inject(method = ["handleTakeItemEntity"], at = [At("HEAD")])
    private fun onPickup(packet: ClientboundTakeItemEntityPacket, ci: CallbackInfo) {
        val client = Minecraft.getInstance()
        // Vanilla schedules the same packet again on the main thread.
        if (!client.isSameThread || packet.playerId != client.player?.id) return
        if (client.level?.getEntity(packet.itemId) is ItemEntity) ReviewEvents.signal("pickup")
    }

    @Inject(method = ["handleEntityEvent"], at = [At("RETURN")])
    private fun onBreak(packet: ClientboundEntityEventPacket, ci: CallbackInfo) {
        if (packet.eventId != EntityEvent.MAINHAND_BREAK) return
        val player = Minecraft.getInstance().player ?: return
        if (packet.getEntity(player.level()) === player) ReviewEvents.signal("tool_break")
    }
}

@Mixin(MultiPlayerGameMode::class)
abstract class MiningMixin {
    @Inject(method = ["destroyBlock"], at = [At("RETURN")])
    private fun afterMining(pos: BlockPos, ci: CallbackInfoReturnable<Boolean>) {
        if (ci.returnValueZ) ReviewEvents.mined()
    }
}
