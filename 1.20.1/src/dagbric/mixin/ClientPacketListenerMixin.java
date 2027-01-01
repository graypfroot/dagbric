package dagbric.mixin;

import daggry.loader.ClientHooks;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void dagbric$arrived(ClientboundCustomPayloadPacket packet, CallbackInfo info) {
        if (ClientHooks.arrived((ClientPacketListener) (Object) this, packet)) info.cancel();
    }
}
