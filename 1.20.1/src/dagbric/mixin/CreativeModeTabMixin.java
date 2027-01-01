package dagbric.mixin;

import daggry.loader.Hooks;

import net.minecraft.world.item.CreativeModeTab;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreativeModeTab.class)
abstract class CreativeModeTabMixin {
    @Inject(method = "buildContents", at = @At("RETURN"))
    private void dagbric$fill(CallbackInfo info) {
        Hooks.fillTab((CreativeModeTab) (Object) this);
    }
}
