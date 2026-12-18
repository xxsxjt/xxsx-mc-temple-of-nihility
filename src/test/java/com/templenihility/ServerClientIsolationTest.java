package com.templenihility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Verifies dedicated-server classloading safety: non-client packages must never
 * directly reference net.minecraft.client.*, Blaze3D/LWJGL render classes, or
 * client-bound com.templenihility.client.* classes at either source or JVM bytecode level.
 */
class ServerClientIsolationTest {
    private static final Path JAVA_DIR = Path.of("src/main/java/com/templenihility");
    private static final Path MIXINS_JSON = Path.of("src/main/resources/templenihility.mixins.json");
    private static final Pattern IMPORT_CLIENT_REF = Pattern.compile(
        "\\b(?:net\\.minecraft\\.client|com\\.mojang\\.blaze3d|org\\.lwjgl)\\.[A-Za-z0-9_.$]+");
    private static final Pattern MOD_CLIENT_IMPORT = Pattern.compile(
        "import\\s+(?:static\\s+)?(com\\.templenihility\\.client\\.[A-Za-z0-9_.]+)\\s*;");
    private static final Pattern MIXIN_SECTION_PATTERN = Pattern.compile(
        "\"(mixins|client)\"\\s*:\\s*\\[([^\\]]*)\\]", Pattern.DOTALL);
    private static final Pattern QUOTED_STRING = Pattern.compile("\"([^\"]+)\"");

