package daggry.loader;

import dagbric.mixin.FlyingAccess;
import dagbric.mixin.LivingEntityAccess;
import dagbric.mixin.MappedRegistryAccess;
import dagbric.mixin.MobAccess;

import daggry.api.Place;

import com.mojang.authlib.GameProfile;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BottleItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.EnumSet;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Bits {
    static ResourceLocation key(String id) {
        return ResourceLocation.tryParse(ModRecipe.full(id));
    }

    private static <T> T find(Registry<T> all, String kind, String id) {
        ResourceLocation key = key(id);
        T found = key == null ? null : all.getOptional(key).orElse(null);
        if (found == null) throw new IllegalArgumentException("no " + kind + " called " + id);
        return found;
    }

    static Item item(String id) {
        return find(BuiltInRegistries.ITEM, "item", id);
    }

    static Block block(String id) {
        return find(BuiltInRegistries.BLOCK, "block", id);
    }

    static HolderLookup<Block> blocks() {
        return BuiltInRegistries.BLOCK.asLookup();
    }

    static boolean in(BlockState state, String tag) {
        ResourceLocation key = key(tag);
        return key != null && state.is(TagKey.create(Registries.BLOCK, key));
    }

    static void unsaved(LevelChunk chunk) {
        chunk.setUnsaved(true);
    }

    static boolean frozen(ServerLevel level) {
        return false;
    }

    static boolean empty(ServerLevel level) {
        return level.players().isEmpty() && level.getForcedChunks().isEmpty();
    }

    static int bottom(Level level) {
        return level.getMinBuildHeight();
    }

    static Holder<SoundEvent> sound(String id) {
        return Holder.direct(find(BuiltInRegistries.SOUND_EVENT, "sound", id));
    }

    static ParticleOptions particle(String id) {
        if (find(BuiltInRegistries.PARTICLE_TYPE, "particle", id) instanceof SimpleParticleType simple) return simple;
        throw new IllegalArgumentException("the particle " + id + " needs extra settings, pick another one");
    }

    static boolean exists(String kind, String id) {
        var key = key(id);
        return key != null && (kind.equals("block") ? BuiltInRegistries.BLOCK.containsKey(key) : BuiltInRegistries.ITEM.containsKey(key));
    }

    static boolean op(ServerPlayer player) {
        return player.hasPermissions(2);
    }

    static boolean host(ServerPlayer player) {
        MinecraftServer server = Live.current();
        return server != null && server.isSingleplayerOwner(player.getGameProfile());
    }

    static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    @SuppressWarnings("unchecked")
    static <T> void number(Registry<T> all, T value, Holder.Reference<T> holder, int id) {
        MappedRegistryAccess open = (MappedRegistryAccess) all;
        ((List<Object>) (Object) open.dagbric$byId()).set(id, holder);
        ((Map<Object, Integer>) (Object) open.dagbric$toId()).put(value, id);
        open.dagbric$inOrder(null);
    }

    static boolean refused(Connection connection, GameProfile profile) {
        MinecraftServer server = Live.current();
        return server != null && profile.getId() != null && server.getPlayerList().canPlayerLogin(connection.getRemoteAddress(), profile) != null;
    }

    static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    static String id(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    static String type(Entity entity) {
        return EntityType.getKey(entity.getType()).toString();
    }

    static String name(Level level) {
        return level.dimension().location().toString();
    }

    static ServerLevel level(MinecraftServer server, String world) {
        ResourceLocation key = key(world);
        return key == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, key));
    }

    static Entity spawn(String id, ServerLevel level, Place place) {
        ResourceLocation key = key(id);
        EntityType<?> type = key == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
        Entity made = type == null ? null : type.spawn(level, BlockPos.containing(place.x(), place.y(), place.z()), MobSpawnType.COMMAND);
        if (made != null) made.moveTo(place.x(), place.y(), place.z(), place.yaw(), place.pitch());
        return made;
    }

    static Entity teleport(Entity entity, ServerLevel to, double x, double y, double z, float yaw, float pitch) {
        if (entity.level() != to && !(entity instanceof ServerPlayer)) return moveAway(entity, to, x, y, z, yaw, pitch);
        entity.stopRiding();
        entity.teleportTo(to, x, y, z, Set.of(), yaw, pitch);
        return entity;
    }

    private static Entity moveAway(Entity entity, ServerLevel to, double x, double y, double z, float yaw, float pitch) {
        Entity made = entity.getType().create(to);
        if (made == null) return entity;
        entity.unRide();
        made.restoreFrom(entity);
        made.moveTo(x, y, z, yaw, pitch);
        made.setYHeadRot(yaw);
        entity.setRemoved(Entity.RemovalReason.CHANGED_DIMENSION);
        to.addDuringTeleport(made);
        return made;
    }

    static void moved(Entity entity) {
        entity.hurtMarked = true;
    }

    static int safe(Entity entity) {
        return entity.invulnerableTime;
    }

    static void safe(LivingEntity entity, int ticks, float damage) {
        entity.invulnerableTime = ticks;
        ((LivingEntityAccess) entity).dagbric$lastHurt(damage);
    }

    static float lastHurt(LivingEntity entity) {
        return ((LivingEntityAccess) entity).dagbric$lastHurt();
    }

    static boolean immune(LivingEntity entity, DamageSource from) {
        return entity.isInvulnerableTo(from);
    }

    static void hurt(Entity entity, DamageSource from, float damage) {
        entity.invulnerableTime = 0;
        entity.hurt(from, damage);
    }

    static void kill(Entity entity) {
        entity.kill();
    }

    static void burn(Entity entity, int seconds) {
        entity.setSecondsOnFire(seconds);
    }

    static boolean effect(Entity entity, String id, int ticks, int level) {
        ResourceLocation key = key(id);
        MobEffect effect = key == null ? null : BuiltInRegistries.MOB_EFFECT.getOptional(key).orElse(null);
        if (effect == null) return false;
        if (entity instanceof LivingEntity living) living.addEffect(new MobEffectInstance(effect, ticks, level));
        return true;
    }

    static long time(ServerLevel level) {
        return level.getDayTime();
    }

    static void time(ServerLevel level, long time) {
        for (ServerLevel each : level.getServer().getAllLevels()) each.setDayTime(time);
    }

    static boolean raining(ServerLevel level) {
        return level.getLevelData().isRaining();
    }

    static void rain(ServerLevel level, boolean rain) {
        level.getServer().overworld().setWeatherParameters(rain ? 0 : 12000, rain ? 12000 : 0, rain, false);
    }

    static void drop(ServerPlayer player, ItemStack stack) {
        player.drop(stack, false);
    }

    private static final Field ENTRIES = entries();

    private static Field entries() {
        for (Field field : ClientboundPlayerInfoUpdatePacket.class.getDeclaredFields()) {
            if (field.getType() != List.class) continue;
            field.setAccessible(true);
            return field;
        }
        throw new IllegalStateException("couldn't find the player list");
    }

    static Packet<?> listed(ServerPlayer player, boolean listed) {
        var packet = new ClientboundPlayerInfoUpdatePacket(EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LISTED), List.of(player));
        if (listed) return packet;
        var e = packet.entries().get(0);
        try {
            ENTRIES.set(packet, List.of(new ClientboundPlayerInfoUpdatePacket.Entry(e.profileId(), e.profile(), false, e.latency(), e.gameMode(), e.displayName(), e.chatSession())));
        } catch (IllegalAccessException error) {
            throw new IllegalStateException(error);
        }
        return packet;
    }

    static int latency(ServerPlayer player) {
        return player.latency;
    }

    static boolean reaches(ServerPlayer player, AABB box) {
        return box.distanceToSqr(player.getEyePosition()) < 36;
    }

    static double reach(ServerPlayer player) {
        return 3;
    }

    static GoalSelector goals(Mob mob) {
        return ((MobAccess) mob).dagbric$goals();
    }

    static void notFlying(ServerPlayer player) {
        FlyingAccess access = (FlyingAccess) player.connection;
        access.dagbric$air(0);
        access.dagbric$vehicleAir(0);
    }

    static double blockReach(ServerPlayer player) {
        return 5;
    }

    static final String SHOT = "daggry.shot.";

    static Item weapon(DamageSource from) {
        Entity by = from.getDirectEntity();
        if (by instanceof ServerPlayer player && from.is(DamageTypes.PLAYER_ATTACK)) return player.getMainHandItem().getItem();
        if (by instanceof AbstractArrow) for (String tag : by.getTags()) if (tag.startsWith(SHOT)) return BuiltInRegistries.ITEM.getOptional(key(tag.substring(SHOT.length()))).orElse(null);
        return null;
    }

    static void wear(ItemStack stack, int uses, Player by, InteractionHand hand) {
        stack.hurtAndBreak(uses, by, who -> who.broadcastBreakEvent(hand));
    }

    static void consume(ItemStack stack, int count, Player by) {
        if (!by.getAbilities().instabuild) stack.shrink(count);
    }

    static void cool(Player player, Item item, int ticks) {
        player.getCooldowns().addCooldown(item, ticks);
    }

    static boolean cooling(Player player, Item item) {
        return player.getCooldowns().isOnCooldown(item);
    }

    static ClipContext.Fluid aims(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof BucketItem) return item == net.minecraft.world.item.Items.BUCKET ? ClipContext.Fluid.SOURCE_ONLY : ClipContext.Fluid.NONE;
        if (item instanceof BoatItem) return ClipContext.Fluid.ANY;
        return item instanceof BottleItem || item instanceof SpawnEggItem || item instanceof PlaceOnWaterBlockItem ? ClipContext.Fluid.SOURCE_ONLY : null;
    }
}
