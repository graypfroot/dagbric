package dagbric.mixin;

import daggry.loader.Logins;

import com.mojang.authlib.GameProfile;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.login.ServerboundCustomQueryAnswerPacket;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = ServerLoginPacketListenerImpl.class, priority = 500)
abstract class ServerLoginPacketListenerImplMixin {
    @Shadow @Final private Connection connection;
    @Unique private boolean dagbric$ours;

    @Inject(method = "verifyLoginAndFinishConnectionSetup", at = @At("HEAD"), cancellable = true)
    private void dagbric$hold(GameProfile profile, CallbackInfo info) {
        if (Logins.hold((ServerLoginPacketListenerImpl) (Object) this, connection, profile)) info.cancel();
    }

    @Inject(method = "handleCustomQueryPacket", at = @At("HEAD"))
    private void dagbric$answered(ServerboundCustomQueryAnswerPacket packet, CallbackInfo info) {
        dagbric$ours = Logins.answered(connection, packet);
    }

    @Inject(method = "handleCustomQueryPacket", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerLoginPacketListenerImpl;disconnect(Lnet/minecraft/network/chat/Component;)V"), cancellable = true)
    private void dagbric$keep(ServerboundCustomQueryAnswerPacket packet, CallbackInfo info) {
        if (dagbric$ours) info.cancel();
    }
}
