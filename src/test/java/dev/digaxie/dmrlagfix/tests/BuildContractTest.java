package dev.digaxie.dmrlagfix.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;

class BuildContractTest {
    private static final String EXPECTED_DMR_SHA256 =
            "B5B2ECB44C07FB3DB7CA5E3857E215E6A603E440D1F8BC2B5090A91133911C35";

    @Test
    void pinsTheExactSupportedDmrJarAndMixinTargets() throws IOException, NoSuchAlgorithmException {
        Path project = Path.of("").toAbsolutePath();
        Path dmrJar = Path.of(System.getProperty("dmrLagFix.dmrJar"));

        byte[] jarBytes = Files.readAllBytes(dmrJar);
        String actualHash = HexFormat.of()
                .withUpperCase()
                .formatHex(MessageDigest.getInstance("SHA-256").digest(jarBytes));
        assertEquals(EXPECTED_DMR_SHA256, actualHash);

        try (JarFile jar = new JarFile(dmrJar.toFile())) {
            var dataPackHandler = jar.getJarEntry("dmr/DragonMounts/types/DataPackHandler.class");
            var lootTableInject = jar.getJarEntry("dmr/DragonMounts/server/events/LootTableInject.class");
            var syncPacket = jar.getJarEntry("dmr/DragonMounts/network/packets/SyncDataPackPacket.class");
            assertNotNull(dataPackHandler);
            assertNotNull(lootTableInject);
            assertNotNull(syncPacket);

            String handlerConstants = new String(jar.getInputStream(dataPackHandler).readAllBytes(), StandardCharsets.ISO_8859_1);
            String packetConstants = new String(jar.getInputStream(syncPacket).readAllBytes(), StandardCharsets.ISO_8859_1);
            assertTrue(handlerConstants.contains("run"));
            assertTrue(handlerConstants.contains("(Lnet/minecraft/world/level/LevelAccessor;)V"));
            assertTrue(packetConstants.contains("handle"));
            assertTrue(packetConstants.contains("Lnet/neoforged/neoforge/network/handling/IPayloadContext;"));
        }

        String mixinConfig = Files.readString(project.resolve("src/main/resources/dmr_lag_fix.mixins.json"));
        assertTrue(mixinConfig.contains("\"required\": true"));
        assertTrue(mixinConfig.contains("DataPackHandlerMixin"));
        assertTrue(mixinConfig.contains("SyncDataPackPacketMixin"));
        assertTrue(mixinConfig.contains("ServerAdvancementManagerAccessor"));
    }

    @Test
    void productionJarIsThinAndSelfDescribing() throws IOException {
        Path productionJar = Path.of(System.getProperty("dmrLagFix.productionJar"));

        try (JarFile jar = new JarFile(productionJar.toFile())) {
            Set<String> entries = jar.stream()
                    .map(entry -> entry.getName())
                    .collect(java.util.stream.Collectors.toSet());

            assertNotNull(jar.getJarEntry("META-INF/neoforge.mods.toml"));
            assertNotNull(jar.getJarEntry("META-INF/LICENSE_dmr_lag_fix.md"));
            assertNotNull(jar.getJarEntry("META-INF/THIRD_PARTY_NOTICES.md"));
            assertNotNull(jar.getJarEntry("dmr_lag_fix.mixins.json"));
            assertEquals(
                    EXPECTED_DMR_SHA256,
                    jar.getManifest().getMainAttributes().getValue("Built-For-DMR-SHA256"));

            assertTrue(entries.stream().noneMatch(name -> name.startsWith("dmr/")));
            assertTrue(entries.stream().noneMatch(name -> name.startsWith("net/minecraft/")));
            assertTrue(entries.stream().noneMatch(name -> name.startsWith("net/neoforged/")));
            assertTrue(entries.stream().noneMatch(name -> name.startsWith("software/bernie/")));
            assertTrue(entries.stream().noneMatch(name -> name.contains("/tests/")));
            assertTrue(entries.stream().noneMatch(name -> name.endsWith(".jar")));
        }
    }
}
