package dagbric.mixin;

import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.function.Supplier;

@Mixin(Minecraft.class)
public interface MinecraftAccess {
    @Accessor("delayedCrash")
    void dagbric$crash(Supplier<CrashReport> crash);
}
