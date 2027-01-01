package dagbric.mixin;

import daggry.loader.ClientHooks;

import net.minecraft.client.gui.screens.TitleScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
abstract class TitleScreenMixin {
    @Inject(method = "init", at = @At("RETURN"))
    private void dagbric$errors(CallbackInfo info) {
        ClientHooks.titleScreen((TitleScreen) (Object) this);
    }
}
