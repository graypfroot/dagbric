package daggry.loader;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.FittingMultiLineTextWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class ErrorScreen extends Screen {
    private static final int WIDE = 100;
    private final String text = Errors.text();

    ErrorScreen() {
        super(Component.literal(Errors.title()));
    }

    @Override
    protected void init() {
        addRenderableWidget(new FittingMultiLineTextWidget(20, 32, width - 40, height - 72, Component.literal(text), font));
        int x = (width - 3 * WIDE - 16) / 2, y = height - 28;
        addRenderableWidget(Button.builder(Component.literal("Open Mods Folder"), b -> Util.getPlatform().openFile(Mods.dir.toFile())).bounds(x, y, WIDE, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Copy"), b -> {
            minecraft.keyboardHandler.setClipboard(text);
            b.setMessage(Component.literal("Copied"));
        }).bounds(x + WIDE + 8, y, WIDE, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, b -> onClose()).bounds(x + 2 * WIDE + 16, y, WIDE, 20).build());
    }

    @Override
    public void render(GuiGraphics to, int mouseX, int mouseY, float part) {
        renderBackground(to);
        to.drawCenteredString(font, title, width / 2, 12, 0xffffff);
        super.render(to, mouseX, mouseY, part);
    }

    @Override
    public Component getNarrationMessage() {
        return CommonComponents.joinForNarration(title, Component.literal(text));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(new TitleScreen());
    }
}
