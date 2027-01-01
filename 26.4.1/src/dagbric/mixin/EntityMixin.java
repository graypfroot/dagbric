package dagbric.mixin;

import daggry.loader.Track;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class EntityMixin {
    @Inject(method = "broadcastToPlayer", at = @At("HEAD"), cancellable = true)
    private void dagbric$hide(ServerPlayer viewer, CallbackInfoReturnable<Boolean> info) {
        if (Track.hidden((Entity) (Object) this, viewer)) info.setReturnValue(false);
    }
}
