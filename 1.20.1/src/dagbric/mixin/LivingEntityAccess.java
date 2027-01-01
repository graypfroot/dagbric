package dagbric.mixin;

import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccess {
    @Accessor("lastHurt")
    float dagbric$lastHurt();

    @Accessor("lastHurt")
    void dagbric$lastHurt(float damage);
}
