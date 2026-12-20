package com.example.wms.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static com.example.wms.common.WmsTables.*;

@Component
@RequiredArgsConstructor
public class InitialAdmin implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;

    @Value("${INITIAL_ADMIN_PASSWORD:}")
    private String password;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM " + USER + ")", Boolean.class))) {
            return;
        }
        if (password.isBlank() || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("空库首次启动请提供 INITIAL_ADMIN_PASSWORD，至少 12 个字符且不超过 72 字节");
        }
        jdbc.update("INSERT INTO " + USER + " (id, username, password, nickname, status, deleted) VALUES (1, 'admin', ?, '超级管理员', 1, 0)",
                encoder.encode(password));
        jdbc.update("INSERT INTO " + USER_ROLE + " (id, user_id, role_id, status, deleted) VALUES (1, 1, 1, 1, 0)");
    }
}
