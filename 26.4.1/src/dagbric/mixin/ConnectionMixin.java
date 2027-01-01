package dagbric.mixin;

import daggry.loader.Packets;

import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
abstract class ConnectionMixin {
    @Inject(method = "genericsFtw", at = @At("HEAD"))
    private static void dagbric$arriving(Packet<?> packet, PacketListener listener, CallbackInfo info) {
        Packets.arriving(packet, listener);
    }
}
