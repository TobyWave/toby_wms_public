package com.example.wms.service;

import com.example.wms.config.FileUploadConfig;
import com.example.wms.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.UUID;

/**
 * 文件上传服务
 */
@Slf4j
@Service
public class FileUploadService {

    @Autowired
    private FileUploadConfig fileUploadConfig;

    /**
     * 上传头像文件
     *
     * @param file  上传的文件
     * @param userId 用户ID
     * @return 文件访问URL
     */
    public String uploadAvatar(MultipartFile file, Long userId) {
        // 1. 验证文件
        validateFile(file);

        // 2. 生成唯一文件名
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String newFilename = generateFilename(userId, extension);

        // 3. 确保目录存在
        Path uploadPath = Paths.get(fileUploadConfig.getUploadDir(), "avatars");
        try {
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
        } catch (IOException e) {
            throw new BusinessException("创建上传目录失败");
        }

        // 4. 保存文件
        Path targetPath = uploadPath.resolve(newFilename);
        try {
            // 使用 InputStream 写入文件，更可靠
            Files.copy(file.getInputStream(), targetPath);
        } catch (IOException e) {
            log.error("保存头像文件失败: userId={}, file={}", userId, newFilename, e);
            throw new BusinessException("文件保存失败: " + e.getMessage());
        }

        // 5. 返回访问URL
        return fileUploadConfig.getUrlPrefix() + "/avatars/" + newFilename;
    }

