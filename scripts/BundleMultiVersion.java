import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

/**
 * Combines compiled single-version Fabric JARs into range bundles
 * (1.21-1.21.11 for Java 21, and 26.1-26.4 for Java 25) by relocating each
 * distinct era into net/vibrantblocks/<era>/ using ASM ClassRemapper.
 */
public final class BundleMultiVersion {
    private static final String OLD_PREFIX = "net/vibrantblocks/";

    public static void main(String[] args) throws Exception {
        if (args.length < 7) {
            throw new IllegalArgumentException(
                    "Usage: BundleMultiVersion <outJar> <versionLabel> <mcRange> <javaDep> <bootstrapClassesDir> <assetsSourceJar> <era=jar>...");
        }
        Path outJar = Path.of(args[0]);
        String versionLabel = args[1];
        String mcRange = args[2];
        String javaDep = args[3];
        Path bootstrapDir = Path.of(args[4]);
        Path assetsJar = Path.of(args[5]);

        Map<String, Path> eras = new LinkedHashMap<>();
        for (int i = 6; i < args.length; i++) {
            int eq = args[i].indexOf('=');
            if (eq <= 0) {
                throw new IllegalArgumentException("Expected era=jar, got: " + args[i]);
            }
            eras.put(args[i].substring(0, eq), Path.of(args[i].substring(eq + 1)));
        }

        Files.createDirectories(outJar.getParent());
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(outJar))) {
            writeText(out, "META-INF/MANIFEST.MF", "Manifest-Version: 1.0\r\n\r\n");

            writeText(out, "fabric.mod.json", buildFabricModJson(versionLabel, mcRange, javaDep));
            writeText(out, "vibrantblocks.mixins.json", buildMixinsJson(javaDep));

            copyAssetsFrom(out, assetsJar);
            copyBootstrapClasses(out, bootstrapDir);

            for (Map.Entry<String, Path> entry : eras.entrySet()) {
                String era = entry.getKey();
                String newPrefix = OLD_PREFIX + era + "/";
                copyRelocatedEra(out, entry.getValue(), newPrefix);
            }
        }
        System.out.println("Bundled " + outJar + " (" + Files.size(outJar) + " bytes, " + eras.size() + " eras)");
    }

    private static void copyAssetsFrom(JarOutputStream out, Path assetsJar) throws IOException {
        try (JarFile jar = new JarFile(assetsJar.toFile())) {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory() || !name.startsWith("assets/")) {
                    continue;
                }
                try (InputStream in = jar.getInputStream(entry)) {
                    writeBytes(out, name, in.readAllBytes());
                }
            }
        }
    }

    private static void copyBootstrapClasses(JarOutputStream out, Path bootstrapDir) throws IOException {
        try (var stream = Files.walk(bootstrapDir)) {
            for (Path p : stream.toList()) {
                if (!Files.isRegularFile(p) || !p.toString().endsWith(".class")) {
                    continue;
                }
                String rel = bootstrapDir.relativize(p).toString().replace('\\', '/');
                writeBytes(out, rel, Files.readAllBytes(p));
            }
        }
    }

    private static void copyRelocatedEra(JarOutputStream out, Path eraJar, String newPrefix) throws IOException {
        Remapper remapper = new Remapper() {
            @Override
            public String map(String internalName) {
                if (internalName != null && internalName.startsWith(OLD_PREFIX)) {
                    return newPrefix + internalName.substring(OLD_PREFIX.length());
                }
                return internalName;
            }
        };

        try (JarFile jar = new JarFile(eraJar.toFile())) {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory() || !name.startsWith(OLD_PREFIX) || !name.endsWith(".class")) {
                    continue;
                }
                if (name.endsWith("/VibrantBlocksMixinPlugin.class")) {
                    continue;
                }
                byte[] original;
                try (InputStream in = jar.getInputStream(entry)) {
                    original = in.readAllBytes();
                }
                ClassReader reader = new ClassReader(original);
                ClassWriter writer = new ClassWriter(0);
                reader.accept(new ClassRemapper(writer, remapper), 0);
                String targetName = newPrefix + name.substring(OLD_PREFIX.length());
                writeBytes(out, targetName, writer.toByteArray());
            }
        }
    }

    private static String buildFabricModJson(String version, String mcRange, String javaDep) {
        return """
                {
                  "schemaVersion": 1,
                  "id": "vibrantblocks",
                  "version": "%s",
                  "name": "VibrantBlocks",
                  "description": "Change saturation and lightness for individual Minecraft blocks from an in-game menu. No shaders or resource pack reloads needed.",
                  "authors": [
                    "Matzified"
                  ],
                  "license": "MIT",
                  "icon": "assets/vibrantblocks/icon.png",
                  "environment": "client",
                  "entrypoints": {
                    "client": [
                      "net.vibrantblocks.bootstrap.VibrantBlocksEntry"
                    ]
                  },
                  "mixins": [
                    "vibrantblocks.mixins.json"
                  ],
                  "depends": {
                    "fabricloader": ">=0.16.0",
                    "minecraft": "%s",
                    "java": ">=%s",
                    "fabric-api": "*"
                  }
                }
                """.formatted(version, mcRange, javaDep);
    }

    private static String buildMixinsJson(String javaDep) {
        return """
                {
                  "required": true,
                  "minVersion": "0.8",
                  "package": "net.vibrantblocks",
                  "plugin": "net.vibrantblocks.bootstrap.VibrantBlocksBundleMixinPlugin",
                  "compatibilityLevel": "JAVA_%s",
                  "client": [],
                  "injectors": {
                    "defaultRequire": 1
                  }
                }
                """.formatted(javaDep);
    }

    private static void writeText(JarOutputStream out, String name, String content) throws IOException {
        writeBytes(out, name, content.getBytes(StandardCharsets.UTF_8));
    }

    private static void writeBytes(JarOutputStream out, String name, byte[] bytes) throws IOException {
        JarEntry entry = new JarEntry(name);
        entry.setTime(0L);
        out.putNextEntry(entry);
        out.write(bytes);
        out.closeEntry();
    }
}
