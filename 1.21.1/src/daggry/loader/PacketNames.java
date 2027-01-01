package daggry.loader;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.common.CommonPacketTypes;
import net.minecraft.network.protocol.cookie.CookiePacketTypes;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.GamePacketTypes;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.ping.PingPacketTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class PacketNames {
    static final Set<String> ALL = all();

    private static Set<String> all() {
        Set<String> names = new HashSet<>();
        for (Class<?> owner : List.of(GamePacketTypes.class, CommonPacketTypes.class, CookiePacketTypes.class, PingPacketTypes.class)) {
            for (Field field : owner.getDeclaredFields()) {
                if (field.getType() != PacketType.class) continue;
                try {
                    field.setAccessible(true);
                    PacketType<?> type = (PacketType<?>) field.get(null);
                    names.add(renamed(type.id().getPath(), type.flow() == PacketFlow.SERVERBOUND));
                } catch (IllegalAccessException error) {
                    throw new IllegalStateException(error);
                }
            }
        }
        names.add("attack");
        names.removeAll(Set.of("bundle", "bundle_delimiter"));
        return names;
    }

    private static final class Kind implements ServerboundInteractPacket.Handler {
        private boolean attack;

        @Override
        public void onInteraction(InteractionHand hand) {}

        @Override
        public void onInteraction(InteractionHand hand, Vec3 at) {}

        @Override
        public void onAttack() {
            attack = true;
        }
    }

    private static String renamed(String name, boolean up) {
        return switch (name) {
            case "swing" -> "punch";
            case "set_carried_item" -> up ? name : "set_held_slot";
            case "horse_screen_open" -> "mount_screen_open";
            case "pick_item" -> "pick_item_from_block";
            default -> name;
        };
    }

    static String of(Packet<?> packet) {
        if (packet instanceof ServerboundInteractPacket interact) {
            Kind kind = new Kind();
            interact.dispatch(kind);
            if (kind.attack) return "attack";
        }
        return renamed(packet.type().id().getPath(), packet.type().flow() == PacketFlow.SERVERBOUND);
    }

    static int sequence(Packet<?> packet) {
        if (packet instanceof ServerboundPlayerActionPacket action) return action.getSequence();
        if (packet instanceof ServerboundUseItemOnPacket use) return use.getSequence();
        return packet instanceof ServerboundUseItemPacket use ? use.getSequence() : -1;
    }

    static BlockHitResult hit(ServerboundUseItemOnPacket packet) {
        return packet.getHitResult();
    }

    static Entity target(Packet<?> packet, ServerLevel level) {
        return packet instanceof ServerboundInteractPacket interact ? interact.getTarget(level) : null;
    }

    static void drop(Packet<?> packet) {}

    static Packet<?> vehicle(Entity vehicle) {
        return new ClientboundMoveVehiclePacket(vehicle);
    }

    static Packet<?> slot(ServerPlayer player) {
        return new ClientboundSetCarriedItemPacket(player.getInventory().selected);
    }
}
