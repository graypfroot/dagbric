package dagbric.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerGamePacketListenerImpl.class)
public interface FlyingAccess {
    @Accessor("aboveGroundTickCount")
    void dagbric$air(int ticks);

    @Accessor("aboveGroundVehicleTickCount")
    void dagbric$vehicleAir(int ticks);
}
