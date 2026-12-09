package dev.deutschquest.perf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

class MixinOverlapTest {
    @TempDir
    Path dir;

    /** A mod jar with one mixin class that has one annotated method. {@code at} is the At target of a Redirect (or null). */
    private Path jar(String mod, String kind, String method, String at, String refName) throws IOException {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, mod + "/mixin/M", null, "java/lang/Object", null);
        AnnotationVisitor mx = cw.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        AnnotationVisitor vals = mx.visitArray("value");
        vals.visit(null, Type.getObjectType("net/minecraft/Target"));
        vals.visitEnd();
        mx.visitEnd();
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PRIVATE, kind.equals("Overwrite") ? "tick" : "hook", "()V", null, null);
        String desc = kind.equals("Overwrite") ? "Lorg/spongepowered/asm/mixin/Overwrite;"
                : "Lorg/spongepowered/asm/mixin/injection/" + kind + ";";
        AnnotationVisitor an = mv.visitAnnotation(desc, true);
        if (!kind.equals("Overwrite")) {
            AnnotationVisitor ms = an.visitArray("method");
            ms.visit(null, method);
            ms.visitEnd();
            if (at != null) {
                AnnotationVisitor ats = an.visitAnnotation("at", "Lorg/spongepowered/asm/mixin/injection/At;");
                ats.visit("value", "INVOKE");
                ats.visit("target", at);
                ats.visitEnd();
            }
        }
        an.visitEnd();
        mv.visitEnd();
        cw.visitEnd();

        Path jar = dir.resolve(mod + ".jar");
        Manifest mf = new Manifest();
        mf.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        mf.getMainAttributes().putValue("MixinConfigs", mod + ".mixins.json");
        try (OutputStream o = Files.newOutputStream(jar); JarOutputStream j = new JarOutputStream(o, mf)) {
            j.putNextEntry(new JarEntry(mod + ".mixins.json"));
            j.write(("{\"package\":\"" + mod + ".mixin\",\"refmap\":\"" + mod + ".refmap.json\",\"mixins\":[\"M\"]}").getBytes(StandardCharsets.UTF_8));
            j.putNextEntry(new JarEntry(mod + ".refmap.json"));
            String mapped = refName == null ? "" : "\"" + mod + "/mixin/M\":{\"" + method + "\":\"" + refName + "\"}";
            j.write(("{\"mappings\":{" + mapped + "}}").getBytes(StandardCharsets.UTF_8));
            j.putNextEntry(new JarEntry(mod + "/mixin/M.class"));
            j.write(cw.toByteArray());
        }
        return jar;
    }

    @Test
    void overwriteAndInjectIsHigh() throws IOException {
        Map<String, Path> mods = new LinkedHashMap<>();
        mods.put("a", jar("a", "Overwrite", null, null, null));
        mods.put("b", jar("b", "Inject", "tick", null, null));
        List<MixinOverlap.Finding> f = MixinOverlap.scan(mods);
        assertEquals(1, f.size());
        assertEquals(MixinOverlap.HIGH, f.get(0).severity());
        assertEquals(Set.of("a", "b"), f.get(0).mods());
    }

    @Test
    void sameRedirectIsMediumAndRefmapNamesAreUnified() throws IOException {
        Map<String, Path> mods = new LinkedHashMap<>();
        // one mod uses the named method, the other the production (searge) name; the refmap makes them equal
        mods.put("a", jar("a", "Redirect", "m_1234_", "Lnet/minecraft/Foo;bar()V", null));
        mods.put("b", jar("b", "Redirect", "tickNamed", "Lnet/minecraft/Foo;bar()V", "m_1234_"));
        List<MixinOverlap.Finding> f = MixinOverlap.scan(mods);
        assertEquals(1, f.size());
        assertEquals(MixinOverlap.MEDIUM, f.get(0).severity());
    }

    @Test
    void redirectsOfDifferentCallsAndPlainInjectsAreOnlyShared() throws IOException {
        Map<String, Path> mods = new LinkedHashMap<>();
        mods.put("a", jar("a", "Redirect", "tick", "Lnet/minecraft/Foo;one()V", null));
        mods.put("b", jar("b", "Redirect", "tick", "Lnet/minecraft/Foo;two()V", null));
        List<MixinOverlap.Finding> f = MixinOverlap.scan(mods);
        assertEquals(1, f.size());
        assertEquals(MixinOverlap.LOW, f.get(0).severity());
        assertTrue(MixinOverlap.report(f, Set.of()).contains("a + b: 1"));
    }

    @Test
    void aPluginThatSwitchesAMixinOffRemovesTheFinding() throws IOException {
        Map<String, Path> mods = new LinkedHashMap<>();
        mods.put("a", jar("a", "Overwrite", null, null, null));
        mods.put("b", jar("b", "Inject", "tick", null, null));
        // b's plug-in sees mod a and does not apply its mixin
        MixinOverlap.Gate gate = (config, target, mixin) -> !config.equals("b.mixins.json");
        assertEquals(0, MixinOverlap.scan(mods, gate, "common").size());
        assertEquals(1, MixinOverlap.scan(mods, MixinOverlap.NO_GATE, "common").size());
    }

    @Test
    void gateReceivesDottedNames() throws IOException {
        Map<String, Path> mods = new LinkedHashMap<>();
        mods.put("a", jar("a", "Overwrite", null, null, null));
        List<String> seen = new java.util.ArrayList<>();
        MixinOverlap.scan(mods, (config, target, mixin) -> {
            seen.add(config + "|" + target + "|" + mixin);
            return true;
        }, "common");
        assertEquals(List.of("a.mixins.json|net.minecraft.Target|a.mixin.M"), seen);
    }

    /** A mod jar whose mixin class has one plain (not annotated) method: it is merged into the target under its own name. */
    private Path mergeJar(String mod, String methodName, String descriptor) throws IOException {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, mod + "/mixin/M", null, "java/lang/Object", null);
        AnnotationVisitor mx = cw.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        AnnotationVisitor vals = mx.visitArray("value");
        vals.visit(null, Type.getObjectType("net/minecraft/Target"));
        vals.visitEnd();
        mx.visitEnd();
        cw.visitMethod(Opcodes.ACC_PUBLIC, methodName, descriptor, null, null).visitEnd();
        cw.visitEnd();
        Path jar = dir.resolve(mod + ".jar");
        Manifest mf = new Manifest();
        mf.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        mf.getMainAttributes().putValue("MixinConfigs", mod + ".mixins.json");
        try (OutputStream o = Files.newOutputStream(jar); JarOutputStream j = new JarOutputStream(o, mf)) {
            j.putNextEntry(new JarEntry(mod + ".mixins.json"));
            j.write(("{\"package\":\"" + mod + ".mixin\",\"mixins\":[\"M\"]}").getBytes(StandardCharsets.UTF_8));
            j.putNextEntry(new JarEntry(mod + "/mixin/M.class"));
            j.write(cw.toByteArray());
        }
        return jar;
    }

    @Test
    void theSameMethodMergedByTwoModsIsHighButOverloadsAreNot() throws IOException {
        Map<String, Path> same = new LinkedHashMap<>();
        same.put("a", mergeJar("a", "removeIf", "(Ljava/util/function/Predicate;)Z"));
        same.put("b", mergeJar("b", "removeIf", "(Ljava/util/function/Predicate;)Z"));
        List<MixinOverlap.Finding> f = MixinOverlap.scan(same);
        assertEquals(1, f.size());
        assertEquals(MixinOverlap.HIGH, f.get(0).severity());
        assertTrue(f.get(0).what().contains("added by two mods"));

        Map<String, Path> overload = new LinkedHashMap<>();
        overload.put("a", mergeJar("a", "removeIf", "(Ljava/util/function/Predicate;)Z"));
        overload.put("b", mergeJar("b", "removeIf", "(I)Z"));
        assertEquals(0, MixinOverlap.scan(overload).size(), "same name with another descriptor is another method");
    }

    @Test
    void methodNamesLoseOwnersAndDescriptors() {
        assertEquals("tick", MixinOverlap.methodName("Lnet/x/Foo;tick(I)V"));
        assertEquals("tick", MixinOverlap.methodName("tick(I)V"));
        assertEquals("tick", MixinOverlap.methodName("tick"));
    }

    /** Not a test of the code: prints the real report when jars are given with -Ddq.jars=DIR (used while developing, skipped otherwise). */
    @Test
    void realJars() throws IOException {
        String d = System.getProperty("dq.jars", System.getenv("DQ_JARS"));
        if (d == null) {
            return;
        }
        Map<String, Path> mods = new LinkedHashMap<>();
        try (var s = Files.list(Path.of(d))) {
            s.filter(p -> p.toString().endsWith(".jar")).sorted().forEach(p -> mods.put(p.getFileName().toString().replaceAll("[-_ +(].*", ""), p));
        }
        Files.writeString(Path.of("/tmp/mixin_overlap_report.txt"), MixinOverlap.report(MixinOverlap.scan(mods), Set.of()));
    }
}
