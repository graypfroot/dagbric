package dagbric.mixin;

import io.netty.channel.Channel;

import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.login.ClientLoginPacketListener;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
abstract class ConnectionReadMixin {
    @Shadow private Channel channel;
    @Shadow private PacketListener packetListener;

    @Inject(method = "tick", at = @At("RETURN"))
    private void dagbric$keepReading(CallbackInfo info) {
        if (channel != null && packetListener instanceof ClientLoginPacketListener && channel.config().isAutoRead()) channel.read();
    }
}
