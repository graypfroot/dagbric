package dagbric.mixin;

import daggry.loader.Hooks;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(AbstractFurnaceBlockEntity.class)
abstract class AbstractFurnaceBlockEntityMixin {
    @Inject(method = "getFuel", at = @At("TAIL"))
    private static void dagbric$fuels(CallbackInfoReturnable<Map<Item, Integer>> info) {
        Hooks.fuels(info.getReturnValue());
    }
}
