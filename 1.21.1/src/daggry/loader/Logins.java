package daggry.loader;

import com.mojang.authlib.GameProfile;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.login.ServerboundCustomQueryAnswerPacket;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;

public final class Logins {
    public static boolean hold(ServerLoginPacketListenerImpl login, Connection connection, GameProfile profile) {
        return Hello.hold(connection, Bits.refused(connection, profile), login::disconnect);
    }

    public static boolean answered(Connection connection, ServerboundCustomQueryAnswerPacket packet) {
        return Wire.ours(packet) && Hello.answered(connection, Wire.bytes(packet));
    }
}
