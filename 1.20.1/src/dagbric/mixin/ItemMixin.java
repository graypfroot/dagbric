package dagbric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import daggry.loader.Hooks;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Item.class)
abstract class ItemMixin {
    @ModifyReturnValue(method = "isEnchantable", at = @At("RETURN"))
    private boolean dagbric$enchantable(boolean normal, ItemStack stack) {
        return normal || Hooks.enchantable(stack);
    }
}
