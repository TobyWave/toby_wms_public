package com.example.wms.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

/**
 * 静态资源配置
 */
@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

    private static final Logger logger = LoggerFactory.getLogger(StaticResourceConfig.class);

    @Autowired
    private FileUploadConfig fileUploadConfig;

    @PostConstruct
    public void init() {
        File uploadDir = new File(fileUploadConfig.getUploadDir());
        logger.info("文件上传目录: {} (绝对路径: {})", fileUploadConfig.getUploadDir(), uploadDir.getAbsolutePath());
        logger.info("URL前缀: {}", fileUploadConfig.getUrlPrefix());
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 获取上传目录的绝对路径
        File uploadDir = new File(fileUploadConfig.getUploadDir());
        String absolutePath = uploadDir.getAbsolutePath();

        // 配置上传文件的静态资源访问，使用绝对路径
        String uploadPath = "file:" + absolutePath + "/";

        logger.info("注册静态资源映射: {} -> {}", fileUploadConfig.getUrlPrefix() + "/**", uploadPath);

        registry.addResourceHandler(fileUploadConfig.getUrlPrefix() + "/**")
                .addResourceLocations(uploadPath)
                .setCachePeriod(3600); // 缓存1小时
    }
}
