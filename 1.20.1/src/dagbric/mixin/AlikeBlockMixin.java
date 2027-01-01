package dagbric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import daggry.loader.Hooks;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DispenserBlock;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({DispenserBlock.class, ComposterBlock.class})
abstract class AlikeBlockMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"))
    private static Item dagbric$alike(Item item) {
        return Hooks.behind(item);
    }
}
