package com.example.wms.service;

import com.example.wms.common.WmsTables;
import com.example.wms.config.FileUploadConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class SystemResourceMigration implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final FileUploadConfig config;
    private final FileUploadService files;
    private final SystemResourceService resources;

    @Override
    public void run(ApplicationArguments args) {
        for (String name : List.of("logo", "favicon")) {
            try {
                migrate(name);
            } catch (IOException | RuntimeException ex) {
                log.warn("系统图片 {} 未迁移，保留原配置，下次启动重试。原因：{}", name, ex.getMessage());
            }
        }
    }

    private void migrate(String name) throws IOException {
        String key = "system." + name;
        String path = jdbc.query("SELECT config_value FROM " + WmsTables.CONFIG
                        + " WHERE config_key=? AND deleted=0 AND status=1",
                rs -> rs.next() ? rs.getString(1) : null, key);
        if (path == null || path.isBlank() || path.startsWith(SystemResourceService.PREFIX)) return;

        String directory = name.equals("logo") ? "system/" : "favicon/";
        String prefix = config.getPublicUrlPrefix() + "/";
        String relative = path.startsWith(prefix) ? path.substring(prefix.length())
                : path.startsWith("/uploads/") ? path.substring("/uploads/".length()) : path;
        if (!relative.startsWith(directory)) return;
        var file = files.resolveDownload(relative);
        if (!file.inline() || Files.size(file.path()) > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("文件格式或大小不符合要求");
        }
        String url = resources.store(name, Files.readAllBytes(file.path()));
        jdbc.update("UPDATE " + WmsTables.CONFIG + " SET config_value=? WHERE config_key=? AND config_value=?",
                url, key, path);
    }
}
