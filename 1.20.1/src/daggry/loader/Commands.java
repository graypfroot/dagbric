package daggry.loader;

import daggry.api.CommandUse;
import daggry.api.Player;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

final class Commands {
    private static final Set<String> told = ConcurrentHashMap.newKeySet();

    static void register(CommandDispatcher<CommandSourceStack> to, CommandBuildContext context) {
        admin(to);
        for (LoadedMod mod : Mods.all) {
            for (ModCommand.Node node : mod.commands.next.values()) {
                String name = node.part.name();
                if (to.getRoot().getChild(name) != null) {
                    if (told.add(mod.id + " " + name)) Log.bad(mod.id + ": skipped /" + name + ", there's already a command called that", null);
                    continue;
                }
                to.getRoot().addChild(build(node, Set.of(), context).build());
            }
        }
    }

    private static void admin(CommandDispatcher<CommandSourceStack> to) {
        Predicate<CommandSourceStack> cheats = from -> from.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS);
        var all = net.minecraft.commands.Commands.literal("daggry").executes(context -> tell(context, Admin::list));
        all.then(net.minecraft.commands.Commands.literal("errors").executes(context -> tell(context, Admin::errors)));
        all.then(net.minecraft.commands.Commands.literal("reload").executes(context -> tell(context, Admin::reload)));
        all.then(net.minecraft.commands.Commands.literal("on").then(net.minecraft.commands.Commands.argument("mod", StringArgumentType.word())
            .executes(context -> tell(context, () -> Admin.on(StringArgumentType.getString(context, "mod"))))));
        if (Mods.server()) all.requires(cheats);
        to.register(all);
    }

    private static int tell(CommandContext<CommandSourceStack> context, Supplier<String> text) {
        if (!Admin.allowed(context.getSource())) return fail(context.getSource(), "only the host can use that");
        context.getSource().sendSystemMessage(Component.literal(text.get()));
        return 1;
    }

    private static ArgumentBuilder<CommandSourceStack, ?> build(ModCommand.Node node, Set<String> before, CommandBuildContext game) {
        ModCommand.Part part = node.part;
        Set<String> given = new HashSet<>(before);
        ArgumentBuilder<CommandSourceStack, ?> made;
        if (part.kind() == ModCommand.Kind.FIXED) {
            made = net.minecraft.commands.Commands.literal(part.name());
        } else {
            made = net.minecraft.commands.Commands.argument(part.name(), type(part, game));
            given.add(part.name());
        }
        Predicate<CommandSourceStack> cheats = from -> from.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS);
        if (!node.free()) made.requires(cheats);
        if (node.end != null) made.executes(context -> run(node.end, context, given, cheats));
        for (ModCommand.Node next : node.next.values()) made.then(build(next, given, game));
        return made;
    }

    private static ArgumentType<?> type(ModCommand.Part part, CommandBuildContext game) {
        return switch (part.kind()) {
            case WORD -> StringArgumentType.word();
            case TEXT -> StringArgumentType.greedyString();
            case NUMBER -> part.min() == Integer.MIN_VALUE ? IntegerArgumentType.integer() : IntegerArgumentType.integer(part.min(), part.max());
            case DECIMAL -> DoubleArgumentType.doubleArg();
            case PLAYER -> EntityArgument.player();
            case ITEM -> ItemArgument.item(game);
            default -> throw new IllegalStateException();
        };
    }

    private static int run(ModCommand first, CommandContext<CommandSourceStack> context, Set<String> given, Predicate<CommandSourceStack> cheats) throws CommandSyntaxException {
        CommandSourceStack from = context.getSource();
        LoadedMod mod = Mods.byId(first.mod.id);
        ModCommand command = mod == null ? null : mod.used.get(first.words);
        if (command == null) return fail(from, "that command was removed");
        if (command.cheats && !cheats.test(from)) return fail(from, "you need cheats for that");
        if (mod.off) return fail(from, mod.id + " is turned off, it broke earlier");
        Map<String, Object> values = new HashMap<>();
        for (ModCommand.Part part : command.parts) {
            if (!given.contains(part.name()) || part.kind() == ModCommand.Kind.FIXED) continue;
            values.put(part.name(), switch (part.kind()) {
                case NUMBER -> IntegerArgumentType.getInteger(context, part.name());
                case DECIMAL -> DoubleArgumentType.getDouble(context, part.name());
                case PLAYER -> new Person(mod, EntityArgument.getPlayer(context, part.name()));
                case ITEM -> BuiltInRegistries.ITEM.getKey(ItemArgument.getItem(context, part.name()).getItem()).toString();
                default -> StringArgumentType.getString(context, part.name());
            });
        }
        boolean[] nobody = new boolean[1];
        boolean worked = mod.run("when /" + command.words + " was used", () -> {
            try {
                command.run.accept(new Use(command, from, values));
            } catch (NeedsPlayer error) {
                nobody[0] = true;
            }
        });
        if (nobody[0]) return fail(from, "only a player can use that");
        if (!worked && from.getPlayer() != null && Side.now.shows(from.getPlayer())) return 0;
        if (!worked) return fail(from, mod.off ? mod.id + " broke, so it's turned off now" : mod.id + " has a problem with that");
        return 1;
    }

    private static int fail(CommandSourceStack to, String why) {
        to.sendFailure(Component.literal(why));
        return 0;
    }

    private static final class NeedsPlayer extends RuntimeException {
        NeedsPlayer() {
            super("only a player can use that", null, false, false);
        }
    }

    private record Use(ModCommand command, CommandSourceStack from, Map<String, Object> values) implements CommandUse {
        @Override
        public Player player() {
            var player = from.getPlayer();
            if (player == null) throw new NeedsPlayer();
            return new Person(command.mod, player);
        }

        @Override
        public void tell(String text) {
            from.sendSystemMessage(Component.literal(text));
        }

        @Override
        public boolean has(String name) {
            if (command.parts.stream().noneMatch(p -> p.kind() != ModCommand.Kind.FIXED && p.name().equals(name)))
                throw new IllegalArgumentException("/" + command.words + " has no value called " + name);
            return values.containsKey(name);
        }

        private <T> T get(String name, Class<T> type, String what) {
            if (!has(name)) throw new IllegalArgumentException(name + " wasn't given, check has(\"" + name + "\") first or pass a default");
            Object value = values.get(name);
            if (!type.isInstance(value)) throw new IllegalArgumentException(name + " isn't " + what);
            return type.cast(value);
        }

        @Override
        public String text(String name) {
            return get(name, String.class, "text");
        }

        @Override
        public int number(String name) {
            return get(name, Integer.class, "a number");
        }

        @Override
        public double decimal(String name) {
            return get(name, Number.class, "a number").doubleValue();
        }

        @Override
        public Player player(String name) {
            return get(name, Player.class, "a player");
        }
    }
}
