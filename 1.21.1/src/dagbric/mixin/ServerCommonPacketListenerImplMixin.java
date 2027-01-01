package dagbric.mixin;

import daggry.loader.Packets;
import daggry.loader.Track;

import net.minecraft.network.PacketListener;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
abstract class ServerCommonPacketListenerImplMixin {
    @Inject(method = "handlePong", at = @At("HEAD"), cancellable = true)
    private void dagbric$pong(ServerboundPongPacket packet, CallbackInfo info) {
        if (Track.pong((PacketListener) this, packet, packet.getId())) info.cancel();
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V", at = @At("HEAD"), cancellable = true)
    private void dagbric$sending(Packet<?> packet, PacketSendListener then, CallbackInfo info) {
        if (Packets.sending((PacketListener) this, packet)) info.cancel();
    }
}
