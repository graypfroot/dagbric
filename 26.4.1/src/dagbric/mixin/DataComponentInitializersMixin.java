package dagbric.mixin;

import daggry.loader.Hooks;

import net.minecraft.core.component.DataComponentInitializers;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.core.component.DataComponentInitializers$1", priority = 1500)
abstract class DataComponentInitializersMixin {
    @Inject(method = "apply", at = @At("RETURN"))
    private void dagbric$bound(CallbackInfo info) {
        Hooks.bound((DataComponentInitializers.PendingComponents<?>) (Object) this);
    }
}
