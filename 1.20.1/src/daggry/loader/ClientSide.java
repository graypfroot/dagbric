package daggry.loader;

import dagbric.mixin.ScreenAccess;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

final class ClientSide extends Side {
    private final Minecraft game = Minecraft.getInstance();

    @Override
    Executor main() {
        return game;
    }

    @Override
    void show(String text, boolean bad) {
        game.execute(() -> {
            if (game.player == null) return;
            var line = Component.literal(text.replace("\r", ""));
            game.player.sendSystemMessage(bad ? line.withStyle(ChatFormatting.RED) : line);
        });
    }

    @Override
    boolean shows(ServerPlayer player) {
        return game.player != null && game.player.getUUID().equals(player.getUUID());
    }

    @Override
    boolean offers(String item) {
        if (game.getConnection() == null || ClientMods.home()) return true;
        Match.Deal deal = ClientMods.deal();
        return deal != null && deal.items().contains(item);
    }

    @Override
    boolean keepsGoing() {
        return Live.shared || Live.current() == null && game.getConnection() != null;
    }

    @Override
    ModClient.Screen screen() {
        return ClientMods.screen();
    }

    @Override
    Reload.When when() {
        var server = game.getSingleplayerServer();
        if (server == null) return game.getConnection() == null ? Reload.When.NOW : Reload.When.LATER;
        return server.getPlayerCount() > 1 ? Reload.When.ASK : Reload.When.NOW;
    }

    @Override
    CompletableFuture<Void> pictures() {
        return game.reloadResourcePacks();
    }

    @Override
    void errors() {
        game.execute(() -> {
            Screen screen = game.screen;
            if (screen instanceof ErrorScreen) game.setScreen(Errors.none() ? new TitleScreen() : new ErrorScreen());
            else if (screen instanceof TitleScreen) screen.resize(game, screen.width, screen.height);
        });
    }

    static void addButton(TitleScreen screen) {
        if (Errors.none()) return;
        Component label = Component.literal(Errors.title());
        Minecraft game = Minecraft.getInstance();
        Button button = Button.builder(label, b -> game.setScreen(new ErrorScreen())).bounds(4, 4, game.font.width(label) + 16, 20).build();
        ((ScreenAccess) screen).dagbric$add(button);
    }
}
