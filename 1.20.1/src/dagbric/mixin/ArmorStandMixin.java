package dagbric.mixin;

import daggry.loader.Events;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ArmorStand.class)
abstract class ArmorStandMixin {
    @Inject(method = "interactAt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isSpectator()Z"), cancellable = true)
    private void dagbric$touched(Player player, Vec3 where, InteractionHand hand, CallbackInfoReturnable<InteractionResult> info) {
        if (!player.isSpectator() && Events.touched(player, (ArmorStand) (Object) this, hand)) info.setReturnValue(InteractionResult.FAIL);
    }
}
