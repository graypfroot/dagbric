package dagbric.mixin;

import net.minecraft.world.item.Item;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Item.class)
public interface ItemAccess {
    @Mutable
    @Accessor("maxDamage")
    void dagbric$uses(int uses);

    @Mutable
    @Accessor("maxStackSize")
    void dagbric$size(int size);
}
