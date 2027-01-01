package dagbric.mixin;

import daggry.loader.Events;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void dagbric$touched(Entity entity, InteractionHand hand, CallbackInfoReturnable<InteractionResult> info) {
        if (Events.touched((Player) (Object) this, entity, hand)) info.setReturnValue(InteractionResult.FAIL);
    }
}
