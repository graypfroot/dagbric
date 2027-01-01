import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class Remap {
    private static final int ASM = Opcodes.ASM9;
    private final Map<String, String> readable = new HashMap<>();
    private final Map<String, String> official = new HashMap<>();
    private final Map<String, String> members = new HashMap<>();
    private final Map<String, String> back = new HashMap<>();
    private final Map<String, String> fabric = new HashMap<>();
    private final Map<String, List<String>> parents = new HashMap<>();
    private final Map<String, Set<String>> methods = new HashMap<>();

    public Remap(Path names, Path intermediary) throws IOException {
        List<String> lines = Files.readAllLines(names);
        for (String line : lines) {
            if (line.startsWith("#") || line.startsWith(" ")) continue;
            int arrow = line.indexOf(" -> ");
            String name = line.substring(0, arrow).replace('.', '/'), short_ = line.substring(arrow + 4, line.length() - 1).replace('.', '/');
            official.put(name, short_);
            readable.put(short_, name);
        }
        String owner = null;
        for (String line : lines) {
            if (line.startsWith("#")) continue;
            int arrow = line.indexOf(" -> ");
            if (!line.startsWith(" ")) {
                owner = line.substring(0, arrow).replace('.', '/');
                continue;
            }
            String left = line.strip().split(" -> ")[0], short_ = line.substring(arrow + 4);
            left = left.substring(left.lastIndexOf(':') + 1);
            String type = left.substring(0, left.indexOf(' ')), name = left.substring(left.indexOf(' ') + 1), desc;
            if (name.endsWith(")")) {
                StringBuilder args = new StringBuilder("(");
                String inside = name.substring(name.indexOf('(') + 1, name.length() - 1);
                if (!inside.isEmpty()) for (String arg : inside.split(",")) args.append(desc(arg));
                desc = args.append(')').append(desc(type)).toString();
                name = name.substring(0, name.indexOf('('));
                methods.computeIfAbsent(owner, o -> new HashSet<>()).add(name + desc);
            } else desc = desc(type);
            members.put(owner + " " + name + " " + desc, short_);
            back.put(official.get(owner) + " " + short_ + " " + map(desc, official), name);
        }
        try (ZipFile zip = new ZipFile(intermediary.toFile()); InputStream in = zip.getInputStream(zip.getEntry("mappings/mappings.tiny"))) {
            for (String line : new String(in.readAllBytes(), "UTF-8").split("\n")) {
                String[] part = line.strip().split("\t");
                if (part[0].equals("CLASS")) fabric.put(part[1], part[2]);
                else if (part[0].equals("FIELD") || part[0].equals("METHOD")) fabric.put(part[1] + " " + part[3] + " " + part[2], part[4]);
            }
        }
    }

    private static String desc(String type) {
        if (type.endsWith("[]")) return "[" + desc(type.substring(0, type.length() - 2));
        return switch (type) {
            case "void" -> "V";
            case "boolean" -> "Z";
            case "byte" -> "B";
            case "char" -> "C";
            case "short" -> "S";
            case "int" -> "I";
            case "long" -> "J";
            case "float" -> "F";
            case "double" -> "D";
            default -> "L" + type.replace('.', '/') + ";";
        };
    }

    private static Remapper classes(Map<String, String> classes) {
        return new Remapper(ASM) {
            @Override
            public String map(String name) {
                return classes.getOrDefault(name, name);
            }
        };
    }

    private static String map(String desc, Map<String, String> classes) {
        return desc.startsWith("(") ? classes(classes).mapMethodDesc(desc) : classes(classes).mapDesc(desc);
    }

    private void learn(ClassReader in) {
        List<String> all = new ArrayList<>(List.of(in.getInterfaces()));
        if (in.getSuperName() != null) all.add(0, in.getSuperName());
        parents.put(in.getClassName(), all);
    }

    public void game(Path from, Path to) throws IOException {
        Map<String, List<String>> shorts = new HashMap<>();
        Map<String, byte[]> classes = new HashMap<>();
        try (ZipFile zip = new ZipFile(from.toFile())) {
            for (ZipEntry entry : zip.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                byte[] bytes = zip.getInputStream(entry).readAllBytes();
                ClassReader in = new ClassReader(bytes);
                List<String> all = new ArrayList<>(List.of(in.getInterfaces()));
                all.add(0, in.getSuperName());
                shorts.put(in.getClassName(), all);
                classes.put(in.getClassName(), bytes);
            }
        }
        Remapper names = new Remapper(ASM) {
            private String find(String owner, String name, String desc) {
                String found = back.get(owner + " " + name + " " + desc);
                if (found != null) return found;
                for (String up : shorts.getOrDefault(owner, List.of())) if ((found = find(up, name, desc)) != null) return found;
                return null;
            }

            @Override
            public String map(String name) {
                return readable.getOrDefault(name, name);
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                String found = find(owner, name, desc);
                return found == null ? name : found;
            }

            @Override
            public String mapRecordComponentName(String owner, String name, String desc) {
                return mapFieldName(owner, name, desc);
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                String found = find(owner, name, desc);
                return found == null ? name : found;
            }
        };
        try (OutputStream raw = Files.newOutputStream(to); ZipOutputStream zip = new ZipOutputStream(raw)) {
            for (byte[] bytes : classes.values()) {
                ClassWriter out = new ClassWriter(0);
                new ClassReader(bytes).accept(new ClassRemapper(out, names), 0);
                byte[] made = out.toByteArray();
                zip.putNextEntry(new ZipEntry(new ClassReader(made).getClassName() + ".class"));
                zip.write(made);
            }
        }
    }

    public void mod(Path game, Path classes) throws IOException {
        try (ZipFile zip = new ZipFile(game.toFile())) {
            for (ZipEntry entry : zip.stream().toList()) learn(new ClassReader(zip.getInputStream(entry).readAllBytes()));
        }
        List<Path> files;
        try (Stream<Path> found = Files.walk(classes)) {
            files = found.filter(f -> f.toString().endsWith(".class")).toList();
        }
        Map<Path, String> targets = new HashMap<>();
        for (Path file : files) {
            ClassReader in = new ClassReader(Files.readAllBytes(file));
            learn(in);
            String target = target(in);
            if (target == null) continue;
            targets.put(file, target);
            parents.get(in.getClassName()).add(0, target);
        }
        for (Path file : files) {
            ClassWriter out = new ClassWriter(0);
            String target = targets.get(file);
            ClassVisitor to = new ClassRemapper(out, new Out());
            new ClassReader(Files.readAllBytes(file)).accept(target == null ? to : new Mixins(to, target), 0);
            Files.write(file, out.toByteArray());
        }
    }

    private static String target(ClassReader in) {
        String[] found = new String[1];
        in.accept(new ClassVisitor(ASM) {
            @Override
            public AnnotationVisitor visitAnnotation(String type, boolean visible) {
                if (!type.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return null;
                return new AnnotationVisitor(ASM) {
                    @Override
                    public AnnotationVisitor visitArray(String name) {
                        return new AnnotationVisitor(ASM) {
                            @Override
                            public void visit(String none, Object value) {
                                if (value instanceof Type is) found[0] = is.getInternalName();
                            }
                        };
                    }
                };
            }
        }, ClassReader.SKIP_CODE);
        return found[0];
    }

    private String member(String owner, String name, String desc, String shortDesc) {
        String short_ = members.get(owner + " " + name + " " + desc);
        if (short_ != null) {
            String found = fabric.get(official.get(owner) + " " + short_ + " " + shortDesc);
            if (found != null) return found;
        }
        for (String up : parents.getOrDefault(owner, List.of())) {
            String found = member(up, name, desc, shortDesc);
            if (found != null) return found;
        }
        return null;
    }

    private final class Out extends Remapper {
        Out() {
            super(ASM);
        }

        @Override
        public String map(String name) {
            String short_ = official.get(name);
            return short_ == null ? name : fabric.getOrDefault(short_, short_);
        }

        @Override
        public String mapFieldName(String owner, String name, String desc) {
            String found = member(owner, name, desc, Remap.map(desc, official));
            return found == null ? name : found;
        }

        @Override
        public String mapMethodName(String owner, String name, String desc) {
            if (name.startsWith("<")) return name;
            String found = member(owner, name, desc, Remap.map(desc, official));
            return found == null ? name : found;
        }

        @Override
        public String mapInvokeDynamicMethodName(String name, String desc) {
            String type = Type.getReturnType(desc).getInternalName();
            List<String> look = new ArrayList<>(List.of(type));
            for (int i = 0; i < look.size(); i++) {
                String owner = look.get(i);
                for (String method : methods.getOrDefault(owner, Set.of())) {
                    int at = method.indexOf('(');
                    if (method.substring(0, at).equals(name)) return mapMethodName(owner, name, method.substring(at));
                }
                look.addAll(parents.getOrDefault(owner, List.of()));
            }
            return name;
        }
    }

    private final class Mixins extends ClassVisitor {
        private final String target;
        private final Out names = new Out();

        Mixins(ClassVisitor to, String target) {
            super(ASM, to);
            this.target = target;
        }

        @Override
        public org.objectweb.asm.MethodVisitor visitMethod(int access, String method, String desc, String signature, String[] errors) {
            return new org.objectweb.asm.MethodVisitor(ASM, super.visitMethod(access, method, desc, signature, errors)) {
                @Override
                public AnnotationVisitor visitAnnotation(String type, boolean visible) {
                    AnnotationVisitor to = super.visitAnnotation(type, visible);
                    if (type.endsWith("/gen/Accessor;")) return new Strings(to, value -> field(value, desc), false, true);
                    if (type.endsWith("/gen/Invoker;")) return new Strings(to, value -> names.mapMethodName(target, value, desc), false, true);
                    return (type.contains("/injection/") || type.contains("/mixinextras/injector/")) ? new Strings(to, Mixins.this::text, false, false) : to;
                }
            };
        }

        private String field(String name, String desc) {
            Type[] in = Type.getArgumentTypes(desc);
            return names.mapFieldName(target, name, in.length == 0 ? Type.getReturnType(desc).getDescriptor() : in[0].getDescriptor());
        }

        private String text(String value) {
            if (value.startsWith("L") && value.contains(";")) {
                String owner = value.substring(1, value.indexOf(';')), rest = value.substring(value.indexOf(';') + 1);
                int at = rest.indexOf('('), colon = rest.indexOf(':');
                if (at >= 0) return "L" + names.map(owner) + ";" + names.mapMethodName(owner, rest.substring(0, at), rest.substring(at)) + names.mapMethodDesc(rest.substring(at));
                if (colon >= 0) return "L" + names.map(owner) + ";" + names.mapFieldName(owner, rest.substring(0, colon), rest.substring(colon + 1)) + ":" + names.mapDesc(rest.substring(colon + 1));
            }
            int at = value.indexOf('(');
            String name = at < 0 ? value : value.substring(0, at);
            List<String> found = methods.getOrDefault(target, Set.of()).stream().filter(m -> m.startsWith(name + "(") && (at < 0 || m.equals(value))).toList();
            if (name.startsWith("<") || found.isEmpty()) return at < 0 ? value : name + names.mapMethodDesc(value.substring(at));
            if (found.size() > 1) throw new IllegalStateException(target + " has more than one " + name + ", add the types: " + found);
            String desc = found.get(0).substring(name.length());
            return names.mapMethodName(target, name, desc) + names.mapMethodDesc(desc);
        }
    }

    private static final class Strings extends AnnotationVisitor {
        private final java.util.function.UnaryOperator<String> change;
        private final boolean all;
        private final boolean single;

        Strings(AnnotationVisitor to, java.util.function.UnaryOperator<String> change, boolean all, boolean single) {
            super(ASM, to);
            this.change = change;
            this.all = all;
            this.single = single;
        }

        @Override
        public void visit(String name, Object value) {
            boolean ours = all || "method".equals(name) || "target".equals(name) || single && "value".equals(name);
            super.visit(name, ours && value instanceof String s ? change.apply(s) : value);
        }

        @Override
        public AnnotationVisitor visitArray(String name) {
            return new Strings(super.visitArray(name), change, "method".equals(name), false);
        }

        @Override
        public AnnotationVisitor visitAnnotation(String name, String type) {
            return new Strings(super.visitAnnotation(name, type), change, false, false);
        }
    }
}
