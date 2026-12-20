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
     * 允许上传的图片格式。不含 svg 等可携带脚本的类型。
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

    /**
     * 公开给前端的 URL 前缀。只保留以 / 开头的路径，不返回磁盘路径。
     */
    public String getPublicUrlPrefix() {
        if (urlPrefix == null) {
            return "/uploads";
        }
        String value = urlPrefix.replace('\\', '/').trim();
        if (value.isEmpty() || value.contains(":") || value.contains("..") || value.indexOf('\0') >= 0
                || !value.startsWith("/")) {
            return "/uploads";
        }
        while (value.length() > 1 && value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }
}