    @Test
    void nonClientPackagesNeverDirectlyReferenceMinecraftClientClasses() throws IOException {
        Set<String> clientOnlyMixins = extractClientOnlyMixins();
        Set<String> clientBoundModClasses = findClientBoundModClientClasses();

        List<String> violations = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(JAVA_DIR)) {
            for (Path file : walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".java")).toList()) {
                String rel = JAVA_DIR.relativize(file).toString().replace('\\', '/');
                if (rel.startsWith("client/")) {
                    continue;
                }
                if (rel.startsWith("mixin/")) {
                    String mixinName = rel.substring("mixin/".length(), rel.length() - ".java".length())
                        .replace('/', '.');
                    if (clientOnlyMixins.contains(mixinName)) {
                        continue;
                    }
                }
                String src = stripCommentsAndStringLiterals(Files.readString(file));
                Matcher mc = IMPORT_CLIENT_REF.matcher(src);
                while (mc.find()) {
                    violations.add(rel + " references client class " + mc.group());
                }
                Matcher modClient = MOD_CLIENT_IMPORT.matcher(src);
                while (modClient.find()) {
                    String imported = modClient.group(1);
                    if (clientBoundModClasses.contains(imported)) {
                        violations.add(rel + " directly imports client-bound class " + imported);
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(),
            "Dedicated server source isolation violations detected:\n" + String.join("\n", violations));
    }

    @Test
    void compiledNonClientBytecodeHasZeroClientClassConstantPoolEntries() throws Exception {
        ClassLoader cl = ServerClientIsolationTest.class.getClassLoader();
        assertNotNull(cl.getResource("com/templenihility/compat/jei/NihilityJeiPlugin.class"),
            "Compiled NihilityJeiPlugin.class must be present for bytecode audit");

        Set<String> clientOnlyMixins = extractClientOnlyMixins();
        Set<String> clientBoundInternalNames = new HashSet<>();
        for (String fqcn : findClientBoundModClientClasses()) {
            clientBoundInternalNames.add(fqcn.replace('.', '/'));
        }

        URL marker = cl.getResource("com/templenihility/TempleNihilityMod.class");
        assertNotNull(marker, "Compiled main classes directory must be on test classpath");
        Path mainPkgDir = Path.of(marker.toURI()).getParent();

        List<String> violations = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(mainPkgDir)) {
            for (Path classFile : walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".class")).toList()) {
                String rel = mainPkgDir.relativize(classFile).toString().replace('\\', '/');
                if (rel.startsWith("client/")) {
                    continue;
                }
                if (rel.startsWith("mixin/")) {
                    String rawName = rel.substring("mixin/".length(), rel.length() - ".class".length())
                        .replace('/', '.');
                    int dollar = rawName.indexOf('$');
                    String outerName = dollar >= 0 ? rawName.substring(0, dollar) : rawName;
                    if (clientOnlyMixins.contains(outerName)) {
                        continue;
                    }
                }
                ConstantPoolInfo cp = parseConstantPool(Files.readAllBytes(classFile));
                for (String classRef : cp.classRefs()) {
                    if (isForbiddenClientInternalName(classRef, clientBoundInternalNames)) {
                        violations.add(rel + " has CONSTANT_Class -> " + classRef);
                    }
                }
                for (String utf8 : cp.utf8Entries()) {
                    if (utf8.contains("net/minecraft/client/")
                        || utf8.contains("com/mojang/blaze3d/")
                        || utf8.contains("org/lwjgl/")) {
                        violations.add(rel + " has client descriptor/utf8 -> " + utf8);
                    }
                    for (String bound : clientBoundInternalNames) {
                        if (utf8.contains(bound)) {
                            violations.add(rel + " references client-bound internal class -> " + bound);
                        }
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(),
            "Dedicated server bytecode isolation violations detected:\n" + String.join("\n", violations));
    }

    private static boolean isForbiddenClientInternalName(String internalName, Set<String> clientBoundInternalNames) {
        if (internalName.startsWith("net/minecraft/client/")
            || internalName.startsWith("com/mojang/blaze3d/")
            || internalName.startsWith("org/lwjgl/")) {
            return true;
        }
        for (String bound : clientBoundInternalNames) {
            if (internalName.equals(bound) || internalName.startsWith(bound + "$")) {
                return true;
            }
        }
        return false;
    }

    private record ConstantPoolInfo(List<String> classRefs, List<String> utf8Entries) {
    }

    private static ConstantPoolInfo parseConstantPool(byte[] classBytes) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(classBytes))) {
            int magic = in.readInt();
            assertEquals(0xCAFEBABE, magic, "Invalid class file magic");
            in.readUnsignedShort(); // minor
            in.readUnsignedShort(); // major
            int cpCount = in.readUnsignedShort();

            Map<Integer, String> utf8Map = new HashMap<>();
            List<Integer> classNameIndices = new ArrayList<>();
            for (int i = 1; i < cpCount; i++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case 1 -> { // CONSTANT_Utf8
                        int len = in.readUnsignedShort();
                        byte[] buf = in.readNBytes(len);
                        utf8Map.put(i, new String(buf, StandardCharsets.UTF_8));
                    }
                    case 3, 4 -> in.readInt(); // Integer, Float
                    case 5, 6 -> { // Long, Double (occupy 2 constant pool slots)
                        in.readLong();
                        i++;
                    }
                    case 7 -> classNameIndices.add(in.readUnsignedShort()); // Class
                    case 8, 16, 19, 20 -> in.readUnsignedShort(); // String, MethodType, Module, Package
                    case 9, 10, 11, 12, 17, 18 -> { // Fieldref, Methodref, InterfaceMethodref, NameAndType, Dynamic, InvokeDynamic
                        in.readUnsignedShort();
                        in.readUnsignedShort();
                    }
                    case 15 -> { // MethodHandle
                        in.readUnsignedByte();
                        in.readUnsignedShort();
                    }
                    default -> throw new IllegalStateException("Unsupported constant pool tag: " + tag);
                }
            }
            List<String> classRefs = new ArrayList<>(classNameIndices.size());
            for (int idx : classNameIndices) {
                String name = utf8Map.get(idx);
                if (name != null) {
                    classRefs.add(name);
                }
            }
            return new ConstantPoolInfo(classRefs, new ArrayList<>(utf8Map.values()));
        }
    }

    private static Set<String> findClientBoundModClientClasses() throws IOException {
        Set<String> bound = new HashSet<>();
        Path clientDir = JAVA_DIR.resolve("client");
        try (Stream<Path> walk = Files.walk(clientDir)) {
            for (Path file : walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".java")).toList()) {
                String src = stripCommentsAndStringLiterals(Files.readString(file));
                if (IMPORT_CLIENT_REF.matcher(src).find()) {
                    String rel = JAVA_DIR.relativize(file).toString().replace('\\', '/');
                    String fqcn = "com.templenihility."
                        + rel.substring(0, rel.length() - ".java".length()).replace('/', '.');
                    bound.add(fqcn);
                }
            }
        }
        return bound;
    }

    private static Set<String> extractClientOnlyMixins() throws IOException {
        String raw = Files.readString(MIXINS_JSON);
        Set<String> common = new HashSet<>();
        Set<String> client = new HashSet<>();
        Matcher section = MIXIN_SECTION_PATTERN.matcher(raw);
        while (section.find()) {
            String key = section.group(1);
            Matcher q = QUOTED_STRING.matcher(section.group(2));
            while (q.find()) {
                if ("mixins".equals(key)) {
                    common.add(q.group(1));
                } else if ("client".equals(key)) {
                    client.add(q.group(1));
                }
            }
        }
        client.removeAll(common);
        return client;
    }

    private static String stripCommentsAndStringLiterals(String source) {
        String noBlockComments = source.replaceAll("/\\*[\\s\\S]*?\\*/", " ");
        String noLineComments = noBlockComments.replaceAll("//[^\\r\\n]*", "");
        return noLineComments.replaceAll("\"(?:\\\\.|[^\"\\\\])*\"", "\"\"");
    }
}
