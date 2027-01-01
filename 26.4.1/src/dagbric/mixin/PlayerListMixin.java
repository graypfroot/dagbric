package dagbric.mixin;

import daggry.loader.Events;

import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerList.class)
abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void dagbric$joined(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo info) {
        Events.joined(player);
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void dagbric$left(ServerPlayer player, CallbackInfo info) {
        Events.left(player);
    }

    @Inject(method = "respawn", at = @At("RETURN"))
    private void dagbric$respawned(ServerPlayer old, boolean alive, Entity.RemovalReason why, CallbackInfoReturnable<ServerPlayer> info) {
        if (!alive) Events.respawned(info.getReturnValue());
    }
}
