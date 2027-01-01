package dagbric.mixin;

import daggry.loader.Events;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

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

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, order = 900)
    private float dagbric$damage(float damage, ServerLevel level, DamageSource from) {
        return Events.hurt((LivingEntity) (Object) this, from, damage);
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true, order = 1100)
    private void dagbric$hurt(ServerLevel level, DamageSource from, float damage, CallbackInfoReturnable<Boolean> info) {
        if (damage < 0) info.setReturnValue(Events.landed());
    }
}
