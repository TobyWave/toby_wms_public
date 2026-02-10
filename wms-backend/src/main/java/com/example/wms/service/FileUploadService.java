package com.example.wms.service;

import com.example.wms.config.FileUploadConfig;
import com.example.wms.exception.BusinessException;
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
            e.printStackTrace();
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
}
