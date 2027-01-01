package dagbric.mixin;

import daggry.loader.Events;
import daggry.loader.FabricSync;
import daggry.loader.Hooks;

import net.minecraft.server.MinecraftServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Inject(method = "loadLevel", at = @At("RETURN"))
    private void dagbric$loaded(CallbackInfo info) {
        Hooks.worldLoaded((MinecraftServer) (Object) this);
        FabricSync.relax();
    }

    @Inject(method = "saveAllChunks", at = @At("HEAD"))
    private void dagbric$saving(CallbackInfoReturnable<Boolean> info) {
        Hooks.worldSaving();
    }

    @Inject(method = "stopServer", at = @At("RETURN"))
    private void dagbric$closed(CallbackInfo info) {
        Hooks.worldClosed();
    }

    @Inject(method = "tickChildren", at = @At("HEAD"))
    private void dagbric$tick(CallbackInfo info) {
        Events.tick();
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void dagbric$stopping(CallbackInfo info) {
        Hooks.stopping((MinecraftServer) (Object) this);
    }
}
