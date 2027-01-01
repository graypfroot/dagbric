package daggry.loader;

import dagbric.mixin.CreativeModeTabAccess;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Path;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class Hooks {
    public static void blocks() {
        Blocks.register();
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

    public static List<PackResources> packs(PackType type, List<PackResources> packs) {
        if (packs.isEmpty()) return packs;
        Pack ours = new Pack(type, packs);
        if (ours.files.isEmpty()) return packs;
        List<PackResources> all = new ArrayList<>(packs);
        all.add(1, ours);
        return all;
    }

    public static void fillTab(CreativeModeTab tab) {
        ResourceLocation id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
        var add = ResourceLocation.tryParse("ingredients").equals(id) ? Items.made
            : ResourceLocation.tryParse("building_blocks").equals(id) ? Items.blocks : List.<net.minecraft.world.item.Item>of();
        if (add.isEmpty()) return;
        CreativeModeTabAccess open = (CreativeModeTabAccess) tab;
        for (var item : add) {
            if (!Side.now.offers(Bits.id(item))) continue;
            open.dagbric$shown().add(new ItemStack(item));
            open.dagbric$searched().add(new ItemStack(item));
        }
        tab.rebuildSearchTree();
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
