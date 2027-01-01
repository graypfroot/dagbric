package dagbric.mixin;

import daggry.loader.ClientHooks;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
abstract class OptionsMixin {
    @Shadow @Final @Mutable public KeyMapping[] keyMappings;
    @Unique private boolean dagbric$added;

    @Inject(method = "load", at = @At("HEAD"))
    private void dagbric$keys(CallbackInfo info) {
        if (dagbric$added) return;
        dagbric$added = true;
        keyMappings = ClientHooks.addKeys(keyMappings);
    }
}
