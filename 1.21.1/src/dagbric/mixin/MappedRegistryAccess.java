package dagbric.mixin;

import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.ObjectList;

import net.minecraft.core.MappedRegistry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MappedRegistry.class)
public interface MappedRegistryAccess {
    @Accessor("byId")
    ObjectList<?> dagbric$byId();

    @Accessor("toId")
    Reference2IntMap<?> dagbric$toId();
}
