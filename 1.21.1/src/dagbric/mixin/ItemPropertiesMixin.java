package dagbric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import daggry.loader.Hooks;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.Item;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemProperties.class)
abstract class ItemPropertiesMixin {
    @ModifyExpressionValue(method = "getProperty", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"))
    private static Item dagbric$alike(Item item) {
        return Hooks.behind(item);
    }
}
