package com.example.wms.modules.agent;

import com.example.wms.exception.BusinessException;
import org.springframework.core.env.Environment;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

final class DesignerProfiles {
    record ProfileRequest(String provider, String model, String key) {
        @Override public String toString() { return "ProfileRequest[redacted]"; }
    }
    record ProfileResponse(List<String> providers, String provider, String model, long expiresAt) {}
    record Profile(String provider, String url, String model, String key, long expiresAt) {
        @Override public String toString() { return "Profile[redacted]"; }
    }

    private final Clock clock;
    private final Map<String, String> providers = new LinkedHashMap<>();
    private final Map<String, List<String>> dictionary = new LinkedHashMap<>();
    private final Map<String, Profile> profiles = new ConcurrentHashMap<>();

    DesignerProfiles(Environment env, Clock clock) {
        this.clock = clock;
        entries(env, "providers").forEach((name, url) -> {
            var uri = URI.create(url);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null
                    || uri.getFragment() != null || uri.getQuery() != null) {
                throw new IllegalArgumentException("个人模型服务必须使用不含凭据和查询参数的 HTTPS 地址");
            }
            providers.put(name, url);
        });
        entries(env, "dictionary").forEach((table, value) -> {
            var fields = Arrays.stream(value.split(",")).map(String::trim).distinct().toList();
            if (!table.matches("[a-zA-Z_][a-zA-Z0-9_]{0,63}") || table.toLowerCase(Locale.ROOT).startsWith("fts_sys_")
                    || fields.isEmpty() || fields.stream().anyMatch(field -> !field.matches("[a-zA-Z_][a-zA-Z0-9_]{0,63}")
                    || field.matches("(?i).*(password|fingerprint|secret|token|card_no).*"))) {
                throw new IllegalArgumentException("请检查助手业务表和字段白名单");
            }
            dictionary.put(table, fields);
        });
    }

    private static Map<String, String> entries(Environment env, String key) {
        Map<String, String> result = new LinkedHashMap<>();
        for (String entry : env.getProperty("agent.designer." + key, "").split(";")) {
            if (entry.isBlank()) continue;
            String[] pair = entry.trim().split("=", 2);
            if (pair.length != 2 || !pair[0].matches("[a-zA-Z0-9_-]{1,64}") || pair[1].isBlank()
                    || result.putIfAbsent(pair[0], pair[1].trim()) != null) {
                throw new IllegalArgumentException("请检查 agent.designer." + key + " 配置");
            }
        }
        return result;
    }

    boolean available() { return !providers.isEmpty(); }

    Profile current(String user) {
        return profiles.computeIfPresent(user, (name, p) -> p.expiresAt() > clock.millis() ? p : null);
    }

    void expire() {
        profiles.values().removeIf(p -> p.expiresAt() <= clock.millis());
    }

    ProfileResponse describe(String user) {
        Profile p = current(user);
        return new ProfileResponse(List.copyOf(providers.keySet()), p == null ? "" : p.provider(),
                p == null ? "" : p.model(), p == null ? 0 : p.expiresAt());
    }

    void save(String user, ProfileRequest request) {
        String url = providers.get(request.provider());
        if (url == null || request.model() == null || !request.model().matches("[a-zA-Z0-9._:/-]{1,100}")
                || request.key() == null || !request.key().matches("[!-~]{1,4096}")) {
            throw new BusinessException("请检查服务、模型标识和密钥格式");
        }
        profiles.put(user, new Profile(request.provider(), url, request.model(), request.key(),
                clock.millis() + Duration.ofHours(8).toMillis()));
    }

    void clear(String user) { profiles.remove(user); }

    List<String> tables() { return List.copyOf(dictionary.keySet()); }

    List<String> fields(String table) {
        var fields = dictionary.get(table);
        if (fields == null) throw new BusinessException("未授权的字段字典");
        return fields;
    }
}
