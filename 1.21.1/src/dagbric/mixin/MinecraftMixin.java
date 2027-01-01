package dagbric.mixin;

import daggry.loader.Hooks;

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
        Hooks.started();
    }

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void dagbric$keys(CallbackInfo info) {
        Hooks.checkKeys();
    }

    @Inject(method = "emergencySaveAndCrash", at = @At("HEAD"))
    private void dagbric$crashing(CrashReport report, CallbackInfo info) {
        Hooks.crashing();
    }

    @Inject(method = "crash", at = @At("HEAD"), cancellable = true)
    private static void dagbric$crashed(Minecraft game, File folder, CrashReport report, CallbackInfo info) {
        if (Hooks.crashed(game, report)) info.cancel();
    }
}
