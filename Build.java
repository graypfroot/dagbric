import java.io.OutputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.regex.*;
import java.util.stream.Stream;
import javax.tools.ToolProvider;

class Build {
    record Version(String minecraft, int java, boolean scrambled, String base) {}

    static final List<Version> ALL = List.of(new Version("26.4.1", 25, false, null), new Version("1.21.1", 21, true, "1.20.1"), new Version("1.20.1", 17, true, null));
    static final Set<String> SHARED = Set.of("Admin.java", "ClientMods.java", "Beast.java", "Being.java", "Body.java", "Crash.java", "Door.java", "Errors.java", "Figures.java", "Front.java", "Given.java", "Groups.java", "Hello.java", "Inbox.java", "Kept.java", "Kinds.java", "Letter.java", "Match.java", "Events.java", "Land.java", "Live.java", "LoadedMod.java", "Log.java", "Loot.java", "ModBlock.java", "ModClient.java", "ModCommand.java", "ModItem.java", "ModKey.java", "ModRecipe.java", "Mods.java", "Moves.java", "Names.java", "Packets.java", "Person.java", "Picture.java", "Pictures.java", "Plants.java", "Presses.java", "Reload.java", "ServerSide.java", "Settings.java", "Shapes.java", "Side.java", "Sight.java", "Spot.java", "Spots.java", "Tabs.java", "Torch.java", "Track.java", "Using.java", "Walk.java", "Words.java", "Worlds.java");
    static final Set<String> AGENT = Set.of("Agent.java", "Patcher.java", "Start.java");
    static final Path here = Path.of("").toAbsolutePath(), out = here.resolve("build");

    public static void main(String[] args) throws Exception {
        List<String> only = new ArrayList<>(List.of(args));
        Path game = gameDir();
        for (String arg : args) if (Files.isDirectory(Path.of(arg, "versions"))) {
            game = Path.of(arg);
            only.remove(arg);
        }
        for (Version version : ALL) if (only.isEmpty() || only.contains(version.minecraft)) build(version, game);
    }

