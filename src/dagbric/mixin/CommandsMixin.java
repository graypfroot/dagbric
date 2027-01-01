package dagbric.mixin;

import daggry.loader.Hooks;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
abstract class CommandsMixin {
    @Inject(method = "registerVanillaCommands", at = @At("RETURN"))
    private static void dagbric$commands(CommandDispatcher<CommandSourceStack> to, Commands.CommandSelection kind, CommandBuildContext context, CallbackInfo info) {
        Hooks.commands(to);
    }
}
