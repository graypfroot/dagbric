package dagbric.mixin;

import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.LevelStorageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(WorldOpenFlows.class)
public interface WorldOpenFlowsAccess {
    @Invoker("openWorldLoadLevelData")
    void dagbric$load(LevelStorageSource.LevelStorageAccess world, Runnable back);
}
