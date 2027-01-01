package dagbric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import daggry.loader.Hooks;

import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MatchTool.class)
abstract class MatchToolMixin {
    @WrapOperation(method = "test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/predicates/ItemPredicate;test(Lnet/minecraft/world/item/ItemInstance;)Z"))
    private boolean dagbric$alike(ItemPredicate wanted, ItemInstance tool, Operation<Boolean> same) {
        return same.call(wanted, tool) || Hooks.matches(wanted, tool);
    }
}
