package dagbric.mixin;

import daggry.loader.Hooks;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void dagbric$ticked(CallbackInfo info) {
        Hooks.levelTicked((ServerLevel) (Object) this);
    }

    @Inject(method = "startTickingChunk", at = @At("HEAD"))
    private void dagbric$started(LevelChunk chunk, CallbackInfo info) {
        Hooks.started((ServerLevel) (Object) this, chunk);
    }
}
