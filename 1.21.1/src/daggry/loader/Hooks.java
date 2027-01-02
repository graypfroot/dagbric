package daggry.loader;

import dagbric.mixin.CreativeModeTabAccess;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;

import java.nio.file.Path;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Hooks {
    public static void blocks() {
        Blocks.register();
    }

    public static void levelTicked(ServerLevel level) {
        Spots.tick(level);
    }

    public static void started(LevelChunk chunk) {
        Spots.started(chunk);
    }

    public static void changed(BlockState old, LevelChunk chunk, BlockPos at, BlockState now, boolean moved) {
        if (old != now) Spots.changed(chunk, at, old, now, moved);
    }

    public static void pushed(Level level, BlockEntity made) {
        Spots.pushed(level, made);
    }

    public static void chunkSaved(ChunkAccess from, CompoundTag to) {
        byte[] bytes = from instanceof LevelChunk chunk ? Spots.save(chunk) : from instanceof ImposterProtoChunk shown ? Spots.save(shown.getWrapped()) : null;
        if (bytes != null) to.getCompound("structures").putByteArray("daggry", bytes);
    }

    public static void chunkLoaded(ProtoChunk made, CompoundTag from) {
        if (made instanceof ImposterProtoChunk shown) Spots.load(shown.getWrapped(), from.getCompound("structures").getByteArray("daggry"));
    }

    public static void worldLoaded(MinecraftServer server) {
        Worlds.remember(server.getWorldPath(LevelResource.ROOT).normalize().resolve("daggry.txt"));
        if (server.isDedicatedServer()) ServerSide.start(server);
        Saves.open(server);
        Live.open(server);
        Events.opened();
    }

    public static void worldSaving() {
        Saves.save();
    }

    public static void worldClosed() {
        Live.close();
        Saves.close();
    }

    public static void commands(CommandDispatcher<CommandSourceStack> to, CommandBuildContext context) {
        Commands.register(to, context);
    }

    public static void items() {
        Items.register();
    }

    public static void ready() {
        Items.fill();
    }

    public static List<PackResources> packs(PackType type, List<PackResources> packs) {
        if (packs.isEmpty()) return packs;
        Pack ours;
        try {
            ours = new Pack(type, packs);
        } catch (RuntimeException error) {
            Log.bad("couldn't put the mods' files together", error);
            return packs;
        }
        if (ours.files.isEmpty()) return packs;
        List<PackResources> all = new ArrayList<>(packs);
        all.add(1, ours);
        return all;
    }

    public static void fillTab(CreativeModeTab tab) {
        CreativeModeTabAccess open = (CreativeModeTabAccess) tab;
        Tabs.fill(tab, List.of(open.dagbric$shown(), open.dagbric$searched()));
    }

    public static void fuels(Map<Item, Integer> fuels) {
        Items.fuels(fuels);
    }

    public static boolean is(ItemStack stack, Item item) {
        return Items.is(stack, item);
    }

    public static boolean enchantable(ItemStack stack) {
        return Items.enchantable(stack);
    }

    public static Item behind(Item item) {
        return Items.behind(item);
    }

    public static ItemStack asLiked(ItemStack stack) {
        return Items.asLiked(stack);
    }

    public static void serverStart(String[] args) {
        if (Mods.dir == null) Mods.load(Path.of("").toAbsolutePath());
    }

    public static void worldCheck(LevelStorageAccess world) {
        if (!Worlds.refuse(world.getLevelPath(LevelResource.ROOT).normalize().resolve("daggry.txt"))) return;
        try {
            world.close();
        } catch (IOException error) {
            Log.bad("couldn't close the world", error);
        }
        System.exit(1);
    }

    public static void stopping(MinecraftServer server) {
        Events.stopping(server);
    }
}
