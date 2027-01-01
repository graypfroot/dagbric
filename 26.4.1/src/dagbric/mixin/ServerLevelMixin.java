package dagbric.mixin;

import daggry.loader.Track;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void dagbric$ticked(CallbackInfo info) {
        Track.record((ServerLevel) (Object) this);
    }
}