    /**
     * 验证文件格式和大小
     */
    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }

        // 检查文件大小
        if (file.getSize() > fileUploadConfig.getMaxFileSize()) {
            throw new BusinessException("文件大小不能超过" + (fileUploadConfig.getMaxFileSize() / 1024 / 1024) + "MB");
        }

        // 检查文件格式
        String extension = getFileExtension(file.getOriginalFilename());
        if (!Arrays.asList(fileUploadConfig.getAllowedFormats()).contains(extension.toLowerCase())) {
            throw new BusinessException("只支持" + String.join("、", fileUploadConfig.getAllowedFormats()) + "格式的图片");
        }

        // 防止路径穿越攻击
        String filename = file.getOriginalFilename();
        if (filename != null && (filename.contains("..") || filename.contains("/") || filename.contains("\\"))) {
            throw new BusinessException("非法的文件名");
        }
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String filename) {
        if (filename == null || filename.lastIndexOf(".") == -1) {
            throw new BusinessException("文件格式不正确");
        }
        return filename.substring(filename.lastIndexOf(".") + 1);
    }

    /**
     * 生成唯一文件名
     */
    private String generateFilename(Long userId, String extension) {
        return userId + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + extension;
    }

    /**
     * 上传系统Logo文件
     *
     * @param file 上传的文件
     * @return 文件访问URL
     */
    public String uploadSystemLogo(MultipartFile file) {
        // 1. 验证文件
        validateFile(file);

        // 2. 生成唯一文件名
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String newFilename = "logo_" + System.currentTimeMillis() + "_" +
                UUID.randomUUID().toString().substring(0, 8) + "." + extension;

        // 3. 确保目录存在
        Path uploadPath = Paths.get(fileUploadConfig.getUploadDir(), "system");
        try {
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
        } catch (IOException e) {
            throw new BusinessException("创建上传目录失败");
        }

        // 4. 保存文件
        Path targetPath = uploadPath.resolve(newFilename);
        try {
            // 使用 InputStream 写入文件，更可靠
            Files.copy(file.getInputStream(), targetPath);
        } catch (IOException e) {
            log.error("保存系统Logo文件失败: file={}", newFilename, e);
            throw new BusinessException("文件保存失败: " + e.getMessage());
        }

        // 5. 返回访问URL
        return fileUploadConfig.getUrlPrefix() + "/system/" + newFilename;
    }

    /**
     * 通用文件上传
     *
     * @param file     上传的文件
     * @param category 文件分类（用于创建子目录，如：documents、images、general等）
     * @return 文件访问URL
     */
    public String uploadFile(MultipartFile file, String category) {
        // 1. 验证文件（通用文件验证）
        validateGeneralFile(file);

        // 2. 生成唯一文件名
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String newFilename = generateFilenameForGeneral(extension);

        // 3. 确保目录存在（根据category创建子目录）
        String sanitizedCategory = sanitizeCategory(category);
        Path uploadPath = Paths.get(fileUploadConfig.getUploadDir(), sanitizedCategory);
        try {
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
        } catch (IOException e) {
            throw new BusinessException("创建上传目录失败");
        }

        // 4. 保存文件
        Path targetPath = uploadPath.resolve(newFilename);
        try {
            Files.copy(file.getInputStream(), targetPath);
        } catch (IOException e) {
            log.error("保存通用文件失败: category={}, file={}", sanitizedCategory, newFilename, e);
            throw new BusinessException("文件保存失败: " + e.getMessage());
        }

        // 5. 返回访问URL
        return fileUploadConfig.getUrlPrefix() + "/" + sanitizedCategory + "/" + newFilename;
    }

    /**
     * 通用图片上传
     *
     * @param file 上传的文件
     * @return 文件访问URL
     */
    public String uploadImage(MultipartFile file) {
        // 1. 验证图片文件
        validateImageFile(file);

        // 2. 生成唯一文件名
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String newFilename = generateFilenameForGeneral(extension);

        // 3. 确保目录存在
        Path uploadPath = Paths.get(fileUploadConfig.getUploadDir(), "images");
        try {
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
        } catch (IOException e) {
            throw new BusinessException("创建上传目录失败");
        }

        // 4. 保存文件
        Path targetPath = uploadPath.resolve(newFilename);
        try {
            Files.copy(file.getInputStream(), targetPath);
        } catch (IOException e) {
            log.error("保存图片文件失败: file={}", newFilename, e);
            throw new BusinessException("文件保存失败: " + e.getMessage());
        }

        // 5. 返回访问URL
        return fileUploadConfig.getUrlPrefix() + "/images/" + newFilename;
    }

    /**
     * 通用文件验证
     */
    private void validateGeneralFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }

        // 检查文件大小（通用文件允许10MB）
        long maxFileSize = 10 * 1024 * 1024; // 10MB
        if (file.getSize() > maxFileSize) {
            throw new BusinessException("文件大小不能超过10MB");
        }

        // 防止路径穿越攻击
        String filename = file.getOriginalFilename();
        if (filename != null && (filename.contains("..") || filename.contains("/") || filename.contains("\\"))) {
            throw new BusinessException("非法的文件名");
        }
    }

    /**
     * 图片文件验证
     */
    private void validateImageFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }

        // 检查文件大小
        if (file.getSize() > fileUploadConfig.getMaxFileSize()) {
            throw new BusinessException("文件大小不能超过" + (fileUploadConfig.getMaxFileSize() / 1024 / 1024) + "MB");
        }

        // 检查文件格式（只允许图片格式）
        String extension = getFileExtension(file.getOriginalFilename());
        if (!Arrays.asList(fileUploadConfig.getAllowedFormats()).contains(extension.toLowerCase())) {
            throw new BusinessException("只支持" + String.join("、", fileUploadConfig.getAllowedFormats()) + "格式的图片");
        }

        // 防止路径穿越攻击
        String filename = file.getOriginalFilename();
        if (filename != null && (filename.contains("..") || filename.contains("/") || filename.contains("\\"))) {
            throw new BusinessException("非法的文件名");
        }

        // 检查MIME类型
        String contentType = file.getContentType();
        if (contentType != null && !contentType.startsWith("image/")) {
            throw new BusinessException("只能上传图片文件");
        }
    }

    /**
     * 生成通用文件名
     */
    private String generateFilenameForGeneral(String extension) {
        return System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + extension;
    }

    /**
     * 目录名安全处理
     */
    private String sanitizeCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            return "general";
        }
        // 移除危险字符
        String sanitized = category.replaceAll("[..\\/\\\\]", "");
        // 如果处理后为空，使用默认值
        return sanitized.isEmpty() ? "general" : sanitized.toLowerCase();
    }
}
