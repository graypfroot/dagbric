package daggry.loader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

final class Worlds {
    private static final int SHOWN = 3;
    private static String allowed;

    private static Set<String> made() {
        Set<String> made = new TreeSet<>();
        for (LoadedMod mod : Mods.all) {
            for (ModBlock block : mod.blocks) made.add("block " + block.id());
            for (ModItem item : mod.items) made.add("item " + item.id());
        }
        return made;
    }

    static void remember(Path list) {
        Set<String> made = made();
        try {
            if (made.isEmpty()) {
                Files.deleteIfExists(list);
                return;
            }
            Path next = list.resolveSibling("daggry.txt.new");
            Files.write(next, made);
            Files.move(next, list, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            Log.bad("couldn't save which mods this world uses", error);
        }
    }

    static boolean hold(WorldOpenFlows opener, Screen back, String world) {
        if (world.equals(allowed)) {
            allowed = null;
            return false;
        }
        Minecraft game = Minecraft.getInstance();
        Map<String, int[]> missing = missing(game.getLevelSource().getBaseDir().resolve(world).resolve("daggry.txt"));
        if (missing.isEmpty()) return false;
        Log.bad("world \"" + world + "\" uses mods that are missing: " + String.join(", ", missing.keySet()), null);
        game.setScreen(new BackupConfirmScreen(back, (backup, erase) -> {
            if (backup && !backup(game, world)) {
                game.setScreen(back);
                return;
            }
            allowed = world;
            opener.loadLevel(back, world);
        }, Component.literal("Some mods this world uses are missing"), Component.literal(text(missing)), false));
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

    private static Map<String, int[]> missing(Path list) {
        Map<String, int[]> missing = new TreeMap<>();
        if (!Files.isRegularFile(list)) return missing;
        try {
            Set<String> gone = new TreeSet<>(Files.readAllLines(list));
            gone.removeAll(made());
            for (String line : gone) {
                int space = line.indexOf(' '), colon = line.indexOf(':');
                if (space < 0 || colon < space) continue;
                missing.computeIfAbsent(line.substring(space + 1, colon), mod -> new int[2])[line.startsWith("block ") ? 0 : 1]++;
            }
        } catch (IOException error) {
            Log.bad("couldn't read which mods this world uses", error);
        }
        return missing;
    }

    private static String text(Map<String, int[]> missing) {
        StringBuilder text = new StringBuilder();
        int left = missing.size();
        for (var mod : missing.entrySet()) {
            if (missing.size() - left == SHOWN) {
                text.append("and ").append(left).append(" more\n");
                break;
            }
            left--;
            List<String> lost = new ArrayList<>();
            count(lost, mod.getValue()[0], "block");
            count(lost, mod.getValue()[1], "item");
            text.append(mod.getKey()).append(": ").append(String.join(", ", lost)).append('\n');
            String why = Mods.failed.get(mod.getKey());
            if (why != null) text.append(why).append('\n');
        }
        return text.append("\nIf you open it, their blocks turn into air and their items are deleted.").toString();
    }

    private static void count(List<String> to, int count, String what) {
        if (count > 0) to.add(count + " " + what + (count == 1 ? "" : "s"));
    }
}
