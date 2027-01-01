package dagbric.mixin;

import daggry.loader.Track;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.waypoints.WaypointTransmitter;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WaypointTransmitter.class)
interface WaypointTransmitterMixin {
    @Inject(method = "doesSourceIgnoreReceiver", at = @At("HEAD"), cancellable = true)
    private static void dagbric$hide(LivingEntity from, ServerPlayer viewer, CallbackInfoReturnable<Boolean> info) {
        if (Track.hidden(from, viewer)) info.setReturnValue(true);
    }
}
