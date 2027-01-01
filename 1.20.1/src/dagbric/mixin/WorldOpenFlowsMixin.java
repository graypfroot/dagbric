package dagbric.mixin;

import daggry.loader.ClientHooks;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldOpenFlows.class)
abstract class WorldOpenFlowsMixin {
    @Inject(method = "loadLevel", at = @At("HEAD"), cancellable = true)
    private void dagbric$open(Screen back, String world, CallbackInfo info) {
        if (ClientHooks.openWorld((WorldOpenFlows) (Object) this, back, world)) info.cancel();
    }
}
