package dagbric.mixin;

import daggry.loader.Hooks;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.Commands;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
abstract class CommandsMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void dagbric$commands(Commands.CommandSelection kind, CommandBuildContext context, CallbackInfo info) {
        Hooks.commands(((Commands) (Object) this).getDispatcher(), context);
    }
}
