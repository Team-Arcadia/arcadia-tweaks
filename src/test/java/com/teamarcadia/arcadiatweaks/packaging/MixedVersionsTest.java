package com.teamarcadia.arcadiatweaks.packaging;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A server must accept players whose ArcadiaTweaks is older, newer or absent. NeoForge refuses a client for
 * three reasons: a network payload, a synchronized registry entry, or a config sent by the server. The
 * released jar uses none of them.
 *
 * @author vyrriox
 */
final class MixedVersionsTest {

    private static final List<String> FORBIDDEN_TYPES = List.of(
            "net/neoforged/neoforge/network/",
            "net/minecraft/network/protocol/common/custom/",
            "net/neoforged/neoforge/registries/DeferredRegister",
            "net/neoforged/neoforge/registries/RegisterEvent",
            "net/neoforged/neoforge/registries/NewRegistryEvent",
            "net/neoforged/neoforge/registries/DataPackRegistryEvent");

    @Test
    void releasedJarNeverMakesTheClientVersionMatter() throws IOException {
        final Path jarPath = Path.of(System.getProperty("arcadia.patchJarDir", "build/libs"),
                System.getProperty("arcadia.modId", "arcadiatweaks") + "-" + System.getProperty("arcadia.modVersion") + "-all.jar");
        final List<String> problems = new ArrayList<>();
        int classes = 0;
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            for (Enumeration<JarEntry> entries = jar.entries(); entries.hasMoreElements();) {
                final JarEntry entry = entries.nextElement();
                if (!entry.getName().endsWith(".class")) continue;
                classes++;
                final byte[] bytes = jar.getInputStream(entry).readAllBytes();
                final String constants = new String(bytes, StandardCharsets.ISO_8859_1);
                for (String type : FORBIDDEN_TYPES) {
                    if (constants.contains(type)) problems.add(entry.getName() + " uses " + type);
                }
                if (usesServerConfig(bytes)) problems.add(entry.getName() + " registers a config synchronized by the server");
            }
        }
        assertTrue(classes > 50, "the jar was read: " + classes + " classes");
        assertEquals(List.of(), problems);
    }

    private static boolean usesServerConfig(byte[] bytes) {
        final ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return node.methods.stream()
                .flatMap(method -> StreamSupport.stream(method.instructions.spliterator(), false))
                .anyMatch(instruction -> instruction instanceof FieldInsnNode field
                        && field.owner.equals("net/neoforged/fml/config/ModConfig$Type") && field.name.equals("SERVER"));
    }
}
