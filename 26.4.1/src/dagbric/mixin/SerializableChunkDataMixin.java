package dagbric.mixin;

import daggry.loader.Hooks;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SerializableChunkData.class)
abstract class SerializableChunkDataMixin {
    @Inject(method = "copyOf", at = @At("RETURN"))
    private static void dagbric$saved(ServerLevel level, ChunkAccess chunk, CallbackInfoReturnable<SerializableChunkData> made) {
        Hooks.chunkSaved(made.getReturnValue(), chunk);
    }

    @Inject(method = "read", at = @At("RETURN"))
    private void dagbric$loaded(ServerLevel level, PoiManager poi, RegionStorageInfo info, ChunkPos at, CallbackInfoReturnable<ProtoChunk> made) {
        Hooks.chunkLoaded(made.getReturnValue(), (SerializableChunkData) (Object) this);
    }
}
