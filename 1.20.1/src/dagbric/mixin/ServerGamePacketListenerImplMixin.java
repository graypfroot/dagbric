package dagbric.mixin;

import daggry.loader.Arrivals;
import daggry.loader.Events;
import daggry.loader.Packets;
import daggry.loader.Track;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundPongPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
    @WrapOperation(method = "broadcastChatMessage", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V"))
    private void dagbric$said(PlayerList list, PlayerChatMessage message, ServerPlayer player, ChatType.Bound how, Operation<Void> original) {
        if (!Events.said(player, message.signedContent())) original.call(list, message, player, how);
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V", at = @At("HEAD"), cancellable = true)
    private void dagbric$sending(Packet<?> packet, PacketSendListener then, CallbackInfo info) {
        if (Packets.sending((ServerGamePacketListenerImpl) (Object) this, packet)) info.cancel();
    }

    @WrapOperation(method = "handleInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private AABB dagbric$reach(Entity target, Operation<AABB> original) {
        return Track.reach(target, (ServerGamePacketListenerImpl) (Object) this);
    }

    @Inject(method = "handlePong", at = @At("HEAD"), cancellable = true)
    private void dagbric$pong(ServerboundPongPacket packet, CallbackInfo info) {
        if (Track.pong((ServerGamePacketListenerImpl) (Object) this, packet, packet.getId())) info.cancel();
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void dagbric$arrived(ServerboundCustomPayloadPacket packet, CallbackInfo info) {
        if (Arrivals.server((ServerGamePacketListenerImpl) (Object) this, packet)) info.cancel();
    }
}
