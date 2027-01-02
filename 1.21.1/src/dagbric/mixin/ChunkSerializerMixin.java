package dagbric.mixin;

import daggry.loader.Hooks;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkSerializer.class)
abstract class ChunkSerializerMixin {
    @Inject(method = "write", at = @At("RETURN"))
    private static void dagbric$saved(ServerLevel level, ChunkAccess chunk, CallbackInfoReturnable<CompoundTag> made) {
        Hooks.chunkSaved(chunk, made.getReturnValue());
    }

    @Inject(method = "read", at = @At("RETURN"))
    private static void dagbric$loaded(ServerLevel level, PoiManager poi, RegionStorageInfo info, ChunkPos at, CompoundTag from, CallbackInfoReturnable<ProtoChunk> made) {
        Hooks.chunkLoaded(made.getReturnValue(), from);
    }
}
