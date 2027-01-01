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
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

final class Crash {
    static final String LOADER = "mod ";
    private static final int MOST = 10;
    private static final long TOO_SOON = 5_000_000_000L;
    private static int count;
    private static long last;
    private static boolean busy;

    record Cause(LoadedMod mod, String file, int line) {
        String place() {
            return file + (line > 0 ? ", line " + line : "");
        }
    }

    static Cause find(Throwable error) {
        List<Throwable> chain = new ArrayList<>();
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable at = error; at != null && seen.add(at); at = at.getCause()) chain.add(0, at);
        for (Throwable at : chain) {
            for (StackTraceElement frame : at.getStackTrace()) {
                String loader = frame.getClassLoaderName();
                if (loader == null || !loader.startsWith(LOADER)) continue;
                String file = loader.substring(LOADER.length());
                LoadedMod mod = null;
                for (LoadedMod m : Mods.all) if (mod == null && m.file != null && m.file.getFileName().toString().equals(file)) mod = m;
                return new Cause(mod, file, frame.getLineNumber());
            }
        }
        return null;
    }

    static String describe(Throwable error) {
        Throwable root = error;
        for (int i = 0; i < 50 && root.getCause() != null; i++) root = root.getCause();
        String text = root.getMessage();
        return root.getClass().getSimpleName() + (text == null ? "" : ": " + text.lines().findFirst().orElse(""));
    }

    static boolean recover(Minecraft game, CrashReport report) {
        Throwable error = report.getException();
        Cause cause = find(error);
        report.getSystemReport().setDetail("Daggry mods", Mods.all.stream().map(m -> m.id + (m.off ? " (off)" : "")).collect(Collectors.joining(", ")));
        if (cause != null) report.getSystemReport().setDetail("Daggry blames", cause.place());
        if (game == null || !Errors.shown || busy || count >= MOST) return false;
        if (error instanceof VirtualMachineError && !(error instanceof StackOverflowError)) return false;
        if (game.screen instanceof CrashScreen && System.nanoTime() - last < TOO_SOON) return false;
        busy = true;
        try {
            count++;
            Path saved = save(game, game.fillReport(report));
            if (cause != null && cause.mod != null) {
                cause.mod.off = true;
                Errors.add(cause.mod, cause.mod.id + " crashed minecraft, turned it off\n  " + cause.place() + "\n  " + describe(error));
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
