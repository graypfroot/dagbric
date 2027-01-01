package dagbric.mixin;

import daggry.loader.ClientHooks;

import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.LevelStorageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldOpenFlows.class)
abstract class WorldOpenFlowsMixin {
    @Inject(method = "openWorldLoadLevelData", at = @At("HEAD"), cancellable = true)
    private void dagbric$open(LevelStorageSource.LevelStorageAccess world, Runnable back, CallbackInfo info) {
        if (ClientHooks.openWorld((WorldOpenFlows) (Object) this, world, back)) info.cancel();
    }
}
