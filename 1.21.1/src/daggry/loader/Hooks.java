package daggry.loader;

import daggry.api.BlockBreak;
import daggry.api.Player;

import dagbric.mixin.CreativeModeTabAccess;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.CrashReport;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;

import java.util.ArrayList;
import java.util.List;

public final class Hooks {
    public static void titleScreen(TitleScreen screen) {
        Errors.addButton(screen);
    }

    public static void started() {
        Errors.shown = true;
        for (LoadedMod mod : Mods.all)
            for (Runnable run : mod.start) mod.run("while the game was starting", run);
        Reload.watch();
    }

    public static void blocks() {
        Blocks.register();
    }

    public static boolean openWorld(WorldOpenFlows opener, LevelStorageAccess world, Runnable back) {
        return Worlds.hold(opener, world, back);
    }

    public static void worldLoaded(MinecraftServer server) {
        Worlds.remember(server.getWorldPath(LevelResource.ROOT).normalize().resolve("daggry.txt"));
        Saves.open(server);
    }

    public static void worldSaving() {
        Saves.save();
    }

    public static void worldClosed() {
        Saves.close();
    }

    public static void commands(CommandDispatcher<CommandSourceStack> to, CommandBuildContext context) {
        Commands.register(to, context);
    }

    public static KeyMapping[] addKeys(KeyMapping[] keys) {
        return Keys.add(keys);
    }

    public static void checkKeys() {
        Keys.check();
    }

    public static void crashing() {
        if (Errors.shown) Crash.finishFrame();
    }

    public static boolean crashed(Minecraft game, CrashReport report) {
        return Crash.recover(game, report);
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
            open.dagbric$shown().add(new ItemStack(item));
            open.dagbric$searched().add(new ItemStack(item));
        }
    }

    public static void mined(Block block, Level level, BlockPos pos, net.minecraft.world.entity.player.Player player) {
        for (LoadedMod mod : Mods.all) {
            BlockBreak event = null;
            for (var run : mod.blockBreak) {
                if (event == null) event = new Break(level, pos.immutable(), BuiltInRegistries.BLOCK.getKey(block).toString(), new Person(mod, player));
                BlockBreak e = event;
                mod.run("when " + e.block().id() + " was mined", () -> run.accept(e));
            }
        }
    }

    private record Break(Level level, BlockPos pos, String id, Player player) implements BlockBreak {
        @Override
        public daggry.api.Block block() {
            return () -> id;
        }

        @Override
        public void drop(String item, int count) {
            Items.each(item, count, stack -> Block.popResource(level, pos, stack));
        }
    }
}
