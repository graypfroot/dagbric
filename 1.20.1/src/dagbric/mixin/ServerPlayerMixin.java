package dagbric.mixin;

import daggry.loader.Events;
import daggry.loader.Track;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @Inject(method = "broadcastToPlayer", at = @At("HEAD"), cancellable = true)
    private void dagbric$hide(ServerPlayer viewer, CallbackInfoReturnable<Boolean> info) {
        if (Track.hidden((ServerPlayer) (Object) this, viewer)) info.setReturnValue(false);
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void dagbric$died(DamageSource from, CallbackInfo info) {
        Events.died((ServerPlayer) (Object) this, from);
    }
}
