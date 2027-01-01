package dagbric.mixin;

import daggry.loader.Wire;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.login.ClientboundCustomQueryPacket;
import net.minecraft.network.protocol.login.custom.CustomQueryPayload;
import net.minecraft.resources.ResourceLocation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ClientboundCustomQueryPacket.class, priority = 1500)
abstract class ClientboundCustomQueryPacketMixin {
    @Inject(method = "readPayload", at = @At("HEAD"), cancellable = true)
    private static void dagbric$read(ResourceLocation id, FriendlyByteBuf from, CallbackInfoReturnable<CustomQueryPayload> info) {
        CustomQueryPayload ours = Wire.readAsk(id, from);
        if (ours != null) info.setReturnValue(ours);
    }
}
