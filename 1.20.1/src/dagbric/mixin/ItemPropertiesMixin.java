package dagbric.mixin;

import daggry.loader.Hooks;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.Item;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemProperties.class)
abstract class ItemPropertiesMixin {
    @ModifyVariable(method = "getProperty", at = @At("HEAD"), argsOnly = true)
    private static Item dagbric$alike(Item item) {
        return Hooks.behind(item);
    }
}
