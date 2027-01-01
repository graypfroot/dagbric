package daggry.loader;

import dagbric.mixin.WorldOpenFlowsAccess;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;

import java.util.Map;

final class WorldCheck {
    private static LevelStorageAccess allowed;

    static boolean hold(WorldOpenFlows opener, LevelStorageAccess world, Runnable back) {
        if (allowed == world) {
            allowed = null;
            return false;
        }
        Map<String, int[]> missing = Worlds.missing(world.getLevelPath(LevelResource.ROOT).normalize().resolve("daggry.txt"));
        if (missing.isEmpty()) return false;
        Log.bad("world \"" + world.getLevelId() + "\" uses mods that are missing: " + String.join(", ", missing.keySet()), null);
        Minecraft game = Minecraft.getInstance();
        Runnable cancel = () -> {
            world.safeClose();
            back.run();
        };
        game.setScreen(new BackupConfirmScreen(cancel, (backup, erase) -> {
            if (backup && !EditWorldScreen.makeBackupAndShowToast(world)) {
                cancel.run();
                return;
            }
            allowed = world;
            ((WorldOpenFlowsAccess) opener).dagbric$load(world, back);
        }, Component.literal("Some mods this world uses are missing"), Component.literal(Worlds.text(missing)), false));
        return true;
    }
}
