package dagbric.mixin;

import daggry.loader.Events;
import daggry.loader.Track;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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
        Events.joined(connection, player);
    }

    @Inject(method = "broadcast", at = @At("HEAD"), cancellable = true)
    private void dagbric$quiet(Player from, double x, double y, double z, double range, ResourceKey<Level> world, Packet<?> packet, CallbackInfo info) {
        if (Track.quiet((PlayerList) (Object) this, from, x, y, z, range, world, packet)) info.cancel();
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
