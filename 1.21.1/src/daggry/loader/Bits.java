package daggry.loader;

import dagbric.mixin.LivingEntityAccess;

import daggry.api.Place;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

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

    static Holder<SoundEvent> sound(String id) {
        return Holder.direct(find(BuiltInRegistries.SOUND_EVENT, "sound", id));
    }

    static ParticleOptions particle(String id) {
        if (find(BuiltInRegistries.PARTICLE_TYPE, "particle", id) instanceof SimpleParticleType simple) return simple;
        throw new IllegalArgumentException("the particle " + id + " needs extra settings, pick another one");
    }

    static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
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
        entity.igniteForSeconds(seconds);
    }

    static boolean effect(Entity entity, String id, int ticks, int level) {
        ResourceLocation key = key(id);
        MobEffect effect = key == null ? null : BuiltInRegistries.MOB_EFFECT.getOptional(key).orElse(null);
        if (effect == null) return false;
        if (entity instanceof LivingEntity living) living.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), ticks, level));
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
}
