package daggry.loader;

import dagbric.mixin.ItemAccess;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ChorusFruitItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.HoneyBottleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class Items {
    static final List<Item> made = new ArrayList<>();
    static final List<Item> blocks = new ArrayList<>();

    private static final Map<String, Gear> byId = new HashMap<>();
    private static final float EAT_TIME = 1.6f;
    private static final int CHORUS = 20;

    private static final class Gear implements Tier {
        final Item like;
        final Numbers live = new Numbers();
        volatile ModItem item;
        DataComponentMap plain;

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
        public TagKey<Block> getIncorrectBlocksForDrops() {
            return tier().getIncorrectBlocksForDrops();
        }

        @Override
        public int getEnchantmentValue() {
            return enchanting();
        }

        @Override
        public Ingredient getRepairIngredient() {
            return item.has("repair") ? any(item, item.get("repair")) : tier().getRepairIngredient();
        }

        int enchanting() {
            Integer level = item.get("enchanting");
            return level != null && !item.kind().isEmpty() ? level : like == null ? 0 : like.getEnchantmentValue();
        }

        boolean repairs(ItemStack broken, ItemStack with) {
            return item.has("repair") ? any(item, item.get("repair")).test(with) : like != null && like.isValidRepairItem(broken, with);
        }
    }

    private interface Made {
        Gear gear();
    }

    private static final class Numbers implements DataComponentMap {
        private volatile DataComponentMap now = EMPTY;

        @Override
        public <T> T get(DataComponentType<? extends T> type) {
            return now.get(type);
        }

        @Override
        public Set<DataComponentType<?>> keySet() {
            return now.keySet();
        }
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
        return like == stack.getItem() ? stack : stack.transmuteCopy(like);
    }

    static void swap(ModItem item) {
        Gear gear = byId.get(item.id());
        Item real = Bits.item(item.id());
        MinecraftServer server = Live.current();
        List<ServerPlayer> players = server == null ? List.of() : List.copyOf(server.getPlayerList().getPlayers());
        bonuses(real, players, false);
        gear.item = item;
        fill(real, gear);
        bonuses(real, players, true);
        AbstractFurnaceBlockEntity.invalidateCache();
    }

    private static void bonuses(Item item, List<ServerPlayer> players, boolean on) {
        for (ServerPlayer player : players) for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() != item) continue;
            stack.forEachModifier(slot, (attribute, modifier) -> {
                var now = player.getAttributes().getInstance(attribute);
                if (now == null) return;
                now.removeModifier(modifier.id());
                if (on) now.addTransientModifier(modifier);
            });
        }
    }

    private static void fill(Item real, Gear gear) {
        if (gear.plain == null) gear.plain = real.components();
        try {
            gear.live.now = numbers(real, gear);
        } catch (RuntimeException error) {
            Log.bad("couldn't set up " + gear.item.id(), error);
            if (gear.live.now.keySet().isEmpty()) gear.live.now = gear.plain;
        }
        ((ItemAccess) real).dagbric$components(gear.live);
    }

    private static DataComponentMap numbers(Item real, Gear gear) {
        ModItem item = gear.item;
        DataComponentMap base = gear.like == null ? gear.plain : gear.like.components();
        DataComponentMap.Builder all = DataComponentMap.builder().addAll(base);

        Integer size = item.get("stack size"), uses = item.get("durability");
        if (size != null) all.set(DataComponents.MAX_STACK_SIZE, size);
        boolean breaks = uses == null ? base.has(DataComponents.MAX_DAMAGE) : uses > 0;
        if (uses != null) {
            all.set(DataComponents.MAX_DAMAGE, breaks ? uses : null);
            all.set(DataComponents.DAMAGE, breaks ? 0 : null);
        }
        if (breaks) all.set(DataComponents.MAX_STACK_SIZE, 1);
        if (item.has("fireproof")) all.set(DataComponents.FIRE_RESISTANT, Unit.INSTANCE);

        FoodProperties food = food(item, base.get(DataComponents.FOOD));
        if (food != null) all.set(DataComponents.FOOD, food);

        Double speed = item.get("mining speed");
        Tool tool = base.get(DataComponents.TOOL);
        if (speed != null && tool != null) {
            List<Tool.Rule> rules = new ArrayList<>();
            for (Tool.Rule rule : tool.rules()) {
                boolean mines = rule.speed().isPresent() && rule.correctForDrops().orElse(false) && rule.blocks() instanceof HolderSet.Named<?>;
                rules.add(mines ? new Tool.Rule(rule.blocks(), Optional.of(speed.floatValue()), rule.correctForDrops()) : rule);
            }
            all.set(DataComponents.TOOL, new Tool(rules, tool.defaultMiningSpeed(), tool.damagePerBlock()));
        }

        ItemAttributeModifiers numbers = real instanceof Armor ? real.getDefaultAttributeModifiers() : base.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        Double damage = item.get("damage"), swings = item.get("attack speed");
        if (damage != null) numbers = numbers.withModifierAdded(Attributes.ATTACK_DAMAGE, plus(Item.BASE_ATTACK_DAMAGE_ID, damage - 1), EquipmentSlotGroup.MAINHAND);
        if (swings != null) numbers = numbers.withModifierAdded(Attributes.ATTACK_SPEED, plus(Item.BASE_ATTACK_SPEED_ID, swings - 4), EquipmentSlotGroup.MAINHAND);
        return all.set(DataComponents.ATTRIBUTE_MODIFIERS, numbers).build();
    }

    private static FoodProperties food(ModItem item, FoodProperties was) {
        if (was == null && !item.has("food") && !item.has("drink")) return null;
        Double points = item.get("saturation"), seconds = item.get("eat time");
        if (was == null) was = new FoodProperties(0, 0, false, EAT_TIME, Optional.empty(), List.of());
        int hunger = item.has("food") ? item.<Integer>get("food") : was.nutrition();
        return new FoodProperties(hunger, points == null ? was.saturation() : points.floatValue(), hunger == 0 || item.has("always eat") || was.canAlwaysEat(),
            seconds == null ? was.eatSeconds() : seconds.floatValue(), Optional.empty(), was.effects());
    }

    private static AttributeModifier plus(ResourceLocation id, double amount) {
        return new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE);
    }

    private static Ingredient any(ModItem item, String with) {
        if (!with.startsWith("#")) {
            Item found = find(item, "repairWith", with);
            return found == null ? Ingredient.EMPTY : Ingredient.of(found);
        }
        ResourceLocation tag = ResourceLocation.tryParse(with.substring(1));
        return tag == null ? Ingredient.EMPTY : Ingredient.of(TagKey.create(Registries.ITEM, tag));
    }

    private static Item find(ModItem item, String what, String id) {
        if (exists(id)) return BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(id));
        item.tell("can't use " + id + " for " + what + "(), no item called that");
        return null;
    }

    public static void fuels(Map<Item, Integer> fuels) {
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
                ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(mod.id, item.path));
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
    }

    static void fill() {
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
        ItemStack gives = leftover(gear);
        ItemStack left = stack;
        if (!gives.isEmpty() && by instanceof Player player) left = player.hasInfiniteMaterials() ? stack : give(player, stack, gives);
        else if (!gives.isEmpty() && stack.isEmpty()) left = gives;
        Using.eaten(gear.item, real, left, level, by);
        return left;
    }

    private static ItemStack leftover(Gear gear) {
        if (gear.item.has("leftover")) {
            Item found = find(gear.item, "leftover", gear.item.get("leftover"));
            return found == null ? ItemStack.EMPTY : new ItemStack(found);
        }
        if (gear.like instanceof HoneyBottleItem) return new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
        if (gear.like instanceof MilkBucketItem) return new ItemStack(net.minecraft.world.item.Items.BUCKET);
        FoodProperties food = gear.like == null ? null : gear.like.components().get(DataComponents.FOOD);
        return food == null ? ItemStack.EMPTY : food.usingConvertsTo().map(ItemStack::copy).orElse(ItemStack.EMPTY);
    }

    private static ItemStack give(Player player, ItemStack stack, ItemStack gives) {
        if (stack.isEmpty()) return gives;
        if (!player.getInventory().add(gives)) player.drop(gives, false);
        return stack;
    }

    private static UseAnim eating(Gear gear, UseAnim normal) {
        return gear.item.has("drink") ? UseAnim.DRINK : normal;
    }

    private static SoundEvent sound(Gear gear, SoundEvent normal) {
        return gear.item.has("drink") ? SoundEvents.GENERIC_DRINK : normal;
    }

    private static final class Real extends Item implements Made {
        private final Gear gear;
        private final Item acts;

        Real(Gear gear, Properties properties) {
            super(properties);
            this.gear = gear;
            this.acts = gear.like == null || gear.like instanceof BlockItem || gear.like.getClass() == Item.class ? null : gear.like;
        }

        @Override
        public Gear gear() {
            return gear;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return Items.use(gear, this, level, player, hand, () -> acts == null ? super.use(level, player, hand) : acts.use(level, player, hand));
        }

        @Override
        public InteractionResult useOn(UseOnContext on) {
            return acts == null ? super.useOn(on) : acts.useOn(on);
        }

        @Override
        public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos at, LivingEntity by) {
            return acts == null ? super.mineBlock(stack, level, state, at, by) : acts.mineBlock(stack, level, state, at, by);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity by) {
            return gear.item.hits() || super.hurtEnemy(stack, target, by);
        }

        @Override
        public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity by) {
            if (gear.item.hits()) stack.hurtAndBreak(1, by, EquipmentSlot.MAINHAND);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            if (acts == null) return eaten(gear, this, super.finishUsingItem(stack, level, by), level, by);
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food != null && acts instanceof MilkBucketItem && by instanceof Player player) player.getFoodData().eat(food);
            acts.finishUsingItem(stack.copyWithCount(1), level, by);
            stack.consume(1, by);
            if (acts instanceof ChorusFruitItem && by instanceof ServerPlayer player) {
                player.getCooldowns().removeCooldown(acts);
                player.getCooldowns().addCooldown(this, CHORUS);
            }
            return eaten(gear, this, stack, level, by);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear, acts == null ? super.getUseAnimation(stack) : acts.getUseAnimation(stack));
        }

        @Override
        public int getUseDuration(ItemStack stack, LivingEntity by) {
            Double seconds = gear.item.get("eat time");
            return seconds != null ? Math.max(1, (int) Math.round(seconds * 20)) : acts == null ? super.getUseDuration(stack, by) : acts.getUseDuration(stack, by);
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear, acts == null ? super.getEatingSound() : acts.getEatingSound());
        }

        @Override
        public SoundEvent getDrinkingSound() {
            return acts == null ? super.getDrinkingSound() : acts.getDrinkingSound();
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
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lore(gear, lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return gear.item.glint || super.isFoil(stack);
        }
    }

    private static final class Sword extends SwordItem implements Made {
        Sword(Gear gear, Properties properties) {
            super(gear, properties);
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
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            return eaten(gear(), this, super.finishUsingItem(stack, level, by), level, by);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear(), super.getUseAnimation(stack));
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear(), super.getEatingSound());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lore(gear(), lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return gear().item.glint || super.isFoil(stack);
        }
    }

    private static final class Pickaxe extends PickaxeItem implements Made {
        Pickaxe(Gear gear, Properties properties) {
            super(gear, properties);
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
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            return eaten(gear(), this, super.finishUsingItem(stack, level, by), level, by);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear(), super.getUseAnimation(stack));
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear(), super.getEatingSound());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lore(gear(), lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return gear().item.glint || super.isFoil(stack);
        }
    }

    private static final class Axe extends AxeItem implements Made {
        Axe(Gear gear, Properties properties) {
            super(gear, properties);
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
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            return eaten(gear(), this, super.finishUsingItem(stack, level, by), level, by);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear(), super.getUseAnimation(stack));
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear(), super.getEatingSound());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lore(gear(), lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return gear().item.glint || super.isFoil(stack);
        }
    }

    private static final class Shovel extends ShovelItem implements Made {
        Shovel(Gear gear, Properties properties) {
            super(gear, properties);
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
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            return eaten(gear(), this, super.finishUsingItem(stack, level, by), level, by);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear(), super.getUseAnimation(stack));
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear(), super.getEatingSound());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lore(gear(), lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return gear().item.glint || super.isFoil(stack);
        }
    }

    private static final class Hoe extends HoeItem implements Made {
        Hoe(Gear gear, Properties properties) {
            super(gear, properties);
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
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity by) {
            return eaten(gear(), this, super.finishUsingItem(stack, level, by), level, by);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return eating(gear(), super.getUseAnimation(stack));
        }

        @Override
        public SoundEvent getEatingSound() {
            return sound(gear(), super.getEatingSound());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lore(gear(), lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return gear().item.glint || super.isFoil(stack);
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
        public int getEnchantmentValue() {
            return gear.enchanting();
        }

        @Override
        public boolean isValidRepairItem(ItemStack broken, ItemStack with) {
            return gear.repairs(broken, with);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lore(gear, lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return gear.item.glint || super.isFoil(stack);
        }
    }

    private static final class Armor extends ArmorItem implements Made {
        private final Gear gear;
        private volatile Holder<ArmorMaterial> dressed;

        Armor(Gear gear, ArmorItem like, Properties properties) {
            super(like.getMaterial(), like.getType(), properties);
            this.gear = gear;
        }

        @Override
        public Gear gear() {
            return gear;
        }

        @Override
        public Holder<ArmorMaterial> getMaterial() {
            ModItem item = gear.item;
            if (item.worn == null || item.undressed) return material;
            if (dressed != null) return dressed;
            ArmorMaterial like = material.value();
            return dressed = Holder.direct(new ArmorMaterial(like.defense(), like.enchantmentValue(), like.equipSound(), like.repairIngredient(),
                List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(item.mod.id, item.path))), like.toughness(), like.knockbackResistance()));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return Items.use(gear, this, level, player, hand, () -> super.use(level, player, hand));
        }

        @Override
        public int getDefense() {
            Integer armor = gear.item.get("armor");
            return armor == null ? super.getDefense() : armor;
        }

        @Override
        public ItemAttributeModifiers getDefaultAttributeModifiers() {
            ItemAttributeModifiers normal = super.getDefaultAttributeModifiers();
            return normal.withModifierAdded(Attributes.ARMOR, plus(ResourceLocation.withDefaultNamespace("armor." + type.getName()), getDefense()), EquipmentSlotGroup.bySlot(type.getSlot()));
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
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lore(gear, lines);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return gear.item.glint || super.isFoil(stack);
        }
    }
}
