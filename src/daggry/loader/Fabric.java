package daggry.loader;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

public final class Fabric implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        if (ClassLoader.getSystemClassLoader().getResource("daggry/loader/Agent.class") != null)
            throw new IllegalStateException("dagbric already has daggry-loader in it, take the -javaagent part out of the jvm arguments");
        long start = System.nanoTime();
        Mods.load(FabricLoader.getInstance().getGameDir().toAbsolutePath());
        Log.say(Mods.all.size() + " mods, ready in " + (System.nanoTime() - start) / 1_000_000 + " ms");
    }
}
