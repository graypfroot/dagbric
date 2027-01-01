package daggry.loader;

import net.minecraft.CrashReport;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;

final class CrashScreen extends Screen {
    private static final int WIDE = 100;
    private final Component text;
    private final CrashReport report;
    private final Path saved;

    CrashScreen(Crash.Cause cause, Throwable error, CrashReport report, Path saved) {
        super(Component.literal("Minecraft crashed"));
        this.report = report;
        this.saved = saved;
        String who = cause == null ? "No mod shows up in the error."
            : cause.mod() == null ? cause.place()
            : cause.mod().id + " caused it, so it's turned off now.\n" + cause.place();
        this.text = Component.literal(who + "\n\n" + Crash.describe(error));
    }

    @Override
    protected void init() {
        MultiLineTextWidget shown = new MultiLineTextWidget(text, font).setCentered(true).setMaxRows(12).setMaxWidth(width - 50);
        shown.setX((width - shown.getWidth()) / 2);
        shown.setY((height - shown.getHeight()) / 2);
        addRenderableWidget(shown);
        int count = saved == null ? 2 : 3, x = (width - count * WIDE - (count - 1) * 8) / 2, y = height - 28;
        if (saved != null) {
            addRenderableWidget(Button.builder(Component.literal("Open Report"), b -> Util.getPlatform().openFile(saved.toFile())).bounds(x, y, WIDE, 20).build());
            x += WIDE + 8;
        }
        addRenderableWidget(Button.builder(Component.literal("Copy Report"), b -> {
            minecraft.keyboardHandler.setClipboard(report.getFriendlyReport());
            b.setMessage(Component.literal("Copied"));
        }).bounds(x, y, WIDE, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Title Screen"), b -> onClose()).bounds(x + WIDE + 8, y, WIDE, 20).build());
    }

    @Override
    public void render(GuiGraphics to, int mouseX, int mouseY, float part) {
        renderBackground(to);
        to.drawCenteredString(font, title, width / 2, 12, 0xffffff);
        super.render(to, mouseX, mouseY, part);
    }

    @Override
    public Component getNarrationMessage() {
        return CommonComponents.joinForNarration(title, text);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(new TitleScreen());
    }
}
