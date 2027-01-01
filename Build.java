import java.io.OutputStream;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.regex.*;
import java.util.stream.Stream;
import javax.tools.ToolProvider;

class Build {
    static final String MINECRAFT = "26.4.1";
    static final Set<String> AGENT = Set.of("Agent.java", "Patcher.java");

    public static void main(String[] args) throws Exception {
        Path here = Path.of("").toAbsolutePath();
        Path api = here.resolveSibling("daggry-api"), loader = here.resolveSibling("daggry-loader");
        Path game = args.length > 0 ? Path.of(args[0]) : gameDir();
        Path version = game.resolve("versions").resolve(MINECRAFT);
        if (!Files.exists(version.resolve(MINECRAFT + ".jar"))) throw new Exception("open " + MINECRAFT + " in the minecraft launcher once first");

        List<String> libs = new ArrayList<>(List.of(version.resolve(MINECRAFT + ".jar").toString()));
        Matcher m = Pattern.compile("\"path\":\\s*\"([^\"]+\\.jar)\"").matcher(Files.readString(version.resolve(MINECRAFT + ".json")));
        while (m.find()) libs.add(game.resolve("libraries").resolve(m.group(1)).toString());

        try (Stream<Path> fabric = Files.walk(game.resolve("libraries/net/fabricmc"))) {
            fabric.map(Path::toString).filter(f -> f.endsWith(".jar")).forEach(libs::add);
        } catch (NoSuchFileException error) {
            throw new Exception("install fabric in the minecraft launcher first");
        }

        Path out = here.resolve("build");
        if (Files.exists(out)) try (Stream<Path> old = Files.walk(out)) {
            for (Path p : old.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
        Path classes = out.resolve("classes");
        compile(List.of(api.resolve("src"), loader.resolve("src"), here.resolve("src")), classes, String.join(java.io.File.pathSeparator, libs));
        Files.copy(here.resolve("LICENSE"), classes.resolve("LICENSE_dagbric"));

        Manifest plain = new Manifest();
        plain.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        jar(out.resolve("dagbric.jar"), plain, here.resolve("files"), classes);
        System.out.println("dagbric.jar, " + Files.size(out.resolve("dagbric.jar")) / 1024 + " KB");
    }

    static Path gameDir() {
        String os = System.getProperty("os.name").toLowerCase(), home = System.getProperty("user.home");
        if (os.contains("win")) return Path.of(System.getenv("APPDATA"), ".minecraft");
        return os.contains("mac") ? Path.of(home, "Library/Application Support/minecraft") : Path.of(home, ".minecraft");
    }

    static void compile(List<Path> sources, Path out, String cp) throws Exception {
        List<String> args = new ArrayList<>(List.of("-d", out.toString(), "-cp", cp, "-proc:none", "--release", "25"));
        for (Path src : sources) try (Stream<Path> files = Files.walk(src)) {
            files.filter(f -> f.toString().endsWith(".java") && !AGENT.contains(f.getFileName().toString())).map(Path::toString).forEach(args::add);
        }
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
