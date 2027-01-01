package daggry.loader;

import io.netty.buffer.Unpooled;

import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundPongPacket;
import net.minecraft.network.protocol.login.ClientboundCustomQueryPacket;
import net.minecraft.network.protocol.login.ServerboundCustomQueryPacket;
import net.minecraft.resources.ResourceLocation;

public final class Wire {
    private static final ResourceLocation HELLO = new ResourceLocation("daggry", "mods");

    static void ask(Connection connection, byte[] bytes) {
        connection.send(new ClientboundCustomQueryPacket(Hello.ID, HELLO, new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes))));
    }

    static void answer(Connection connection, ClientboundCustomQueryPacket to, byte[] bytes) {
        connection.send(new ServerboundCustomQueryPacket(to.getTransactionId(), new FriendlyByteBuf(Unpooled.wrappedBuffer(bytes))));
    }

    private static byte[] all(FriendlyByteBuf from) {
        int length = from.readableBytes();
        if (length > Hello.BIGGEST) throw new IllegalArgumentException("that's too much, " + length + " bytes");
        byte[] bytes = new byte[length];
        from.getBytes(from.readerIndex(), bytes);
        return bytes;
    }

    static byte[] bytes(ClientboundCustomQueryPacket packet) {
        return packet.getIdentifier().equals(HELLO) ? all(packet.getData()) : null;
    }

    static boolean ours(ServerboundCustomQueryPacket packet) {
        return packet.getTransactionId() == Hello.ID;
    }

    static byte[] bytes(ServerboundCustomQueryPacket packet) {
        return packet.getData() == null ? null : all(packet.getData());
    }

    private static String path(ResourceLocation id) {
        return id.getNamespace().equals("daggry") ? id.getPath() : null;
    }

    static ServerboundCustomPayloadPacket up(String path) {
        return new ServerboundCustomPayloadPacket(new ResourceLocation("daggry", path), new FriendlyByteBuf(Unpooled.buffer()));
    }

    static ClientboundCustomPayloadPacket down(String path) {
        return new ClientboundCustomPayloadPacket(new ResourceLocation("daggry", path), new FriendlyByteBuf(Unpooled.buffer()));
    }

    static String path(ServerboundCustomPayloadPacket packet) {
        return path(packet.getIdentifier());
    }

    static String path(ClientboundCustomPayloadPacket packet) {
        return path(packet.getIdentifier());
    }

    static Packet<?> ping(int id) {
        return new ClientboundPingPacket(id);
    }

    static boolean hidden(Packet<?> packet) {
        if (packet instanceof ClientboundPingPacket ping) return Track.ours(ping.getId());
        if (packet instanceof ServerboundPongPacket pong) return Track.ours(pong.getId());
        return packet instanceof ServerboundCustomPayloadPacket up && path(up) != null || packet instanceof ClientboundCustomPayloadPacket down && path(down) != null;
    }
}
