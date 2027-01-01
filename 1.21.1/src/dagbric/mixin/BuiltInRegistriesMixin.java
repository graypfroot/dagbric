package dagbric.mixin;

import daggry.loader.Hooks;

import net.minecraft.core.registries.BuiltInRegistries;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BuiltInRegistries.class)
abstract class BuiltInRegistriesMixin {
    @Inject(method = "bootStrap", at = @At("RETURN"))
    private static void dagbric$ready(CallbackInfo info) {
        Hooks.ready();
    }
}
