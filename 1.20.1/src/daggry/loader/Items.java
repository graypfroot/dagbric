package daggry.loader;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;

import dagbric.mixin.ItemAccess;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.BowlFoodItem;
import net.minecraft.world.item.ChorusFruitItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.DyeableArmorItem;
import net.minecraft.world.item.EnchantedGoldenAppleItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.HoneyBottleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SuspiciousStewItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class Items {
    static final List<Item> made = new ArrayList<>();
    static final List<Item> blocks = new ArrayList<>();

    private static final Map<String, Gear> byId = new HashMap<>();
    private static final int FAST = 16;
    private static final int CHORUS = 20;
    private static final int NEAR = 4;

    private static final class Gear implements Tier {
        final Item like;
        volatile ModItem item;
        volatile FoodProperties food;

        Gear(ModItem item, Item like) {
            this.item = item;
            this.like = like;
        }

        private Tier tier() {
            return ((TieredItem) like).getTier();
        }

        @Override
        public int getUses() {
            return tier().getUses();
        }

        @Override
        public float getSpeed() {
            return tier().getSpeed();
        }

        @Override
        public float getAttackDamageBonus() {
            return tier().getAttackDamageBonus();
        }

        @Override
        public int getLevel() {
            return tier().getLevel();
        }

        @Override
        public int getEnchantmentValue() {
            return enchanting();
        }

        @Override
        public Ingredient getRepairIngredient() {
            return tier().getRepairIngredient();
        }

        int enchanting() {
            Integer level = item.get("enchanting");
            return level != null && !item.kind().isEmpty() ? level : like == null ? 0 : like.getEnchantmentValue();
        }

        boolean repairs(ItemStack broken, ItemStack with) {
            String repair = item.get("repair");
            if (repair == null) return like != null && like.isValidRepairItem(broken, with);
            if (!repair.startsWith("#")) return Bits.id(with).equals(repair);
            ResourceLocation tag = ResourceLocation.tryParse(repair.substring(1));
            return tag != null && with.is(TagKey.create(Registries.ITEM, tag));
        }

        boolean fireproof() {
            return item.has("fireproof") || like != null && like.isFireResistant();
        }
    }

    private record Worn(ModItem item, ArmorMaterial like) implements ArmorMaterial {
        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return like.getDurabilityForType(type);
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return like.getDefenseForType(type);
        }

        @Override
        public int getEnchantmentValue() {
            return like.getEnchantmentValue();
        }

        @Override
        public SoundEvent getEquipSound() {
            return like.getEquipSound();
        }

        @Override
        public Ingredient getRepairIngredient() {
            return like.getRepairIngredient();
        }

        @Override
        public String getName() {
            return item.mod.id + "/" + item.path;
        }

        @Override
        public float getToughness() {
            return like.getToughness();
        }

        @Override
        public float getKnockbackResistance() {
            return like.getKnockbackResistance();
        }
    }

    private interface Made {
        Gear gear();
    }

    static ModItem of(Item item) {
        return item instanceof Made made ? made.gear().item : null;
    }

    static Item behind(Item item) {
        return item instanceof Made made && made.gear().like != null ? made.gear().like : item;
    }

    static boolean is(ItemStack stack, Item item) {
        return stack.is(item) || behind(stack.getItem()) == item;
    }

    static boolean enchantable(ItemStack stack) {
        return stack.getItem() instanceof Made made && made.gear().enchanting() > 0 && stack.getMaxStackSize() == 1;
    }

    static ItemStack asLiked(ItemStack stack) {
        Item like = behind(stack.getItem());
        if (like == stack.getItem()) return stack;
        ItemStack same = new ItemStack(like, stack.getCount());
        same.setTag(stack.getTag());
        return same;
    }

    static void swap(ModItem item) {
        Gear gear = byId.get(item.id());
        Item real = Bits.item(item.id());
        MinecraftServer server = Live.current();
        List<ServerPlayer> players = server == null ? List.of() : List.copyOf(server.getPlayerList().getPlayers());
        for (ServerPlayer player : players) for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() == real) player.getAttributes().removeAttributeModifiers(stack.getAttributeModifiers(slot));
        }
        gear.item = item;
        fill(real, gear);
        for (ServerPlayer player : players) for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() == real) player.getAttributes().addTransientAttributeModifiers(stack.getAttributeModifiers(slot));
        }
    }

    private static void fill(Item real, Gear gear) {
        Integer size = gear.item.get("stack size"), uses = gear.item.get("durability");
        if (uses == null) uses = gear.like == null ? 0 : gear.like.getMaxDamage();
        if (size == null) size = gear.like == null ? Limits.STACK : gear.like.getMaxStackSize();
        ItemAccess access = (ItemAccess) real;
        access.dagbric$uses(uses);
        access.dagbric$size(uses > 0 ? 1 : Math.min(size, Limits.STACK));
        gear.food = food(gear.item, gear.like == null ? null : gear.like.getFoodProperties());
    }

    private static FoodProperties food(ModItem item, FoodProperties was) {
        boolean changed = item.has("food") || item.has("always eat") || item.has("eat time");
        if (was == null && !item.has("food") && !item.has("drink") || was != null && !changed) return was;
        int hunger = item.has("food") ? item.<Integer>get("food") : was == null ? 0 : was.getNutrition();
        Double points = item.get("saturation"), seconds = item.get("eat time");
        float full = points == null ? was == null ? 0 : was.getSaturationModifier() : hunger == 0 ? 0 : (float) (points / (2 * hunger));
        FoodProperties.Builder food = new FoodProperties.Builder().nutrition(hunger).saturationMod(full);
        if (hunger == 0 || item.has("always eat") || was != null && was.canAlwaysEat()) food.alwaysEat();
        if (seconds == null ? was != null && was.isFastFood() : seconds * 20 <= FAST) food.fast();
        if (was != null && was.isMeat()) food.meat();
        if (was != null) was.getEffects().forEach(effect -> food.effect(effect.getFirst(), effect.getSecond()));
        return food.build();
    }

    private static Multimap<Attribute, AttributeModifier> numbers(Gear gear, EquipmentSlot slot, Multimap<Attribute, AttributeModifier> normal) {
        Double damage = gear.item.get("damage"), swings = gear.item.get("attack speed");
        Integer armor = gear.item.get("armor");
        boolean hand = slot == EquipmentSlot.MAINHAND && (damage != null || swings != null), body = armor != null && normal.containsKey(Attributes.ARMOR);
        if (!hand && !body) return normal;
        ImmutableMultimap.Builder<Attribute, AttributeModifier> all = ImmutableMultimap.builder();
        if (hand && damage != null) all.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(Real.DAMAGE, "Weapon modifier", damage - 1, AttributeModifier.Operation.ADDITION));
        else all.putAll(Attributes.ATTACK_DAMAGE, normal.get(Attributes.ATTACK_DAMAGE));
        if (hand && swings != null) all.put(Attributes.ATTACK_SPEED, new AttributeModifier(Real.SPEED, "Weapon modifier", swings - 4, AttributeModifier.Operation.ADDITION));
        else all.putAll(Attributes.ATTACK_SPEED, normal.get(Attributes.ATTACK_SPEED));
        normal.forEach((what, modifier) -> {
            if (what == Attributes.ATTACK_DAMAGE || what == Attributes.ATTACK_SPEED) return;
            all.put(what, body && what == Attributes.ARMOR ? new AttributeModifier(modifier.getId(), "Armor modifier", armor, AttributeModifier.Operation.ADDITION) : modifier);
        });
        return all.build();
    }

    private static Item find(ModItem item, String what, String id) {
        if (exists(id)) return BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(id));
        item.tell("can't use " + id + " for " + what + "(), no item called that");
        return null;
    }

    static void fuels(Map<Item, Integer> fuels) {
        for (Item item : made) {
            Gear gear = ((Made) item).gear();
            Integer ticks = gear.item.get("fuel");
            if (ticks == null && gear.like != null) ticks = fuels.get(gear.like);
            if (ticks != null && ticks > 0) fuels.put(item, ticks);
        }
        for (LoadedMod mod : Mods.all) for (ModBlock block : mod.blocks) {
            Integer ticks = block.get("fuel");
            if (ticks != null && ticks > 0) fuels.put(Bits.item(block.id()), ticks);
        }
    }

    static void register() {
        for (LoadedMod mod : Mods.all) {
            for (ModItem item : mod.items) {
                ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.tryBuild(mod.id, item.path));
                Gear gear = new Gear(item, like(item));
                item.fixed = item.fixed();
                byId.put(item.id(), gear);
                made.add(Registry.register(BuiltInRegistries.ITEM, key, make(gear)));
            }
        }
        for (Block block : Blocks.made) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BuiltInRegistries.BLOCK.getKey(block));
            BlockItem item = Blocks.tall(block) ? new DoubleHighBlockItem(block, new Item.Properties()) : new BlockItem(block, new Item.Properties());
            item.registerBlocks(Item.BY_BLOCK, item);
            blocks.add(Registry.register(BuiltInRegistries.ITEM, key, item));
        }
        for (Item item : made) fill(item, ((Made) item).gear());
    }

    private static Item make(Gear gear) {
        Item.Properties plain = new Item.Properties();
        if (gear.like instanceof SwordItem) return new Sword(gear, plain);
        if (gear.like instanceof PickaxeItem) return new Pickaxe(gear, plain);
        if (gear.like instanceof AxeItem) return new Axe(gear, plain);
        if (gear.like instanceof ShovelItem) return new Shovel(gear, plain);
        if (gear.like instanceof HoeItem) return new Hoe(gear, plain);
        if (gear.like instanceof BowItem) return new Bow(gear, plain);
        if (gear.like instanceof DyeableArmorItem armor) return new Leather(gear, armor, plain);
        return gear.like instanceof ArmorItem armor ? new Armor(gear, armor, plain) : new Real(gear, plain);
    }

    private static Item like(ModItem item) {
        String id = item.like();
        if (id == null) return null;
        Item like = exists(id) ? BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(id)) : null;
        boolean planted = like instanceof BlockItem && !ModItem.EATEN.contains(id);
        if (like != null && !planted) return like;
        item.tell("can't be like " + id + ", " + (planted ? "that's a block. use game.block(\"" + item.path + "\")" : "no item called that"));
        return null;
    }

    static boolean exists(String id) {
        ResourceLocation name = ResourceLocation.tryParse(id);
        return name != null && !id.equals("minecraft:air") && BuiltInRegistries.ITEM.containsKey(name);
    }

    static void each(String id, int count, Consumer<ItemStack> stacks) {
        if (count < 0) throw new IllegalArgumentException("can't make " + count + " of " + id);
        ResourceLocation name = ResourceLocation.tryParse(id);
        Item found = name == null ? null : BuiltInRegistries.ITEM.getOptional(name).orElse(null);
        if (found == null) throw new IllegalArgumentException("no item called " + id);
        int max = new ItemStack(found).getMaxStackSize();
        for (int left = count; left > 0; left -= max) stacks.accept(new ItemStack(found, Math.min(left, max)));
    }

    private static InteractionResultHolder<ItemStack> use(Gear gear, Item real, Level level, Player player, InteractionHand hand, Supplier<InteractionResultHolder<ItemStack>> normal) {
        ItemStack before = player.getItemInHand(hand);
        boolean ours = Using.used(gear.item, real, level, player, hand);
        ItemStack now = player.getItemInHand(hand);
        InteractionResultHolder<ItemStack> result = ours && (before.isEmpty() || now != before) ? InteractionResultHolder.pass(now) : normal.get();
        return ours && result.getResult() == InteractionResult.PASS ? InteractionResultHolder.sidedSuccess(now, level.isClientSide()) : result;
    }

    private static void lore(Gear gear, List<Component> to) {
        for (String line : gear.item.lore) to.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
    }

    private static ItemStack eaten(Gear gear, Item real, ItemStack stack, Level level, LivingEntity by) {
        String id = gear.item.has("leftover") ? gear.item.get("leftover") : gear.like instanceof BowlFoodItem || gear.like instanceof SuspiciousStewItem ? "minecraft:bowl"
            : gear.like instanceof HoneyBottleItem ? "minecraft:glass_bottle" : gear.like instanceof MilkBucketItem ? "minecraft:bucket" : null;
        Item gives = id == null ? null : find(gear.item, "leftover", id);
        ItemStack left = stack;
        if (gives != null && by instanceof Player player) left = player.getAbilities().instabuild ? stack : give(player, stack, new ItemStack(gives));
        else if (gives != null && stack.isEmpty()) left = new ItemStack(gives);
        Using.eaten(gear.item, real, left, level, by);
        return left;
    }

    private static ItemStack give(Player player, ItemStack stack, ItemStack gives) {
        if (stack.isEmpty()) return gives;
        if (!player.getInventory().add(gives)) player.drop(gives, false);
        return stack;
    }

    private static UseAnim eating(Gear gear, UseAnim normal) {
        return gear.item.has("drink") ? UseAnim.DRINK : normal;
    }

    private static int eatTime(Gear gear, int normal) {
        Double seconds = gear.item.get("eat time");
        return seconds == null ? normal : Math.max(1, (int) Math.round(seconds * 20));
    }

    private static SoundEvent sound(Gear gear, SoundEvent normal) {
        return gear.item.has("drink") ? SoundEvents.GENERIC_DRINK : normal;
    }

    private static boolean shiny(Gear gear, ItemStack stack) {
        return gear.item.glint || stack.isEnchanted() || gear.like != null && gear.like.isFoil(stack);
    }

    private static float digs(Gear gear, float normal) {
        Double speed = gear.item.get("mining speed");
        return speed == null || normal <= 1 ? normal : speed.floatValue();
    }

    private static Multimap<Attribute, AttributeModifier> liked(Gear gear, EquipmentSlot slot) {
        return gear.like == null ? ImmutableMultimap.of() : gear.like.getDefaultAttributeModifiers(slot);
    }

    private static ArmorMaterial worn(Gear gear, ArmorMaterial normal) {
        ModItem item = gear.item;
        return item.worn == null || item.undressed ? normal : new Worn(item, normal);
    }

    private static final class Real extends Item implements Made {
        private static final UUID DAMAGE = BASE_ATTACK_DAMAGE_UUID;
        private static final UUID SPEED = BASE_ATTACK_SPEED_UUID;
        private final Gear gear;
        private final Item acts;

        Real(Gear gear, Properties properties) {
            super(properties);
            this.gear = gear;
            Item like = gear.like;
            this.acts = like == null || like instanceof BlockItem || like instanceof BowlFoodItem || like instanceof EnchantedGoldenAppleItem || like.getClass() == Item.class ? null : like;
        }

        private boolean plain() {
            return acts == null || gear.food != null && !acts.isEdible() && !(acts instanceof MilkBucketItem);
        }

        @Override
        public Gear gear() {
            return gear;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return Items.use(gear, this, level, player, hand, () -> plain() ? super.use(level, player, hand) : acts.use(level, player, hand));
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return numbers(gear, slot, liked(gear, slot));
        }

        @Override
        public int getEnchantmentValue() {
            return gear.enchanting();
        }

        @Override
        public boolean isValidRepairItem(ItemStack broken, ItemStack with) {
            return gear.repairs(broken, with);
        }

        @Override
        public boolean isFireResistant() {
            return gear.fireproof();
        }

        @Override
        public boolean canBeHurtBy(DamageSource from) {
            return !gear.fireproof() || !from.is(DamageTypeTags.IS_FIRE);
        }

        @Override
        public Rarity getRarity(ItemStack stack) {
            return gear.like == null ? super.getRarity(stack) : gear.like.getRarity(stack);
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.max(0, super.getBarWidth(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lore(gear, lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return shiny(gear, stack);
        }

        @Override
        public boolean isEdible() {
            return gear.food != null;
        }

        @Override
        public FoodProperties getFoodProperties() {
            return gear.food;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear, plain() ? super.getUseAnimation(stack) : acts.getUseAnimation(stack));
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return eatTime(gear, plain() ? super.getUseDuration(stack) : acts.getUseDuration(stack));
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear, acts == null ? super.getEatingSound() : acts.getEatingSound());
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            if (plain()) return eaten(gear, this, super.finishUsingItem(stack, level, by), level, by);
            if (gear.food != null && acts instanceof MilkBucketItem && by instanceof Player player) player.getFoodData().eat(gear.food.getNutrition(), gear.food.getSaturationModifier());
            acts.finishUsingItem(stack.copyWithCount(1), level, by);
            if (!(by instanceof Player player) || !player.getAbilities().instabuild) stack.shrink(1);
            if (acts instanceof ChorusFruitItem && by instanceof ServerPlayer player) {
                player.getCooldowns().removeCooldown(acts);
                player.getCooldowns().addCooldown(this, CHORUS);
            }
            return eaten(gear, this, stack, level, by);
        }

        @Override
        public SoundEvent getDrinkingSound() {
            return acts == null ? super.getDrinkingSound() : acts.getDrinkingSound();
        }

        @Override
        public InteractionResult useOn(UseOnContext on) {
            return acts == null ? super.useOn(on) : acts.useOn(on);
        }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return acts == null ? super.getDestroySpeed(stack, state) : acts.getDestroySpeed(stack, state);
        }

        @Override
        public boolean isCorrectToolForDrops(BlockState state) {
            return acts == null ? super.isCorrectToolForDrops(state) : acts.isCorrectToolForDrops(state);
        }

        @Override
        public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos at, LivingEntity by) {
            return acts == null ? super.mineBlock(stack, level, state, at, by) : acts.mineBlock(stack, level, state, at, by);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity by) {
            if (!gear.item.hits()) return super.hurtEnemy(stack, target, by);
            stack.hurtAndBreak(1, by, who -> who.broadcastBreakEvent(EquipmentSlot.MAINHAND));
            return true;
        }
    }

    private static final class Sword extends SwordItem implements Made {
        Sword(Gear gear, Properties properties) {
            super(gear, 0, 0, properties);
        }

        @Override
        public Gear gear() {
            return (Gear) getTier();
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return Items.use(gear(), this, level, player, hand, () -> super.use(level, player, hand));
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return numbers(gear(), slot, liked(gear(), slot));
        }

        @Override
        public int getEnchantmentValue() {
            return gear().enchanting();
        }

        @Override
        public boolean isValidRepairItem(ItemStack broken, ItemStack with) {
            return gear().repairs(broken, with);
        }

        @Override
        public boolean isFireResistant() {
            return gear().fireproof();
        }

        @Override
        public boolean canBeHurtBy(DamageSource from) {
            return !gear().fireproof() || !from.is(DamageTypeTags.IS_FIRE);
        }

        @Override
        public Rarity getRarity(ItemStack stack) {
            return gear().like == null ? super.getRarity(stack) : gear().like.getRarity(stack);
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.max(0, super.getBarWidth(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lore(gear(), lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return shiny(gear(), stack);
        }

        @Override
        public boolean isEdible() {
            return gear().food != null;
        }

        @Override
        public FoodProperties getFoodProperties() {
            return gear().food;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear(), super.getUseAnimation(stack));
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return eatTime(gear(), super.getUseDuration(stack));
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear(), super.getEatingSound());
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            return eaten(gear(), this, super.finishUsingItem(stack, level, by), level, by);
        }
    }

    private static final class Pickaxe extends PickaxeItem implements Made {
        Pickaxe(Gear gear, Properties properties) {
            super(gear, 0, 0, properties);
        }

        @Override
        public Gear gear() {
            return (Gear) getTier();
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return Items.use(gear(), this, level, player, hand, () -> super.use(level, player, hand));
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return numbers(gear(), slot, liked(gear(), slot));
        }

        @Override
        public int getEnchantmentValue() {
            return gear().enchanting();
        }

        @Override
        public boolean isValidRepairItem(ItemStack broken, ItemStack with) {
            return gear().repairs(broken, with);
        }

        @Override
        public boolean isFireResistant() {
            return gear().fireproof();
        }

        @Override
        public boolean canBeHurtBy(DamageSource from) {
            return !gear().fireproof() || !from.is(DamageTypeTags.IS_FIRE);
        }

        @Override
        public Rarity getRarity(ItemStack stack) {
            return gear().like == null ? super.getRarity(stack) : gear().like.getRarity(stack);
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.max(0, super.getBarWidth(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lore(gear(), lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return shiny(gear(), stack);
        }

        @Override
        public boolean isEdible() {
            return gear().food != null;
        }

        @Override
        public FoodProperties getFoodProperties() {
            return gear().food;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear(), super.getUseAnimation(stack));
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return eatTime(gear(), super.getUseDuration(stack));
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear(), super.getEatingSound());
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            return eaten(gear(), this, super.finishUsingItem(stack, level, by), level, by);
        }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return digs(gear(), super.getDestroySpeed(stack, state));
        }
    }

    private static final class Axe extends AxeItem implements Made {
        Axe(Gear gear, Properties properties) {
            super(gear, 0, 0, properties);
        }

        @Override
        public Gear gear() {
            return (Gear) getTier();
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return Items.use(gear(), this, level, player, hand, () -> super.use(level, player, hand));
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return numbers(gear(), slot, liked(gear(), slot));
        }

        @Override
        public int getEnchantmentValue() {
            return gear().enchanting();
        }

        @Override
        public boolean isValidRepairItem(ItemStack broken, ItemStack with) {
            return gear().repairs(broken, with);
        }

        @Override
        public boolean isFireResistant() {
            return gear().fireproof();
        }

        @Override
        public boolean canBeHurtBy(DamageSource from) {
            return !gear().fireproof() || !from.is(DamageTypeTags.IS_FIRE);
        }

        @Override
        public Rarity getRarity(ItemStack stack) {
            return gear().like == null ? super.getRarity(stack) : gear().like.getRarity(stack);
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.max(0, super.getBarWidth(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lore(gear(), lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return shiny(gear(), stack);
        }

        @Override
        public boolean isEdible() {
            return gear().food != null;
        }

        @Override
        public FoodProperties getFoodProperties() {
            return gear().food;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear(), super.getUseAnimation(stack));
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return eatTime(gear(), super.getUseDuration(stack));
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear(), super.getEatingSound());
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            return eaten(gear(), this, super.finishUsingItem(stack, level, by), level, by);
        }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return digs(gear(), super.getDestroySpeed(stack, state));
        }
    }

    private static final class Shovel extends ShovelItem implements Made {
        Shovel(Gear gear, Properties properties) {
            super(gear, 0, 0, properties);
        }

        @Override
        public Gear gear() {
            return (Gear) getTier();
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return Items.use(gear(), this, level, player, hand, () -> super.use(level, player, hand));
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return numbers(gear(), slot, liked(gear(), slot));
        }

        @Override
        public int getEnchantmentValue() {
            return gear().enchanting();
        }

        @Override
        public boolean isValidRepairItem(ItemStack broken, ItemStack with) {
            return gear().repairs(broken, with);
        }

        @Override
        public boolean isFireResistant() {
            return gear().fireproof();
        }

        @Override
        public boolean canBeHurtBy(DamageSource from) {
            return !gear().fireproof() || !from.is(DamageTypeTags.IS_FIRE);
        }

        @Override
        public Rarity getRarity(ItemStack stack) {
            return gear().like == null ? super.getRarity(stack) : gear().like.getRarity(stack);
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.max(0, super.getBarWidth(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lore(gear(), lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return shiny(gear(), stack);
        }

        @Override
        public boolean isEdible() {
            return gear().food != null;
        }

        @Override
        public FoodProperties getFoodProperties() {
            return gear().food;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear(), super.getUseAnimation(stack));
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return eatTime(gear(), super.getUseDuration(stack));
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear(), super.getEatingSound());
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            return eaten(gear(), this, super.finishUsingItem(stack, level, by), level, by);
        }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return digs(gear(), super.getDestroySpeed(stack, state));
        }
    }

    private static final class Hoe extends HoeItem implements Made {
        Hoe(Gear gear, Properties properties) {
            super(gear, 0, 0, properties);
        }

        @Override
        public Gear gear() {
            return (Gear) getTier();
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return Items.use(gear(), this, level, player, hand, () -> super.use(level, player, hand));
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return numbers(gear(), slot, liked(gear(), slot));
        }

        @Override
        public int getEnchantmentValue() {
            return gear().enchanting();
        }

        @Override
        public boolean isValidRepairItem(ItemStack broken, ItemStack with) {
            return gear().repairs(broken, with);
        }

        @Override
        public boolean isFireResistant() {
            return gear().fireproof();
        }

        @Override
        public boolean canBeHurtBy(DamageSource from) {
            return !gear().fireproof() || !from.is(DamageTypeTags.IS_FIRE);
        }

        @Override
        public Rarity getRarity(ItemStack stack) {
            return gear().like == null ? super.getRarity(stack) : gear().like.getRarity(stack);
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.max(0, super.getBarWidth(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lore(gear(), lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return shiny(gear(), stack);
        }

        @Override
        public boolean isEdible() {
            return gear().food != null;
        }

        @Override
        public FoodProperties getFoodProperties() {
            return gear().food;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear(), super.getUseAnimation(stack));
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return eatTime(gear(), super.getUseDuration(stack));
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear(), super.getEatingSound());
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            return eaten(gear(), this, super.finishUsingItem(stack, level, by), level, by);
        }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return digs(gear(), super.getDestroySpeed(stack, state));
        }
    }

    private static final class Bow extends BowItem implements Made {
        private final Gear gear;

        Bow(Gear gear, Properties properties) {
            super(properties);
            this.gear = gear;
        }

        @Override
        public Gear gear() {
            return gear;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return Items.use(gear, this, level, player, hand, () -> super.use(level, player, hand));
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return numbers(gear, slot, liked(gear, slot));
        }

        @Override
        public int getEnchantmentValue() {
            return gear.enchanting();
        }

        @Override
        public boolean isValidRepairItem(ItemStack broken, ItemStack with) {
            return gear.repairs(broken, with);
        }

        @Override
        public boolean isFireResistant() {
            return gear.fireproof();
        }

        @Override
        public boolean canBeHurtBy(DamageSource from) {
            return !gear.fireproof() || !from.is(DamageTypeTags.IS_FIRE);
        }

        @Override
        public Rarity getRarity(ItemStack stack) {
            return gear.like == null ? super.getRarity(stack) : gear.like.getRarity(stack);
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.max(0, super.getBarWidth(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lore(gear, lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return shiny(gear, stack);
        }

        @Override
        public void releaseUsing(ItemStack stack, Level level, LivingEntity by, int left) {
            super.releaseUsing(stack, level, by, left);
            if (level.isClientSide()) return;
            for (AbstractArrow arrow : level.getEntitiesOfClass(AbstractArrow.class, by.getBoundingBox().inflate(NEAR), arrow -> arrow.tickCount == 0 && arrow.getOwner() == by)) arrow.addTag(Bits.SHOT + gear.item.id());
        }
    }

    private static final class Armor extends ArmorItem implements Made {
        private final Gear gear;

        Armor(Gear gear, ArmorItem like, Properties properties) {
            super(like.getMaterial(), like.getType(), properties);
            this.gear = gear;
        }

        @Override
        public Gear gear() {
            return gear;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return Items.use(gear, this, level, player, hand, () -> super.use(level, player, hand));
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return numbers(gear, slot, super.getDefaultAttributeModifiers(slot));
        }

        @Override
        public int getEnchantmentValue() {
            return gear.enchanting();
        }

        @Override
        public boolean isValidRepairItem(ItemStack broken, ItemStack with) {
            return gear.repairs(broken, with);
        }

        @Override
        public boolean isFireResistant() {
            return gear.fireproof();
        }

        @Override
        public boolean canBeHurtBy(DamageSource from) {
            return !gear.fireproof() || !from.is(DamageTypeTags.IS_FIRE);
        }

        @Override
        public Rarity getRarity(ItemStack stack) {
            return gear.like == null ? super.getRarity(stack) : gear.like.getRarity(stack);
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.max(0, super.getBarWidth(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lore(gear, lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return shiny(gear, stack);
        }

        @Override
        public ArmorMaterial getMaterial() {
            return worn(gear, material);
        }

        @Override
        public int getDefense() {
            Integer armor = gear.item.get("armor");
            return armor == null ? super.getDefense() : armor;
        }
    }

    private static final class Leather extends DyeableArmorItem implements Made {
        private final Gear gear;

        Leather(Gear gear, ArmorItem like, Properties properties) {
            super(like.getMaterial(), like.getType(), properties);
            this.gear = gear;
        }

        @Override
        public Gear gear() {
            return gear;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return Items.use(gear, this, level, player, hand, () -> super.use(level, player, hand));
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return numbers(gear, slot, super.getDefaultAttributeModifiers(slot));
        }

        @Override
        public int getEnchantmentValue() {
            return gear.enchanting();
        }

        @Override
        public boolean isValidRepairItem(ItemStack broken, ItemStack with) {
            return gear.repairs(broken, with);
        }

        @Override
        public boolean isFireResistant() {
            return gear.fireproof();
        }

        @Override
        public boolean canBeHurtBy(DamageSource from) {
            return !gear.fireproof() || !from.is(DamageTypeTags.IS_FIRE);
        }

        @Override
        public Rarity getRarity(ItemStack stack) {
            return gear.like == null ? super.getRarity(stack) : gear.like.getRarity(stack);
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.max(0, super.getBarWidth(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lore(gear, lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return shiny(gear, stack);
        }

        @Override
        public ArmorMaterial getMaterial() {
            return worn(gear, material);
        }

        @Override
        public int getDefense() {
            Integer armor = gear.item.get("armor");
            return armor == null ? super.getDefense() : armor;
        }

        @Override
        public int getColor(ItemStack stack) {
            return getMaterial() == material ? super.getColor(stack) : 0xFFFFFF;
        }
    }
}
