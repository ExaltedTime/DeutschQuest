package dev.deutschquest.perf;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Finds places where two mods change the same method of the game in a way that cannot both be applied. The jars are only read (their mixin configs, the
 * mixin classes' annotations and the refmaps), nothing is loaded or run, so it is safe to call at any time and works on jars that are not installed.
 *
 * <p>Which findings matter:
 * <ul>
 *   <li><b>overwrite</b>: a method replaced outright by one mod and changed in any way by another. The game's mixin library refuses the second one or the
 *       first one's replacement silently drops the other's change.</li>
 *   <li><b>redirect</b>: the same call inside the same method redirected by two mods, or a constant changed by two mods ({@code ModifyConstant}); only one
 *       can win, the other is skipped (or the start fails, depending on the mod's settings).</li>
 *   <li><b>shared</b>: several mods inject into the same method. This normally works (each adds its own code) and is only counted, for the report.</li>
 * </ul>
 * Limits, stated in the report too: the scan cannot see the configuration plugins that switch a mixin off at start-up (several of these mods do that
 * when they find the mod they overlap with), so a finding is a place to look, not proof of a crash. Method names are compared without descriptors.</p>
 */
public final class MixinOverlap {
    private MixinOverlap() {}

    /** One change a mod makes to one method. */
    public record Site(String mod, String mixin, String kind, String targetClass, String method, String at, int priority, String config, String side) {}

    /** Several mods touching the same method. */
    public record Finding(String severity, String targetClass, String method, String what, List<Site> sites) {
        public Set<String> mods() {
            Set<String> s = new LinkedHashSet<>();
            sites.forEach(x -> s.add(x.mod()));
            return s;
        }
    }

    public static final String HIGH = "overwrite";
    public static final String MEDIUM = "redirect";
    public static final String LOW = "shared";

    private static final Pattern CONFIG_IN_TOML = Pattern.compile("config\\s*=\\s*\"([^\"]+)\"");

    /** Decides whether a mixin is really applied: a mod's own mixin plug-in can switch a change off (it does when it finds the mod it overlaps with). */
    @FunctionalInterface
    public interface Gate {
        boolean applies(String config, String targetClass, String mixinClass);
    }

    /** Everything is applied: a plain scan with no plug-ins consulted. */
    public static final Gate NO_GATE = (config, target, mixin) -> true;

    public static List<Finding> scan(Map<String, Path> mods) {
        return scan(mods, NO_GATE, "common");
    }

    /**
     * Scans the given mods (id to jar) and returns what overlaps, most serious first. {@code gate} drops the mixins a plug-in switches off; {@code side}
     * is "client" or "server" and drops the other side's mixin lists (use "common" to keep everything).
     */
    public static List<Finding> scan(Map<String, Path> mods, Gate gate, String side) {
        List<Site> all = new ArrayList<>();
        for (Map.Entry<String, Path> e : mods.entrySet()) {
            try {
                for (Site s : sitesOf(e.getKey(), e.getValue())) {
                    if ((s.side().equals("common") || side.equals("common") || s.side().equals(side)) && applies(gate, s)) {
                        all.add(s);
                    }
                }
            } catch (Exception | LinkageError ex) {
                // an unreadable jar is skipped: this is a diagnostic, never a reason to fail
            }
        }
        return analyse(all);
    }

    private static boolean applies(Gate gate, Site s) {
        try {
            return gate.applies(s.config(), s.targetClass().replace('/', '.'), s.mixin().replace('/', '.'));
        } catch (RuntimeException | LinkageError ex) {
            return true; // a plug-in that fails to answer is treated as applying: the report may then be too cautious, never too quiet
        }
    }

    static List<Finding> analyse(List<Site> all) {
        // group by target class + method name
        Map<String, List<Site>> byMethod = new LinkedHashMap<>();
        for (Site s : all) {
            byMethod.computeIfAbsent(s.targetClass() + "#" + s.method(), k -> new ArrayList<>()).add(s);
        }
        List<Finding> out = new ArrayList<>();
        for (List<Site> group : byMethod.values()) {
            Set<String> mods = new LinkedHashSet<>();
            group.forEach(s -> mods.add(s.mod()));
            if (mods.size() < 2) {
                continue;
            }
            Site first = group.get(0);
            boolean overwrite = group.stream().anyMatch(s -> s.kind().equals("Overwrite"));
            if (overwrite) {
                out.add(new Finding(HIGH, first.targetClass(), first.method(), "replaced by one mod and changed by another", group));
                continue;
            }
            // the same method (name and descriptor) merged into the class by two mods
            Map<String, List<Site>> merged = new LinkedHashMap<>();
            for (Site s : group) {
                if (s.kind().equals("Merge")) {
                    merged.computeIfAbsent(s.at(), k -> new ArrayList<>()).add(s);
                }
            }
            boolean collided = false;
            for (List<Site> same : merged.values()) {
                if (modsOf(same, s -> true).size() >= 2) {
                    out.add(new Finding(HIGH, first.targetClass(), first.method(), "the same method added by two mods", same));
                    collided = true;
                }
            }
            if (collided) {
                continue;
            }
            // the same call or constant changed by two mods
            Map<String, List<Site>> bySite = new LinkedHashMap<>();
            for (Site s : group) {
                if (s.kind().equals("Redirect") || s.kind().equals("ModifyConstant")) {
                    bySite.computeIfAbsent(s.kind() + "|" + s.at(), k -> new ArrayList<>()).add(s);
                }
            }
            boolean flagged = false;
            for (List<Site> same : bySite.values()) {
                if (modsOf(same, s -> true).size() >= 2) {
                    out.add(new Finding(MEDIUM, first.targetClass(), first.method(),
                            same.get(0).kind().equals("Redirect") ? "the same call redirected by two mods" : "a constant changed by two mods", same));
                    flagged = true;
                }
            }
            if (!flagged) {
                List<Site> code = group.stream().filter(x -> !x.kind().equals("Merge")).toList();
                if (modsOf(code, x -> true).size() >= 2) {
                    out.add(new Finding(LOW, first.targetClass(), first.method(), "several mods add code here", code));
                }
            }
        }
        out.sort(Comparator.comparingInt((Finding f) -> rank(f.severity())).thenComparing(Finding::targetClass).thenComparing(Finding::method));
        return out;
    }

    private static Set<String> modsOf(List<Site> sites, java.util.function.Predicate<Site> keep) {
        Set<String> m = new LinkedHashSet<>();
        for (Site s : sites) {
            if (keep.test(s)) {
                m.add(s.mod());
            }
        }
        return m;
    }

    private static int rank(String severity) {
        return severity.equals(HIGH) ? 0 : severity.equals(MEDIUM) ? 1 : 2;
    }

    // ------------------------------------------------------------------ reading one jar

    static List<Site> sitesOf(String mod, Path jar) throws IOException {
        List<Site> out = new ArrayList<>();
        try (JarFile jf = new JarFile(jar.toFile())) {
            for (String config : configsOf(jf)) {
                ZipEntry ce = jf.getEntry(config);
                if (ce == null) {
                    continue;
                }
                JsonObject cfg;
                try (InputStream in = jf.getInputStream(ce)) {
                    cfg = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                } catch (RuntimeException ex) {
                    continue;
                }
                String pkg = cfg.has("package") ? cfg.get("package").getAsString() : "";
                int configPriority = cfg.has("priority") ? cfg.get("priority").getAsInt() : 1000;
                Map<String, Map<String, String>> refmap = refmapOf(jf, cfg);
                for (String list : new String[] {"mixins", "client", "server"}) {
                    String side = list.equals("mixins") ? "common" : list;
                    if (!cfg.has(list) || !cfg.get(list).isJsonArray()) {
                        continue;
                    }
                    for (JsonElement el : cfg.getAsJsonArray(list)) {
                        String internal = (pkg.isEmpty() ? "" : pkg.replace('.', '/') + "/") + el.getAsString().replace('.', '/');
                        ZipEntry ze = jf.getEntry(internal + ".class");
                        if (ze == null) {
                            continue;
                        }
                        try (InputStream in = jf.getInputStream(ze)) {
                            readMixin(mod, internal, in.readAllBytes(), configPriority, refmap.getOrDefault(internal, Map.of()), config, side, out);
                        }
                    }
                }
            }
        }
        return out;
    }

    /** The mixin configs a jar declares: the manifest attribute (Forge's way) plus any named in mods.toml. */
    static Set<String> configsOf(JarFile jf) throws IOException {
        Set<String> names = new LinkedHashSet<>();
        Manifest mf = jf.getManifest();
        if (mf != null) {
            String v = mf.getMainAttributes().getValue("MixinConfigs");
            if (v != null) {
                for (String s : v.split(",")) {
                    if (!s.isBlank()) {
                        names.add(s.trim());
                    }
                }
            }
        }
        ZipEntry toml = jf.getEntry("META-INF/mods.toml");
        if (toml != null) {
            try (InputStream in = jf.getInputStream(toml)) {
                Matcher m = CONFIG_IN_TOML.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                while (m.find()) {
                    if (m.group(1).endsWith(".json")) {
                        names.add(m.group(1));
                    }
                }
            }
        }
        return names;
    }

    private static Map<String, Map<String, String>> refmapOf(JarFile jf, JsonObject cfg) {
        Map<String, Map<String, String>> out = new HashMap<>();
        if (!cfg.has("refmap")) {
            return out;
        }
        ZipEntry re = jf.getEntry(cfg.get("refmap").getAsString());
        if (re == null) {
            return out;
        }
        try (InputStream in = jf.getInputStream(re)) {
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            collect(root.has("mappings") ? root.getAsJsonObject("mappings") : null, out);
            // production names are the searge ones: they win over the named ones
            if (root.has("data") && root.getAsJsonObject("data").has("searge")) {
                collect(root.getAsJsonObject("data").getAsJsonObject("searge"), out);
            }
        } catch (Exception ex) {
            // no refmap: raw names are compared
        }
        return out;
    }

    private static void collect(JsonObject mappings, Map<String, Map<String, String>> out) {
        if (mappings == null) {
            return;
        }
        for (Map.Entry<String, JsonElement> e : mappings.entrySet()) {
            if (!e.getValue().isJsonObject()) {
                continue;
            }
            Map<String, String> m = out.computeIfAbsent(e.getKey(), k -> new HashMap<>());
            for (Map.Entry<String, JsonElement> x : e.getValue().getAsJsonObject().entrySet()) {
                m.put(x.getKey(), x.getValue().getAsString());
            }
        }
    }

    // ------------------------------------------------------------------ reading one mixin class

    private static void readMixin(String mod, String internal, byte[] bytes, int configPriority, Map<String, String> refmap, String config, String side, List<Site> out) {
        List<String> targets = new ArrayList<>();
        int[] priority = {configPriority};
        List<Object[]> methods = new ArrayList<>(); // {kind, name, List<String> methodStrings, List<String> atTargets}
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                if (!desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) {
                    return null;
                }
                return new AnnotationVisitor(Opcodes.ASM9) {
                    @Override
                    public void visit(String name, Object value) {
                        if (name.equals("priority") && value instanceof Integer i) {
                            priority[0] = i;
                        }
                    }

                    @Override
                    public AnnotationVisitor visitArray(String name) {
                        if (!name.equals("value") && !name.equals("targets")) {
                            return null;
                        }
                        return new AnnotationVisitor(Opcodes.ASM9) {
                            @Override
                            public void visit(String n, Object value) {
                                if (value instanceof Type t) {
                                    targets.add(t.getInternalName());
                                } else if (value instanceof String s) {
                                    targets.add(s.replace('.', '/'));
                                }
                            }
                        };
                    }
                };
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                boolean[] annotated = {false};
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitEnd() {
                        // a method with no mixin annotation is merged into the target under its own name; if another mod merged the same name there first,
                        // the game logs "Method overwrite conflict" and skips this one
                        if (!annotated[0] && !name.startsWith("<") && !name.startsWith("lambda$") && (access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_BRIDGE)) == 0) {
                            methods.add(new Object[] {"Merge", name, new ArrayList<>(List.of(name)), new ArrayList<>(List.of(descriptor))});
                        }
                    }

                    @Override
                    public AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                        if (desc.startsWith("Lorg/spongepowered/asm/mixin/") || desc.startsWith("Lcom/llamalad7/mixinextras/")) {
                            annotated[0] = true;
                        }
                        String kind = kindOf(desc);
                        if (kind == null) {
                            return null;
                        }
                        List<String> ms = new ArrayList<>();
                        List<String> ats = new ArrayList<>();
                        Object[] row = {kind, name, ms, ats};
                        methods.add(row);
                        if (kind.equals("Overwrite")) {
                            ms.add(name);
                            ats.add(descriptor);
                        }
                        return collector(ms, ats);
                    }
                };
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        if (targets.isEmpty()) {
            return;
        }
        for (String target : targets) {
            for (Object[] row : methods) {
                String kind = (String) row[0];
                @SuppressWarnings("unchecked")
                List<String> ms = (List<String>) row[2];
                @SuppressWarnings("unchecked")
                List<String> ats = (List<String>) row[3];
                if (ms.isEmpty()) {
                    continue;
                }
                boolean byDescriptor = kind.equals("Merge") || kind.equals("Overwrite");
                String at = ats.isEmpty() ? "" : String.join(",", ats.stream().map(a -> byDescriptor ? a : refmap.getOrDefault(a, a)).sorted().toList());
                for (String m : ms) {
                    out.add(new Site(mod, internal, kind, target, methodName(refmap.getOrDefault(m, m)), at, priority[0], config, side));
                }
            }
        }
    }

    private static String kindOf(String desc) {
        if (desc.equals("Lorg/spongepowered/asm/mixin/Overwrite;")) {
            return "Overwrite";
        }
        if (desc.startsWith("Lorg/spongepowered/asm/mixin/injection/")) {
            String n = desc.substring(desc.lastIndexOf('/') + 1, desc.length() - 1);
            return n.equals("At") || n.equals("Coerce") || n.equals("Constant") || n.equals("Slice") ? null : n;
        }
        if (desc.startsWith("Lcom/llamalad7/mixinextras/injector/")) {
            return desc.substring(desc.lastIndexOf('/') + 1, desc.length() - 1);
        }
        return null;
    }

    /** Reads {@code method = {...}} and the {@code target} strings of the {@code at} annotations (both may be nested in arrays). */
    private static AnnotationVisitor collector(List<String> methods, List<String> ats) {
        return new AnnotationVisitor(Opcodes.ASM9) {
            @Override
            public AnnotationVisitor visitArray(String name) {
                return name.equals("method") ? new AnnotationVisitor(Opcodes.ASM9) {
                    @Override
                    public void visit(String n, Object value) {
                        if (value instanceof String s) {
                            methods.add(s);
                        }
                    }
                } : name.equals("at") ? atVisitor(ats) : null;
            }

            @Override
            public AnnotationVisitor visitAnnotation(String name, String desc) {
                return name.equals("at") ? atVisitor(ats) : null;
            }
        };
    }

    private static AnnotationVisitor atVisitor(List<String> ats) {
        return new AnnotationVisitor(Opcodes.ASM9) {
            @Override
            public AnnotationVisitor visitAnnotation(String name, String desc) {
                return this;
            }

            @Override
            public void visit(String name, Object value) {
                if (name != null && name.equals("target") && value instanceof String s) {
                    ats.add(s);
                }
            }
        };
    }

    /** The mixin class without the long package in front of it: the part after "mixin/" when there is one. */
    static String shortName(String internal) {
        int i = internal.lastIndexOf("/mixin/");
        return (i >= 0 ? internal.substring(i + 7) : internal).replace('/', '.');
    }

    /** "Lnet/x/Foo;tick(I)V" and "tick(I)V" and "tick" all become "tick". */
    static String methodName(String s) {
        int semi = s.indexOf(';');
        if (s.startsWith("L") && semi > 0) {
            s = s.substring(semi + 1);
        }
        int paren = s.indexOf('(');
        return paren >= 0 ? s.substring(0, paren) : s;
    }

    // ------------------------------------------------------------------ report

    /** The report as text: the serious findings in full, the shared ones as a count per pair of mods. */
    public static String report(List<Finding> findings, Set<String> focus) {
        StringBuilder sb = new StringBuilder();
        long high = findings.stream().filter(f -> f.severity().equals(HIGH)).count();
        long mid = findings.stream().filter(f -> f.severity().equals(MEDIUM)).count();
        long low = findings.stream().filter(f -> f.severity().equals(LOW)).count();
        sb.append("Mixin overlap scan: ").append(high).append(" replaced-and-changed, ").append(mid).append(" same call or constant changed twice, ")
                .append(low).append(" shared methods.\n");
        sb.append("(A finding is a place to look, not proof of a crash: mixin plug-ins can switch a change off when they see the other mod.)\n\n");
        for (Finding f : findings) {
            if (f.severity().equals(LOW)) {
                continue;
            }
            sb.append('[').append(f.severity()).append("] ").append(f.targetClass().replace('/', '.')).append('#').append(f.method()).append(" - ").append(f.what()).append('\n');
            for (Site s : f.sites()) {
                sb.append("    ").append(s.mod()).append(": ").append(s.kind()).append(" in ").append(shortName(s.mixin())).append(" (priority ").append(s.priority()).append(')');
                if (!s.at().isEmpty()) {
                    sb.append(" at ").append(s.at());
                }
                sb.append('\n');
            }
        }
        Map<String, Integer> pairs = new TreeMap<>();
        for (Finding f : findings) {
            if (!f.severity().equals(LOW)) {
                continue;
            }
            List<String> mods = new ArrayList<>(f.mods());
            for (int i = 0; i < mods.size(); i++) {
                for (int j = i + 1; j < mods.size(); j++) {
                    String a = mods.get(i).compareTo(mods.get(j)) < 0 ? mods.get(i) : mods.get(j);
                    String b = a.equals(mods.get(i)) ? mods.get(j) : mods.get(i);
                    if (focus.isEmpty() || focus.contains(a) || focus.contains(b)) {
                        pairs.merge(a + " + " + b, 1, Integer::sum);
                    }
                }
            }
        }
        if (!pairs.isEmpty()) {
            sb.append("\nMods that add code to the same methods (normally harmless):\n");
            pairs.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).forEach(e -> sb.append("    ").append(e.getKey()).append(": ").append(e.getValue()).append('\n'));
        }
        return sb.toString();
    }
}
