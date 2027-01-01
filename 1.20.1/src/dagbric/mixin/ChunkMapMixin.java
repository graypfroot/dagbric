package dagbric.mixin;

import daggry.loader.Track;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {
    @Shadow @Final ServerLevel level;

    @Inject(method = "tick()V", at = @At("RETURN"))
    private void dagbric$ticked(CallbackInfo info) {
        Track.record(level);
    }
}
