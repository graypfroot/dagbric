package dagbric.mixin;

import daggry.loader.Packets;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;

import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PacketUtils.class)
abstract class PacketUtilsMixin {
    @WrapWithCondition(method = "lambda$ensureRunningOnSameThread$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/Packet;handle(Lnet/minecraft/network/PacketListener;)V"))
    private static boolean dagbric$handling(Packet<?> packet, PacketListener listener) {
        return !Packets.handling(packet, listener);
    }
}
