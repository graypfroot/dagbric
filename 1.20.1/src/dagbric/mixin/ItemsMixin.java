package dagbric.mixin;

import daggry.loader.Hooks;

import net.minecraft.world.item.Items;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Items.class)
abstract class ItemsMixin {
    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void dagbric$items(CallbackInfo info) {
        Hooks.items();
    }
}
