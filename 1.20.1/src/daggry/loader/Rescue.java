package daggry.loader;

import dagbric.mixin.MinecraftAccess;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;

import net.minecraft.CrashReport;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

final class Rescue {
    private static final int MOST = 10;
    private static final long TOO_SOON = 5_000_000_000L;
    private static int count;
    private static long last;
    private static boolean busy;

    static boolean recover(Minecraft game, CrashReport report) {
        Throwable error = report.getException();
        Crash.Cause cause = Crash.find(error);
        report.getSystemReport().setDetail("Daggry mods", Mods.all.stream().map(m -> m.id + (m.off ? " (off)" : "")).collect(Collectors.joining(", ")));
        if (cause != null) report.getSystemReport().setDetail("Daggry blames", cause.place());
        if (game == null || !(Side.now instanceof ClientSide) || busy || count >= MOST) return false;
        if (error instanceof VirtualMachineError && !(error instanceof StackOverflowError)) return false;
        if (game.screen instanceof CrashScreen && System.nanoTime() - last < TOO_SOON) return false;
        busy = true;
        try {
            count++;
            Path saved = save(game, game.fillReport(report));
            if (cause != null && cause.mod() != null) {
                cause.mod().stop();
                Errors.add(cause.mod(), cause.mod().id + " crashed minecraft, turned it off\n  " + cause.place() + "\n  " + Crash.describe(error));
            }
            Log.bad(cause == null ? "minecraft crashed, no mod in the error" : "minecraft crashed because of " + cause.place(), null);
            forget(game);
            finishFrame();
            if (game.level != null) game.level.disconnect();
            if (game.level != null || game.getSingleplayerServer() != null) game.clearLevel(new GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));
            forget(game);
            game.setScreen(new CrashScreen(cause, error, report, saved));
            last = System.nanoTime();
        } catch (Throwable worse) {
            Log.bad("couldn't get back to the menu after the crash", worse);
            return false;
        } finally {
            busy = false;
        }
        game.run();
        return true;
    }

    private static Path save(Minecraft game, CrashReport report) {
        Path file = report.getSaveFile() != null ? report.getSaveFile().toPath() : game.gameDirectory.toPath().resolve("crash-reports").resolve("crash-" + Util.getFilenameFormattedDateTime() + "-client.txt");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, report.getFriendlyReport());
            return file.toAbsolutePath();
        } catch (IOException error) {
            Log.bad("couldn't save the crash report", error);
            return null;
        }
    }

    static void finishFrame() {
        BufferBuilder drawing = Tesselator.getInstance().getBuilder();
        if (drawing.building()) {
            var half = drawing.endOrDiscardIfEmpty();
            if (half != null) half.release();
        }
        PoseStack poses = RenderSystem.getModelViewStack();
        while (!poses.clear()) poses.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableScissor();
    }

    private static void forget(Minecraft game) {
        ((MinecraftAccess) game).dagbric$crash(null);
    }
}
