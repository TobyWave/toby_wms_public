package com.example.wms.modules.agent;

import com.example.wms.annotation.Log;
import com.example.wms.common.Result;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.agent.ModelSettingsStore.Settings;
import com.example.wms.security.AuthExpressions;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "agent.enabled", havingValue = "true")
@RestController
@RequestMapping("/api/agent/admin/{mode}")
@PreAuthorize(AuthExpressions.AI_MODEL)
public class ModelAdminController {
    private final AgentService service;
    private final ObjectMapper mapper;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public ModelAdminController(AgentService service, ObjectMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    public record ModelUpdateRequest(boolean enabled, String kind, String url, String model, List<String> users,
                                     List<String> roles, String key, boolean clearKey, String revision) {
        @Override public String toString() { return "ModelUpdateRequest[redacted]"; }
    }

    public record ModelResponse(boolean enabled, String kind, String url, String model, List<String> users,
                                List<String> roles, boolean hasKey, String revision, String source) {
        ModelResponse(Settings s) {
            this(s.enabled(), s.kind(), s.url(), s.model(), s.users(), s.roles(), !s.key().isBlank(),
                    s.revision(), "env".equals(s.revision()) ? "env" : "file");
        }
    }

    private Settings current(String mode) {
        var target = switch (mode) {
            case "designer" -> AgentService.Mode.DESIGNER;
            case "copilot" -> AgentService.Mode.COPILOT;
            default -> throw new BusinessException("未知助手类型");
        };
        try {
            return service.settings(target);
        } catch (IllegalStateException ex) {
            throw new BusinessException("无法读取模型配置，请检查配置目录和主密钥");
        }
    }

    @GetMapping
    public Result<ModelResponse> get(@PathVariable String mode) {
        return Result.success(new ModelResponse(current(mode)));
    }

    @PutMapping
    @Log(module = "AI 模型管理", businessType = Log.BusinessType.UPDATE, description = "保存助手配置",
            isSaveRequestData = false, isSaveResponseData = false)
    public Result<ModelResponse> save(@PathVariable String mode, @RequestBody ModelUpdateRequest body) {
        Settings s = prepare(mode, body);
        if (s.enabled() && (s.model().isBlank() || s.url().isBlank() || (s.users().isEmpty() && s.roles().isEmpty())))
            throw new BusinessException("启用时请填写接口地址、模型和授权账号或角色");
        if (s.enabled()) endpoint(s);
        try {
            return Result.success(new ModelResponse(service.store.save(mode, s)));
        } catch (IllegalStateException ex) {
            throw new BusinessException("保存失败，请重新加载配置并检查目录权限和主密钥");
        }
    }

    private static List<String> codes(List<String> values) {
        if (values == null) return List.of();
        if (values.size() > 1000 || values.stream().anyMatch(v -> v == null || v.isBlank() || v.length() > 128))
            throw new BusinessException("账号或角色编码无效");
        return values.stream().map(String::trim).distinct().toList();
    }

    private Settings prepare(String mode, ModelUpdateRequest body) {
        var old = current(mode);
        if (!old.revision().equals(body.revision())) throw new BusinessException("配置已更新，请重新加载后再试");
        String url = Objects.toString(body.url(), "").trim();
        String model = Objects.toString(body.model(), "").trim();
        if (!"local".equals(body.kind()) && !"cloud".equals(body.kind())) throw new BusinessException("请选择模型类型");
        String key = body.clearKey() ? "" : Objects.toString(body.key(), "").trim();
        if (!body.clearKey() && key.isEmpty() && old.url().equals(url) && old.kind().equals(body.kind())) key = old.key();
        if (key.length() > 8192 || key.chars().anyMatch(Character::isISOControl) || model.length() > 256 || url.length() > 2048)
            throw new BusinessException("模型配置格式无效");
        var roles = codes(body.roles());
        if (roles.contains("ROLE_USER") || roles.contains("*")) throw new BusinessException("全员授权请在登录名中填写 *");
        return new Settings(body.enabled(), body.kind(), url, model, codes(body.users()), roles, key, body.revision());
    }

    private URI endpoint(Settings s) {
        try {
            URI uri = URI.create(s.url());
            String host = uri.getHost();
            boolean local = "local".equals(s.kind());
            if (host == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null
                    || !uri.getRawPath().endsWith("/chat/completions") || !uri.normalize().equals(uri)
                    || !("https".equals(uri.getScheme()) || local && "http".equals(uri.getScheme())))
                throw new IllegalArgumentException();
            if (local && !host.equalsIgnoreCase("localhost") && !host.matches("[0-9.]+") && !host.startsWith("["))
                throw new IllegalArgumentException();
            for (var ip : InetAddress.getAllByName(host)) {
                if (ip.isAnyLocalAddress() || ip.isLinkLocalAddress() || ip.isMulticastAddress()
                        || local != (ip.isLoopbackAddress() || ip.isSiteLocalAddress())) throw new IllegalArgumentException();
            }
            return uri;
        } catch (Exception ex) {
            throw new BusinessException("请填写完整的 /chat/completions 地址，云端使用公网 HTTPS，本地使用 localhost 或内网 IP");
        }
    }

    @PostMapping("/models")
    @Log(module = "AI 模型管理", description = "拉取模型列表", isSaveRequestData = false, isSaveResponseData = false)
    public Result<List<String>> models(@PathVariable String mode, @RequestBody ModelUpdateRequest body) {
        var data = probe(prepare(mode, body), true).path("data");
        if (!data.isArray()) throw new BusinessException("服务未返回模型列表，可手动填写模型");
        var names = new LinkedHashSet<String>();
        for (var item : data) {
            String id = item.path("id").asText("").trim();
            if (!id.isEmpty() && id.length() <= 256) names.add(id);
        }
        return Result.success(List.copyOf(names));
    }

    @PostMapping("/test")
    @Log(module = "AI 模型管理", description = "测试模型连接", isSaveRequestData = false, isSaveResponseData = false)
    public Result<String> test(@PathVariable String mode, @RequestBody ModelUpdateRequest body) {
        var s = prepare(mode, body);
        if (s.model().isBlank()) throw new BusinessException("请填写模型");
        if (probe(s, false).path("choices").path(0).path("message").path("content").asText("").isBlank())
            throw new BusinessException("模型未返回有效回答");
        return Result.success("连接成功");
    }

    private com.fasterxml.jackson.databind.JsonNode probe(Settings s, boolean list) {
        URI uri = endpoint(s);
        try {
            var request = HttpRequest.newBuilder(list ? uri.resolve("../models") : uri).timeout(Duration.ofSeconds(40));
            if (!s.key().isEmpty()) request.header("Authorization", "Bearer " + s.key());
            if (!list) {
                String json = mapper.writeValueAsString(Map.of("model", s.model(), "messages",
                        List.of(Map.of("role", "user", "content", "Reply OK")), "stream", false));
                request.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json));
            }
            var response = client.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) throw new BusinessException("模型服务返回 HTTP " + response.statusCode());
            return mapper.readTree(response.body());
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
            throw new BusinessException("无法连接模型或响应格式错误，请检查接口和服务状态");
        }
    }
}
