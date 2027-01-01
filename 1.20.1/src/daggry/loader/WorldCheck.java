package daggry.loader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;

import java.io.IOException;
import java.util.Map;

final class WorldCheck {
    private static String allowed;

    static boolean hold(WorldOpenFlows opener, Screen back, String world) {
        if (world.equals(allowed)) {
            allowed = null;
            return false;
        }
        Minecraft game = Minecraft.getInstance();
        Map<String, int[]> missing = Worlds.missing(game.getLevelSource().getBaseDir().resolve(world).resolve("daggry.txt"));
        if (missing.isEmpty()) return false;
        Log.bad("world \"" + world + "\" uses mods that are missing: " + String.join(", ", missing.keySet()), null);
        game.setScreen(new BackupConfirmScreen(back, (backup, erase) -> {
            if (backup && !backup(game, world)) {
                game.setScreen(back);
                return;
            }
            allowed = world;
            opener.loadLevel(back, world);
        }, Component.literal("Some mods this world uses are missing"), Component.literal(Worlds.text(missing)), false));
        return true;
    }

    private static boolean backup(Minecraft game, String world) {
        try (LevelStorageAccess open = game.getLevelSource().createAccess(world)) {
            return EditWorldScreen.makeBackupAndShowToast(open);
        } catch (IOException error) {
            Log.bad("couldn't back up the world", error);
            return false;
        }
    }
}
