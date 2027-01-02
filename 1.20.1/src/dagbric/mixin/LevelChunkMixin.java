package dagbric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import daggry.loader.Hooks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {
    @ModifyExpressionValue(method = "setBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState dagbric$changed(BlockState old, BlockPos at, BlockState now, boolean moved) {
        Hooks.changed(old, (LevelChunk) (Object) this, at, now, moved);
        return old;
    }
}
