package dagbric.mixin;

import daggry.loader.Hooks;

import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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

    @Inject(method = "emergencySave", at = @At("HEAD"))
    private void dagbric$crashing(CallbackInfo info) {
        Hooks.crashing();
    }

    @Inject(method = "crash", at = @At("HEAD"), cancellable = true)
    private static void dagbric$crashed(CrashReport report, CallbackInfo info) {
        if (Hooks.crashed(report)) info.cancel();
    }
}
