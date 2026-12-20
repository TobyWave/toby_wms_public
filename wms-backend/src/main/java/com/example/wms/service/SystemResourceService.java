package com.example.wms.service;

import com.example.wms.common.WmsTables;
import com.example.wms.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SystemResourceService {
    public static final String PREFIX = "/api/sys/resource/";
    private final JdbcTemplate jdbc;

    public record Image(String type, byte[] bytes) {}

    public String store(String name, MultipartFile file) {
        try {
            return store(name, file.getBytes());
        } catch (IOException ex) {
            throw new BusinessException("读取系统图片失败");
        }
    }

    public String store(String name, byte[] bytes) {
        FileMagic.Kind kind = FileMagic.detect(bytes);
        boolean valid = switch (name) {
            case "favicon" -> kind == FileMagic.Kind.PNG || kind == FileMagic.Kind.ICO;
            case "logo" -> FileMagic.isSafeImage(kind) && kind != FileMagic.Kind.ICO;
            default -> false;
        };
        if (!valid || bytes.length > 5 * 1024 * 1024) {
            throw new BusinessException("系统图片格式或大小不符合要求");
        }
        String key = "system." + name;
        String url = PREFIX + name + "/" + UUID.randomUUID();
        // 保留当前配置和最近一天的预览，避免未保存的上传长期占用空间。
        jdbc.update("DELETE FROM " + WmsTables.RESOURCE + " WHERE resource_key=? AND create_time<? "
                + "AND resource_url NOT IN (SELECT config_value FROM " + WmsTables.CONFIG
                + " WHERE config_key=? AND config_value IS NOT NULL)",
                key, Timestamp.from(Instant.now().minus(1, ChronoUnit.DAYS)), key);
        jdbc.update("INSERT INTO " + WmsTables.RESOURCE
                + " (resource_url,resource_key,content_type,file_data) VALUES (?,?,?,?)",
                url, key, FileMagic.mediaType(kind), bytes);
        return url;
    }

    public Optional<Image> find(String url) {
        return jdbc.query("SELECT content_type,file_data FROM " + WmsTables.RESOURCE + " WHERE resource_url=?",
                (rs, row) -> new Image(rs.getString(1), rs.getBytes(2)), url).stream().findFirst();
    }
}
