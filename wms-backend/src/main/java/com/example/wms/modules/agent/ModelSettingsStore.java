package com.example.wms.modules.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.env.Environment;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.file.attribute.UserPrincipal;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ModelSettingsStore {
    public record Settings(boolean enabled, String kind, String url, String model, List<String> users, List<String> roles, String key, String revision) {
        public Settings {
            users = users == null ? List.of() : List.copyOf(users);
            roles = roles == null ? List.of() : List.copyOf(roles);
        }

        @Override
        public String toString() {
            return "Settings[enabled=" + enabled + ", kind=" + kind + ", url=" + url + ", model=" + model
                    + ", users=" + users + ", roles=" + roles + ", key=***, revision=" + revision + "]";
        }
    }

    private static final String ENV_REVISION = "env";
    private static final byte FORMAT_VERSION = 1;
    private static final int KEY_LENGTH = 32;
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;
    private static final Set<String> MODES = Set.of("designer", "copilot");

    private final ObjectMapper mapper;
    private final Environment env;
    private final Path dir;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Settings> cache = new ConcurrentHashMap<>();
    private SecretKeySpec masterKey;

    public ModelSettingsStore(ObjectMapper mapper, Environment env) {
        this.mapper = mapper;
        this.env = env;
        this.dir = Path.of(env.getProperty("agent.settings.dir", "./data/agent-settings")).toAbsolutePath().normalize();
    }

    public synchronized Settings read(String mode) {
        requireMode(mode);
        return current(mode);
    }

    public synchronized Settings save(String mode, Settings settings) {
        requireMode(mode);
        if (settings == null) throw new IllegalArgumentException("模型配置不能为空");
        Settings current = current(mode);
        String expected = current == null ? ENV_REVISION : current.revision();
        if (expected == null || !expected.equals(settings.revision())) {
            throw new IllegalStateException("模型配置版本冲突");
        }
        Settings stored = new Settings(settings.enabled(), settings.kind(), settings.url(), settings.model(),
                settings.users(), settings.roles(), settings.key(), UUID.randomUUID().toString());
        try {
            ensureDirectory();
            SecretKeySpec key = masterKey(true);
            atomicWrite(settingsFile(mode), encrypt(mode, stored, key));
        } catch (IllegalStateException | IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("模型配置无法保存");
        }
        cache.put(mode, stored);
        return stored;
    }

    private Settings current(String mode) {
        Settings cached = cache.get(mode);
        if (cached != null) return cached;
        Path file = settingsFile(mode);
        if (Files.notExists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return null;
        if (!Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS))
            throw new IllegalStateException("模型配置无法读取");
        Settings loaded = decrypt(mode, file);
        cache.put(mode, loaded);
        return loaded;
    }

    private Settings decrypt(String mode, Path file) {
        try {
            byte[] packed = Files.readAllBytes(file);
            if (packed.length < 1 + IV_LENGTH + 16 || packed[0] != FORMAT_VERSION) {
                throw new IllegalStateException("模型配置无法读取");
            }
            byte[] iv = new byte[IV_LENGTH];
            System.arraycopy(packed, 1, iv, 0, IV_LENGTH);
            byte[] cipherText = new byte[packed.length - 1 - IV_LENGTH];
            System.arraycopy(packed, 1 + IV_LENGTH, cipherText, 0, cipherText.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, masterKey(false), new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(mode.getBytes(StandardCharsets.UTF_8));
            Settings loaded = mapper.readValue(cipher.doFinal(cipherText), Settings.class);
            if (loaded.revision() == null || loaded.revision().isBlank()) {
                throw new IllegalStateException("模型配置无法读取");
            }
            return loaded;
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("模型配置无法读取");
        }
    }

    private byte[] encrypt(String mode, Settings settings, SecretKeySpec key) throws IOException, GeneralSecurityException {
        byte[] iv = new byte[IV_LENGTH];
        random.nextBytes(iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
        cipher.updateAAD(mode.getBytes(StandardCharsets.UTF_8));
        byte[] cipherText = cipher.doFinal(mapper.writeValueAsBytes(settings));
        byte[] packed = new byte[1 + IV_LENGTH + cipherText.length];
        packed[0] = FORMAT_VERSION;
        System.arraycopy(iv, 0, packed, 1, IV_LENGTH);
        System.arraycopy(cipherText, 0, packed, 1 + IV_LENGTH, cipherText.length);
        return packed;
    }

    private SecretKeySpec masterKey(boolean createIfMissing) {
        if (masterKey != null) return masterKey;
        String configured = env.getProperty("agent.settings.master-key", env.getProperty("AGENT_SETTINGS_MASTER_KEY", "")).trim();
        if (!configured.isEmpty()) {
            masterKey = new SecretKeySpec(decodeConfiguredKey(configured), "AES");
            return masterKey;
        }
        Path keyFile = dir.resolve("master.key");
        if (Files.isRegularFile(keyFile)) {
            masterKey = new SecretKeySpec(readKeyFile(keyFile), "AES");
            return masterKey;
        }
        if (hasEncryptedData() || !createIfMissing) {
            throw new IllegalStateException("模型配置密钥不可用");
        }
        masterKey = new SecretKeySpec(createKeyFile(keyFile), "AES");
        return masterKey;
    }

    private byte[] decodeConfiguredKey(String configured) {
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(configured);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("模型配置主密钥无效");
        }
        if (decoded.length != KEY_LENGTH) throw new IllegalStateException("模型配置主密钥无效");
        return decoded;
    }

    private byte[] readKeyFile(Path keyFile) {
        try {
            byte[] key = Files.readAllBytes(keyFile);
            if (key.length != KEY_LENGTH) throw new IllegalStateException("模型配置密钥不可用");
            return key;
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("模型配置密钥不可用");
        }
    }

    private byte[] createKeyFile(Path keyFile) {
        byte[] key = new byte[KEY_LENGTH];
        random.nextBytes(key);
        try {
            ensureDirectory();
            Path temp = Files.createTempFile(dir, "master", ".tmp");
            try {
                Files.write(temp, key, StandardOpenOption.TRUNCATE_EXISTING);
                restrict(temp, false);
                moveIntoPlace(temp, keyFile, false);
                restrict(keyFile, false);
            } catch (FileAlreadyExistsException ex) {
                return readKeyFile(keyFile);
            } finally {
                Files.deleteIfExists(temp);
            }
            return key;
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            if (Files.isRegularFile(keyFile)) return readKeyFile(keyFile);
            throw new IllegalStateException("模型配置密钥不可用");
        }
    }

    private boolean hasEncryptedData() {
        return Files.isRegularFile(settingsFile("designer")) || Files.isRegularFile(settingsFile("copilot"));
    }

    private void ensureDirectory() throws IOException {
        Files.createDirectories(dir);
        restrict(dir, true);
    }

    private void atomicWrite(Path target, byte[] data) throws IOException {
        Path temp = Files.createTempFile(dir, target.getFileName().toString(), ".tmp");
        try {
            Files.write(temp, data, StandardOpenOption.TRUNCATE_EXISTING);
            restrict(temp, false);
            moveIntoPlace(temp, target, Files.exists(target));
            restrict(target, false);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private void moveIntoPlace(Path temp, Path target, boolean replaceExisting) throws IOException {
        try {
            if (replaceExisting) {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            }
        } catch (IOException ex) {
            if (replaceExisting) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            } else if (Files.exists(target)) {
                throw ex;
            } else {
                Files.move(temp, target);
            }
        }
    }

    private void restrict(Path path, boolean directory) {
        try {
            if (path.getFileSystem().supportedFileAttributeViews().contains("posix")) {
                Set<PosixFilePermission> permissions = PosixFilePermissions.fromString(directory ? "rwx------" : "rw-------");
                Files.setPosixFilePermissions(path, permissions);
                return;
            }
            AclFileAttributeView acl = Files.getFileAttributeView(path, AclFileAttributeView.class);
            if (acl != null) {
                UserPrincipal owner = Files.getOwner(path);
                EnumSet<AclEntryPermission> permissions = EnumSet.of(
                        AclEntryPermission.READ_DATA, AclEntryPermission.WRITE_DATA, AclEntryPermission.APPEND_DATA,
                        AclEntryPermission.READ_ATTRIBUTES, AclEntryPermission.WRITE_ATTRIBUTES,
                        AclEntryPermission.READ_NAMED_ATTRS, AclEntryPermission.WRITE_NAMED_ATTRS,
                        AclEntryPermission.READ_ACL, AclEntryPermission.DELETE, AclEntryPermission.SYNCHRONIZE);
                if (directory) {
                    permissions.add(AclEntryPermission.LIST_DIRECTORY);
                    permissions.add(AclEntryPermission.ADD_FILE);
                    permissions.add(AclEntryPermission.ADD_SUBDIRECTORY);
                    permissions.add(AclEntryPermission.DELETE_CHILD);
                }
                acl.setAcl(List.of(AclEntry.newBuilder()
                        .setType(AclEntryType.ALLOW)
                        .setPrincipal(owner)
                        .setPermissions(permissions)
                        .build()));
                return;
            }
        } catch (Exception ignored) {
            // Fall through to owner-only flags when POSIX or ACL updates are unavailable.
        }
        var file = path.toFile();
        file.setReadable(false, false);
        file.setWritable(false, false);
        file.setExecutable(false, false);
        file.setReadable(true, true);
        file.setWritable(true, true);
        if (directory) file.setExecutable(true, true);
    }

    private Path settingsFile(String mode) {
        return dir.resolve(mode + ".enc");
    }

    private static void requireMode(String mode) {
        if (mode == null || !MODES.contains(mode)) throw new IllegalArgumentException("仅支持 designer 或 copilot");
    }
}
