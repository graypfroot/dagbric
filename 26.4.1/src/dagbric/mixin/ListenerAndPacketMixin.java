package dagbric.mixin;

import daggry.loader.Packets;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;

import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.network.PacketProcessor$ListenerAndPacket")
abstract class ListenerAndPacketMixin {
    @WrapWithCondition(method = "handle", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/Packet;handle(Lnet/minecraft/network/PacketListener;)V"))
    private boolean dagbric$handling(Packet<?> packet, PacketListener listener) {
        return !Packets.handling(packet, listener);
    }
}
