package dagbric.mixin;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.ObjectList;

import net.minecraft.core.MappedRegistry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(MappedRegistry.class)
public interface MappedRegistryAccess {
    @Accessor("byId")
    ObjectList<?> dagbric$byId();

    @Accessor("toId")
    Object2IntMap<?> dagbric$toId();

    @Accessor("holdersInOrder")
    void dagbric$inOrder(List<?> holders);
}
