package com.example.wms.modules.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModelSettingsStoreTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @TempDir
    Path dir;

    @Test
    void missingFileReturnsNullAndModesStayIsolated() {
        var store = store(env());
        assertNull(store.read("designer"));
        assertNull(store.read("copilot"));
        var saved = store.save("designer", settings("https://designer.example/v1", "designer-secret", "env"));
        assertEquals("https://designer.example/v1", store.read("designer").url());
        assertNull(store.read("copilot"));
        assertNotEquals("env", saved.revision());
        assertFalse(saved.toString().contains("designer-secret"));
        assertThrows(IllegalArgumentException.class, () -> store.read("personal"));
        assertThrows(IllegalArgumentException.class, () -> store.save("other", settings("https://x", "k", "env")));
    }

    @Test
    void firstSaveRequiresEnvRevisionAndRejectsConflicts() {
        var store = store(env());
        assertThrows(IllegalStateException.class, () -> store.save("copilot", settings("https://copilot.example/v1", "copilot-secret", "stale")));
        var first = store.save("copilot", settings("https://copilot.example/v1", "copilot-secret", "env"));
        assertThrows(IllegalStateException.class, () -> store.save("copilot", settings("https://copilot.example/v2", "next-secret", "env")));
        assertThrows(IllegalStateException.class, () -> store.save("copilot", settings("https://copilot.example/v2", "next-secret", "wrong")));
        var second = store.save("copilot", settings("https://copilot.example/v2", "next-secret", first.revision()));
        assertEquals("https://copilot.example/v2", store.read("copilot").url());
        assertNotEquals(first.revision(), second.revision());
        assertEquals(second.revision(), store.read("copilot").revision());
    }

    @Test
    void persistsEncryptedAndReloadsFromDisk() throws Exception {
        var environment = env();
        var first = store(environment);
        var saved = first.save("designer", settings("https://designer.example/v1", "plain-secret-value", "env"));
        Path file = dir.resolve("designer.enc");
        String packed = Files.readString(file, StandardCharsets.ISO_8859_1);
        assertFalse(packed.contains("plain-secret-value"));
        assertFalse(packed.contains("https://designer.example/v1"));
        assertTrue(Files.isRegularFile(dir.resolve("master.key")));
        assertEquals(32, Files.size(dir.resolve("master.key")));

        var second = store(environment);
        var loaded = second.read("designer");
        assertEquals(saved.revision(), loaded.revision());
        assertEquals("plain-secret-value", loaded.key());
        assertEquals(List.of("alice"), loaded.users());
        assertEquals(List.of("admin"), loaded.roles());
    }

    @Test
    void configuredMasterKeyTakesPriorityAndSkipsKeyFile() throws Exception {
        String masterKey = randomMasterKey();
        var environment = env().withProperty("agent.settings.master-key", masterKey);
        var store = store(environment);
        store.save("copilot", settings("https://copilot.example/v1", "configured-secret", "env"));
        assertFalse(Files.exists(dir.resolve("master.key")));
        var reloaded = store(environment).read("copilot");
        assertEquals("configured-secret", reloaded.key());
    }

    @Test
    void memoryCacheSurvivesLaterDiskChange() throws Exception {
        var store = store(env());
        var saved = store.save("designer", settings("https://designer.example/v1", "cached-secret", "env"));
        assertEquals(saved.revision(), store.read("designer").revision());
        Files.writeString(dir.resolve("designer.enc"), "tampered");
        assertEquals("cached-secret", store.read("designer").key());
    }

    @Test
    void missingOrCorruptKeyDoesNotOverwriteOrDegrade() throws Exception {
        var environment = env();
        store(environment).save("designer", settings("https://designer.example/v1", "keep-secret", "env"));
        Path keyFile = dir.resolve("master.key");
        Path dataFile = dir.resolve("designer.enc");
        byte[] originalData = Files.readAllBytes(dataFile);
        byte[] originalKey = Files.readAllBytes(keyFile);

        Files.delete(keyFile);
        var missing = store(environment);
        var missingError = assertThrows(IllegalStateException.class, () -> missing.read("designer"));
        assertFalse(missingError.getMessage().contains("keep-secret"));
        assertThrows(IllegalStateException.class, () -> missing.save("designer", settings("https://designer.example/v2", "new-secret", "env")));
        assertFalse(Files.exists(keyFile));
        assertArrayEquals(originalData, Files.readAllBytes(dataFile));

        Files.write(keyFile, originalKey);
        Files.write(keyFile, "broken-key".getBytes(StandardCharsets.UTF_8));
        var corrupt = store(environment);
        var corruptError = assertThrows(IllegalStateException.class, () -> corrupt.read("designer"));
        assertFalse(String.valueOf(corruptError.getMessage()).contains("keep-secret"));
        assertThrows(IllegalStateException.class, () -> corrupt.save("copilot", settings("https://copilot.example/v1", "other-secret", "env")));
        assertEquals("broken-key", Files.readString(keyFile));
        assertArrayEquals(originalData, Files.readAllBytes(dataFile));
    }

    @Test
    void tamperWrongKeyAndCrossModeCiphertextFailClosed() throws Exception {
        String masterKey = randomMasterKey();
        var environment = env().withProperty("agent.settings.master-key", masterKey);
        store(environment).save("designer", settings("https://designer.example/v1", "aad-secret", "env"));
        Path designer = dir.resolve("designer.enc");
        Files.copy(designer, dir.resolve("copilot.enc"));
        var swapped = store(environment);
        var swapError = assertThrows(IllegalStateException.class, () -> swapped.read("copilot"));
        assertFalse(String.valueOf(swapError.getMessage()).contains("aad-secret"));

        byte[] packed = Files.readAllBytes(designer);
        packed[packed.length - 1] ^= 0x01;
        Files.write(designer, packed);
        var tampered = store(environment);
        assertThrows(IllegalStateException.class, () -> tampered.read("designer"));

        var otherKey = env().withProperty("agent.settings.master-key", randomMasterKey());
        Files.write(designer, packed);
        packed[packed.length - 1] ^= 0x01;
        Files.write(designer, packed);
        assertThrows(IllegalStateException.class, () -> store(otherKey).read("designer"));
    }

    @Test
    void invalidConfiguredMasterKeyIsRejected() {
        var environment = env().withProperty("agent.settings.master-key", "not-base64-or-wrong-length");
        var store = store(environment);
        var error = assertThrows(IllegalStateException.class, () -> store.save("designer", settings("https://designer.example/v1", "secret", "env")));
        assertFalse(String.valueOf(error.getMessage()).contains("not-base64-or-wrong-length"));
        assertFalse(Files.exists(dir.resolve("designer.enc")));
        assertFalse(Files.exists(dir.resolve("master.key")));
    }

    @Test
    void restrictsFilePermissionsWhenSupported() throws Exception {
        store(env()).save("designer", settings("https://designer.example/v1", "perm-secret", "env"));
        if (dir.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            assertEquals("rwx------", PosixFilePermissions.toString(Files.getPosixFilePermissions(dir)));
            assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(dir.resolve("master.key"))));
            assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(dir.resolve("designer.enc"))));
        }
        assertTrue(Files.isRegularFile(dir.resolve("designer.enc")));
        assertTrue(Files.isRegularFile(dir.resolve("master.key")));
    }

    private MockEnvironment env() {
        return new MockEnvironment().withProperty("agent.settings.dir", dir.toString());
    }

    private ModelSettingsStore store(MockEnvironment environment) {
        return new ModelSettingsStore(mapper, environment);
    }

    private static ModelSettingsStore.Settings settings(String url, String key, String revision) {
        return new ModelSettingsStore.Settings(true, "openai", url, "demo-model", List.of("alice"), List.of("admin"), key, revision);
    }

    private static String randomMasterKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }
}
