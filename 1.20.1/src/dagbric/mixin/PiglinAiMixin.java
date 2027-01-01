package dagbric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import daggry.loader.Hooks;

import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.Item;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PiglinAi.class)
abstract class PiglinAiMixin {
    @ModifyExpressionValue(method = "isWearingGold", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"))
    private static Item dagbric$alike(Item item) {
        return Hooks.behind(item);
    }
}
