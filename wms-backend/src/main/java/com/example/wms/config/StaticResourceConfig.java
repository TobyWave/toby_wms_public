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
        // 上传文件改为已登录的下载接口，不再把磁盘目录映射成匿名静态资源。
    }
}
