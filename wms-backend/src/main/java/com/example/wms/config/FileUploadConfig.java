package com.example.wms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 文件上传配置
 */
@Component
@ConfigurationProperties(prefix = "file.upload")
public class FileUploadConfig {

    /**
     * 上传文件存储目录
     */
    private String uploadDir = "./uploads";

    /**
     * 允许上传的图片格式
     */
    private String[] allowedFormats = {"jpg", "jpeg", "png", "gif", "webp"};

    /**
     * 最大文件大小（字节）
     */
    private long maxFileSize = 5 * 1024 * 1024; // 5MB

    /**
     * 访问URL前缀
     */
    private String urlPrefix = "/uploads";

    public String getUploadDir() {
        return uploadDir;
    }

    public void setUploadDir(String uploadDir) {
        this.uploadDir = uploadDir;
    }

    public String[] getAllowedFormats() {
        return allowedFormats;
    }

    public void setAllowedFormats(String[] allowedFormats) {
        this.allowedFormats = allowedFormats;
    }

    public long getMaxFileSize() {
        return maxFileSize;
    }

    public void setMaxFileSize(long maxFileSize) {
        this.maxFileSize = maxFileSize;
    }

    public String getUrlPrefix() {
        return urlPrefix;
    }

    public void setUrlPrefix(String urlPrefix) {
        this.urlPrefix = urlPrefix;
    }
}