    static void build(Version version, Path game) throws Exception {
        String id = version.minecraft;
        Path json = game.resolve("versions").resolve(id).resolve(id + ".json"), jar = json.resolveSibling(id + ".jar");
        if (!Files.exists(jar)) throw new Exception("open " + id + " in the minecraft launcher once first");
        Path fabric = game.resolve("libraries/net/fabricmc");
        if (!Files.exists(fabric)) throw new Exception("install fabric in the minecraft launcher first");

        List<String> libs = new ArrayList<>();
        Matcher paths = Pattern.compile("\"path\":\\s*\"([^\"]+\\.jar)\"").matcher(Files.readString(json));
        while (paths.find()) libs.add(game.resolve("libraries").resolve(paths.group(1)).toString());
        libs.addAll(jars(fabric));
        libs.add(extras(fabric).toString());

        Path work = out.resolve(id), classes = work.resolve("classes");
        delete(classes);
        Files.createDirectories(work);
        Object names = null;
        Path named = work.resolve("minecraft.jar");
        if (version.scrambled) {
            Path list = work.resolve("names.txt"), intermediary = fabric.resolve("intermediary").resolve(id).resolve("intermediary-" + id + ".jar");
            if (!Files.exists(intermediary)) throw new Exception("install fabric for " + id + " in the minecraft launcher first");
            if (!Files.exists(list)) {
                Matcher url = Pattern.compile("\"client_mappings\":\\s*\\{[^}]*\"url\":\\s*\"([^\"]+)\"").matcher(Files.readString(json));
                if (!url.find()) throw new Exception("no names for " + id);
                try (var in = URI.create(url.group(1)).toURL().openStream()) {
                    Path part = work.resolve("names.part");
                    Files.copy(in, part, StandardCopyOption.REPLACE_EXISTING);
                    Files.move(part, list, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            names = remap(game).getConstructor(Path.class, Path.class).newInstance(list, intermediary);
            if (!Files.exists(named)) {
                Path part = work.resolve("minecraft.part");
                names.getClass().getMethod("game", Path.class, Path.class).invoke(names, jar, part);
                Files.move(part, named, StandardCopyOption.REPLACE_EXISTING);
            }
            libs.add(0, named.toString());
        } else libs.add(0, jar.toString());

        List<Path> sources = new ArrayList<>(java(here.resolveSibling("daggry-api").resolve("src")));
        for (Path file : java(here.resolveSibling("daggry-loader").resolve("src"))) {
            String name = file.getFileName().toString();
            if (version.scrambled ? SHARED.contains(name) : !AGENT.contains(name)) sources.add(file);
        }
        Path ours = here.resolve(id).resolve("src");
        if (version.base != null) {
            Path base = here.resolve(version.base).resolve("src");
            for (Path file : java(base)) if (!Files.exists(ours.resolve(base.relativize(file)))) sources.add(file);
        }
        sources.addAll(java(ours));
        Path loader = here.resolveSibling("daggry-loader"), list = version.scrambled ? here.resolve(id) : loader;
        sources.addAll(java(shapes(list.resolve("shapes.txt"), (version.scrambled ? ours : loader.resolve("src")).resolve("daggry/loader/Real.java"), work.resolve("shapes"))));
        compile(sources, classes, String.join(java.io.File.pathSeparator, libs), version.java);
        if (names != null) names.getClass().getMethod("mod", Path.class, Path.class).invoke(names, named, classes);
        Files.copy(here.resolve("LICENSE"), classes.resolve("LICENSE_dagbric"));

        Manifest plain = new Manifest();
        plain.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        Path made = out.resolve("dagbric-" + id + ".jar");
        jar(made, plain, here.resolve(id).resolve("files"), classes);
        System.out.println(made.getFileName() + ", " + Files.size(made) / 1024 + " KB");
    }

    static Path shapes(Path list, Path real, Path to) throws Exception {
        String text = Files.readString(real);
        delete(to);
        Files.createDirectories(to);
        for (String line : Files.readAllLines(list)) {
            String[] shape = line.split(" ", 3);
            Files.writeString(to.resolve("Real" + shape[0] + ".java"), text.replace("class Real extends Block", "class Real" + shape[0] + " extends net.minecraft.world.level.block." + shape[1])
                .replace("Real(Properties properties)", "Real" + shape[0] + "(Properties properties)").replace("super(properties)", "super(" + shape[2] + ")"));
        }
        return to;
    }

    static Path extras(Path fabric) throws Exception {
        for (String jar : jars(fabric.resolve("fabric-loader"))) try (JarFile loader = new JarFile(jar)) {
            for (JarEntry entry : Collections.list(loader.entries())) if (entry.getName().matches("META-INF/jars/mixinextras.*\\.jar")) {
                Path to = out.resolve("mixinextras.jar");
                Files.createDirectories(out);
                try (var in = loader.getInputStream(entry)) {
                    Files.copy(in, to, StandardCopyOption.REPLACE_EXISTING);
                }
                return to;
            }
        }
        throw new Exception("this fabric loader is too old, install the newest one");
    }

    static Class<?> remap(Path game) throws Exception {
        List<String> asm = jars(game.resolve("libraries/org/ow2/asm"));
        Path tools = out.resolve("tools");
        compile(java(here.resolve("tools")), tools, String.join(java.io.File.pathSeparator, asm), 25);
        List<URL> urls = new ArrayList<>(List.of(tools.toUri().toURL()));
        for (String jar : asm) urls.add(Path.of(jar).toUri().toURL());
        return new URLClassLoader(urls.toArray(URL[]::new)).loadClass("Remap");
    }

    static List<String> jars(Path dir) throws Exception {
        try (Stream<Path> files = Files.walk(dir)) {
            return files.map(Path::toString).filter(f -> f.endsWith(".jar")).sorted(Comparator.reverseOrder()).toList();
        }
    }

    static List<Path> java(Path dir) throws Exception {
        try (Stream<Path> files = Files.walk(dir)) {
            return files.filter(f -> f.toString().endsWith(".java")).toList();
        }
    }

    static void delete(Path dir) throws Exception {
        if (!Files.exists(dir)) return;
        try (Stream<Path> old = Files.walk(dir)) {
            for (Path p : old.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }

    static Path gameDir() {
        String os = System.getProperty("os.name").toLowerCase(), home = System.getProperty("user.home");
        if (os.contains("win")) return Path.of(System.getenv("APPDATA"), ".minecraft");
        return os.contains("mac") ? Path.of(home, "Library/Application Support/minecraft") : Path.of(home, ".minecraft");
    }

    static void compile(List<Path> sources, Path to, String cp, int java) throws Exception {
        List<String> args = new ArrayList<>(List.of("-d", to.toString(), "-cp", cp, "-proc:none", "-nowarn", "-Xlint:-options", "--release", "" + java));
        for (Path file : sources) args.add(file.toString());
        if (ToolProvider.getSystemJavaCompiler().run(null, null, null, args.toArray(String[]::new)) != 0) System.exit(1);
    }

    static void jar(Path file, Manifest manifest, Path... dirs) throws Exception {
        try (OutputStream raw = Files.newOutputStream(file); JarOutputStream jar = new JarOutputStream(raw, manifest)) {
            for (Path dir : dirs) try (Stream<Path> files = Files.walk(dir)) {
                for (Path f : files.filter(Files::isRegularFile).sorted().toList()) {
                    jar.putNextEntry(new JarEntry(dir.relativize(f).toString().replace('\\', '/')));
                    Files.copy(f, jar);
                }
            }
        }
    }
}
