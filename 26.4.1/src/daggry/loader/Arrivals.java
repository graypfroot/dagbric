package daggry.loader;

import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

public final class Arrivals {
    public static boolean server(ServerGamePacketListenerImpl listener, ServerboundCustomPayloadPacket packet) {
        String path = Wire.path(packet);
        if (path != null) Inbox.arrived(listener, packet, path);
        return path != null;
    }
}
