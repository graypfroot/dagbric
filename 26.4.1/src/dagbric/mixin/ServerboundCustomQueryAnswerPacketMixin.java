package dagbric.mixin;

import daggry.loader.Wire;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.login.ServerboundCustomQueryAnswerPacket;
import net.minecraft.network.protocol.login.custom.CustomQueryAnswerPayload;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ServerboundCustomQueryAnswerPacket.class, priority = 1500)
abstract class ServerboundCustomQueryAnswerPacketMixin {
    @Inject(method = "readPayload", at = @At("HEAD"), cancellable = true)
    private static void dagbric$read(int id, FriendlyByteBuf from, CallbackInfoReturnable<CustomQueryAnswerPayload> info) {
        CustomQueryAnswerPayload ours = Wire.readAnswer(id, from);
        if (ours != null) info.setReturnValue(ours);
    }
}
