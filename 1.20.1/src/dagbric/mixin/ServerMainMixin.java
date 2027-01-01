package dagbric.mixin;

import daggry.loader.Hooks;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.server.Main;
import net.minecraft.world.level.storage.LevelStorageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Main.class)
abstract class ServerMainMixin {
    @ModifyExpressionValue(method = "main", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/LevelStorageSource;validateAndCreateAccess(Ljava/lang/String;)Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;"))
    private static LevelStorageSource.LevelStorageAccess dagbric$check(LevelStorageSource.LevelStorageAccess world) {
        Hooks.worldCheck(world);
        return world;
    }
}
