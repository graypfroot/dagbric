package dagbric.mixin;

import daggry.loader.ClientHooks;

import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "onGameLoadFinished", at = @At("HEAD"))
    private void dagbric$started(CallbackInfo info) {
        ClientHooks.started();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void dagbric$tick(CallbackInfo info) {
        ClientHooks.tick();
    }

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void dagbric$keys(CallbackInfo info) {
        ClientHooks.checkKeys();
    }

    @Inject(method = "emergencySaveAndCrash", at = @At("HEAD"))
    private void dagbric$crashing(CrashReport report, CallbackInfo info) {
        ClientHooks.crashing();
    }

    @Inject(method = "crash", at = @At("HEAD"), cancellable = true)
    private static void dagbric$crashed(Minecraft game, File folder, CrashReport report, CallbackInfo info) {
        if (ClientHooks.crashed(game, report)) info.cancel();
    }
}
