package com.example.wms.service;

import com.example.wms.config.FileUploadConfig;
import com.example.wms.exception.BusinessException;
import com.example.wms.service.FileMagic.Kind;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 文件上传服务
 */
@Slf4j
@Service
public class FileUploadService {

    private static final Set<String> GENERAL_EXTENSIONS = Set.of(
            "pdf", "txt", "csv", "xls", "xlsx", "doc", "docx");

    private static final Pattern CATEGORY_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,64}$");
    private static final Pattern FILE_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9_.-]{1,180}$");

    @Autowired
    private FileUploadConfig fileUploadConfig;

    @Autowired
    private SystemResourceService resources;

    public record DownloadFile(Path path, String contentType, boolean inline) {
    }

    /**
     * 上传头像文件
     */
    public String uploadAvatar(MultipartFile file, Long userId) {
        validateFile(file);

        String extension = getFileExtension(file.getOriginalFilename());
        String newFilename = generateFilename(userId, extension);
        Path uploadPath = ensureDirectory("avatars");
        Path targetPath = resolveInsideRoot(uploadPath, newFilename);
        copyFile(file, targetPath);
        return fileUploadConfig.getUrlPrefix() + "/avatars/" + newFilename;
    }

    /**
     * 上传系统Logo文件
     */
    public String uploadSystemLogo(MultipartFile file) {
        validateFile(file);

        return resources.store("logo", file);
    }

    /**
     * 通用文件上传
     */
    public String uploadFile(MultipartFile file, String category) {
        String sanitizedCategory = requireCategory(category);
        if ("favicon".equals(sanitizedCategory)) {
            return uploadFavicon(file);
        }
        validateGeneralFile(file);

        String extension = getFileExtension(file.getOriginalFilename());
        String newFilename = generateFilenameForGeneral(extension);
        Path uploadPath = ensureDirectory(sanitizedCategory);
        Path targetPath = resolveInsideRoot(uploadPath, newFilename);
        copyFile(file, targetPath);
        return fileUploadConfig.getUrlPrefix() + "/" + sanitizedCategory + "/" + newFilename;
    }

    /**
     * 通用图片上传
     */
    public String uploadImage(MultipartFile file) {
        validateImageFile(file);

        String extension = getFileExtension(file.getOriginalFilename());
        String newFilename = generateFilenameForGeneral(extension);
        Path uploadPath = ensureDirectory("images");
        Path targetPath = resolveInsideRoot(uploadPath, newFilename);
        copyFile(file, targetPath);
        return fileUploadConfig.getUrlPrefix() + "/images/" + newFilename;
    }

    /**
     * 浏览器图标。只接受 PNG / ICO，并且内容必须与扩展名一致。
     */
    public String uploadFavicon(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }
        if (file.getSize() > fileUploadConfig.getMaxFileSize()) {
            throw new BusinessException("文件大小不能超过" + (fileUploadConfig.getMaxFileSize() / 1024 / 1024) + "MB");
        }
        rejectTraversalFilename(file.getOriginalFilename());
        String extension = getFileExtension(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
        rejectBlockedExtension(extension);
        if (!"png".equals(extension) && !"ico".equals(extension)) {
            throw new BusinessException("浏览器图标只支持 PNG 和 ICO");
        }
        Kind kind = FileMagic.detect(readHead(file));
        if (("png".equals(extension) && kind != Kind.PNG) || ("ico".equals(extension) && kind != Kind.ICO)) {
            throw new BusinessException("文件内容与扩展名不符");
        }
        return resources.store("favicon", file);
    }

    /**
     * 已登录下载。分类规则与上传相同，真实路径必须留在上传根目录内。
     */
    public DownloadFile resolveDownload(String rawPath) {
        String relative = normalizeDownloadPath(rawPath);
        Path root = realUploadRoot();
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("非法的下载路径");
        }
        Path realTarget;
        try {
            if (!Files.isRegularFile(target)) {
                throw new IllegalArgumentException("文件不存在");
            }
            realTarget = target.toRealPath();
        } catch (IOException e) {
            throw new IllegalArgumentException("文件不存在");
        }
        if (!realTarget.startsWith(root)) {
            throw new IllegalArgumentException("非法的下载路径");
        }
        target = realTarget;
        byte[] head = readPathHead(realTarget);
        Kind kind = FileMagic.detect(head);
        boolean inline = FileMagic.isSafeImage(kind);
        String contentType = inline || kind == Kind.PDF || kind == Kind.ZIP
                ? FileMagic.mediaType(kind)
                : "application/octet-stream";
        if (kind == Kind.UNKNOWN && FileMagic.isSafeText(head)) {
            contentType = "text/plain";
        }
        return new DownloadFile(realTarget, contentType, inline);
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }
        if (file.getSize() > fileUploadConfig.getMaxFileSize()) {
            throw new BusinessException("文件大小不能超过" + (fileUploadConfig.getMaxFileSize() / 1024 / 1024) + "MB");
        }
        String extension = getFileExtension(file.getOriginalFilename());
        rejectBlockedExtension(extension);
        rejectTraversalFilename(file.getOriginalFilename());
        if (!Arrays.asList(fileUploadConfig.getAllowedFormats()).contains(extension.toLowerCase(Locale.ROOT))) {
            throw new BusinessException("只支持" + String.join("、", fileUploadConfig.getAllowedFormats()) + "格式的图片");
        }
        assertImageMagic(file, extension);
    }

    private void validateGeneralFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }
        long maxFileSize = 10 * 1024 * 1024;
        if (file.getSize() > maxFileSize) {
            throw new BusinessException("文件大小不能超过10MB");
        }
        rejectTraversalFilename(file.getOriginalFilename());
        String extension = getFileExtension(file.getOriginalFilename());
        rejectBlockedExtension(extension);
        if (!GENERAL_EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT))) {
            throw new BusinessException("不支持该文件类型");
        }
        assertGeneralMagic(file, extension.toLowerCase(Locale.ROOT));
    }

    private void validateImageFile(MultipartFile file) {
        validateFile(file);
    }

    private void assertImageMagic(MultipartFile file, String extension) {
        Kind kind = FileMagic.detect(readHead(file));
        String ext = extension.toLowerCase(Locale.ROOT);
        Kind expected = switch (ext) {
            case "jpg", "jpeg" -> Kind.JPEG;
            case "png" -> Kind.PNG;
            case "gif" -> Kind.GIF;
            case "webp" -> Kind.WEBP;
            default -> Kind.UNKNOWN;
        };
        if (expected == Kind.UNKNOWN || kind != expected) {
            throw new BusinessException("文件内容与扩展名不符");
        }
    }

    private void assertGeneralMagic(MultipartFile file, String extension) {
        byte[] head = readHead(file);
        Kind kind = FileMagic.detect(head);
        boolean matched = switch (extension) {
            case "pdf" -> kind == Kind.PDF;
            case "txt", "csv" -> (kind == Kind.UNKNOWN) && FileMagic.isSafeText(head);
            case "xls", "doc" -> kind == Kind.OLE;
            case "xlsx", "docx" -> kind == Kind.ZIP;
            default -> false;
        };
        if (!matched) {
            throw new BusinessException("文件内容与扩展名不符");
        }
    }

    private void rejectBlockedExtension(String extension) {
        if (extension != null && FileMagic.BLOCKED_EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT))) {
            throw new BusinessException("禁止上传该类型文件");
        }
    }

    private void rejectTraversalFilename(String filename) {
        if (filename != null && (filename.contains("..") || filename.contains("/") || filename.contains("\\"))) {
            throw new BusinessException("非法的文件名");
        }
    }

    public String requireCategory(String category) {
        String value = category == null || category.isEmpty() ? "general" : category;
        if (value.indexOf('\0') >= 0 || !CATEGORY_PATTERN.matcher(value).matches()) {
            throw new BusinessException("非法的文件分类");
        }
        if ("favicon".equalsIgnoreCase(value)) {
            return "favicon";
        }
        return value;
    }

    private byte[] readHead(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(512);
        } catch (IOException e) {
            throw new BusinessException("无法读取文件内容");
        }
    }

    private byte[] readPathHead(Path path) {
        try (InputStream in = Files.newInputStream(path)) {
            return in.readNBytes(512);
        } catch (IOException e) {
            throw new IllegalArgumentException("无法读取文件");
        }
    }

    private void copyFile(MultipartFile file, Path targetPath) {
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("保存文件失败: {}", targetPath.getFileName(), e);
            throw new BusinessException("文件保存失败: " + e.getMessage());
        }
    }

    private Path ensureDirectory(String category) {
        String safeCategory = requireCategory(category);
        Path root = realUploadRoot();
        Path uploadPath = root.resolve(safeCategory).normalize();
        if (!uploadPath.startsWith(root)) {
            throw new BusinessException("非法的存储路径");
        }
        try {
            Files.createDirectories(uploadPath);
            Path real = uploadPath.toRealPath();
            if (!real.startsWith(root)) {
                throw new BusinessException("非法的存储路径");
            }
            return real;
        } catch (IOException e) {
            throw new BusinessException("创建上传目录失败");
        }
    }

    private Path resolveInsideRoot(Path parent, String name) {
        if (!FILE_NAME_PATTERN.matcher(name).matches() || ".".equals(name) || "..".equals(name)) {
            throw new BusinessException("非法的文件名");
        }
        Path root = realUploadRoot();
        Path target = parent.resolve(name).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException("非法的存储路径");
        }
        return target;
    }

    private Path realUploadRoot() {
        try {
            Path root = Paths.get(fileUploadConfig.getUploadDir()).toAbsolutePath().normalize();
            Files.createDirectories(root);
            return root.toRealPath();
        } catch (IOException e) {
            throw new BusinessException("创建上传目录失败");
        }
    }

    private String normalizeDownloadPath(String rawPath) {
        if (rawPath == null || rawPath.isBlank()) {
            throw new IllegalArgumentException("非法的下载路径");
        }
        String decoded;
        try {
            decoded = URLDecoder.decode(rawPath, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("非法的下载路径");
        }
        String path = decoded.replace('\\', '/').trim();
        for (int i = 0; i < path.length(); i++) {
            if (path.charAt(i) < 0x20) {
                throw new IllegalArgumentException("非法的下载路径");
            }
        }
        if (path.contains("..") || path.contains(":")) {
            throw new IllegalArgumentException("非法的下载路径");
        }
        int scheme = path.indexOf("://");
        if (scheme >= 0) {
            int slash = path.indexOf('/', scheme + 3);
            path = slash >= 0 ? path.substring(slash) : "";
        }
        String prefix = fileUploadConfig.getPublicUrlPrefix();
        if (path.equals(prefix) || path.startsWith(prefix + "/")) {
            path = path.substring(prefix.length());
        }
        while (path.startsWith("/")) {
            path = path.substring(1);
        }
        String barePrefix = prefix.startsWith("/") ? prefix.substring(1) : prefix;
        if (path.equals(barePrefix) || path.startsWith(barePrefix + "/")) {
            path = path.substring(barePrefix.length());
            while (path.startsWith("/")) {
                path = path.substring(1);
            }
        }
        if (path.isBlank() || path.contains("..")) {
            throw new IllegalArgumentException("非法的下载路径");
        }
        String[] parts = path.split("/", -1);
        if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            throw new IllegalArgumentException("非法的下载路径");
        }
        if (!FILE_NAME_PATTERN.matcher(parts[1]).matches()
                || ".".equals(parts[1])
                || "..".equals(parts[1])) {
            throw new IllegalArgumentException("非法的下载路径");
        }
        String category;
        try {
            category = requireCategory(parts[0]);
        } catch (BusinessException ex) {
            throw new IllegalArgumentException("非法的下载路径");
        }
        return category + "/" + parts[1];
    }

    private String getFileExtension(String filename) {
        if (filename == null || filename.lastIndexOf('.') == -1) {
            throw new BusinessException("文件格式不正确");
        }
        return filename.substring(filename.lastIndexOf('.') + 1);
    }

    private String generateFilename(Long userId, String extension) {
        return userId + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + extension;
    }

    private String generateFilenameForGeneral(String extension) {
        return System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + extension;
    }

}
