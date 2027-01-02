package dagbric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import daggry.loader.Events;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "die", at = @At("HEAD"))
    private void dagbric$died(DamageSource from, CallbackInfo info) {
        Events.died((LivingEntity) (Object) this, from);
    }

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, order = 900)
    private float dagbric$damage(float damage, DamageSource from) {
        return Events.hurt((LivingEntity) (Object) this, from, damage);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true, order = 1100)
    private void dagbric$hurt(DamageSource from, float damage, CallbackInfoReturnable<Boolean> info) {
        if (damage < 0) info.setReturnValue(Events.landed());
    }

    @WrapOperation(method = "trapdoorUsableAsLadder", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean dagbric$ladder(BlockState state, Block block, Operation<Boolean> is) {
        return is.call(state, block) || state.getBlock() instanceof LadderBlock;
    }
}
