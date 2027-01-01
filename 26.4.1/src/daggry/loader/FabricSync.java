package daggry.loader;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.Set;

public final class FabricSync {
    public static void relax() {
        if (!Hello.synced() || !ours(BuiltInRegistries.BLOCK.keySet()) || !ours(BuiltInRegistries.ITEM.keySet())) return;
        try {
            Class<?> holder = Class.forName("net.fabricmc.fabric.api.event.registry.RegistryAttributeHolder"), kind = Class.forName("net.fabricmc.fabric.api.event.registry.RegistryAttribute");
            Object optional = kind.getField("OPTIONAL").get(null);
            for (ResourceKey<?> key : Set.of(Registries.BLOCK, Registries.ITEM))
                holder.getMethod("addAttribute", kind).invoke(holder.getMethod("get", ResourceKey.class).invoke(null, key), optional);
        } catch (ReflectiveOperationException | LinkageError error) {
            Log.bad("players without fabric api may not be able to join", error);
        }
    }

    private static boolean ours(Set<Identifier> names) {
        return names.stream().allMatch(name -> name.getNamespace().equals("minecraft") || Mods.byId(name.getNamespace()) != null);
    }
}
