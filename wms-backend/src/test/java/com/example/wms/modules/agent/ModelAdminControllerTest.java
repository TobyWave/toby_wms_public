package com.example.wms.modules.agent;

import com.example.wms.exception.BusinessException;
import com.example.wms.modules.agent.ModelAdminController.ModelUpdateRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModelAdminControllerTest {
    @TempDir Path dir;

    private ModelUpdateRequest request(String url, String revision, String key, boolean enabled) {
        return new ModelUpdateRequest(enabled, "local", url, "demo", List.of("alice"),
                List.of("ROLE_TEAM"), key, false, revision);
    }

    @Test
    void probesAndLiveSettings() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/", exchange -> {
            try (exchange) {
                if (!"Bearer test-only".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                    exchange.sendResponseHeaders(403, -1);
                    return;
                }
                String result = switch (exchange.getRequestMethod() + " " + exchange.getRequestURI()) {
                    case "GET /v1/models" -> """
                            {"data":[{"id":"demo"}]}
                            """;
                    case "POST /v1/chat/completions" -> """
                            {"choices":[{"message":{"content":"OK"}}]}
                            """;
                    default -> "{}";
                };
                exchange.sendResponseHeaders(200, result.length());
                exchange.getResponseBody().write(result.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/chat/completions";
            var mapper = new ObjectMapper();
            var env = new MockEnvironment().withProperty("agent.settings.dir", dir.toString());
            var service = new AgentService(mapper, env);
            var controller = new ModelAdminController(service, mapper);
            var input = request(url, "env", "test-only", true);
            assertEquals(List.of("demo"), controller.models("copilot", input).getData());
            var saved = controller.save("copilot", input).getData();
            assertTrue(saved.hasKey());
            assertFalse(mapper.writeValueAsString(saved).contains("test-only"));
            assertThrows(BusinessException.class, () -> controller.save("copilot", input));
            assertEquals(200, controller.test("copilot", request(url, saved.revision(), "", true)).getCode());
            assertEquals("OK", service.ask(AgentService.Mode.COPILOT, "alice", "hello", ""));
            assertFalse(service.enabled(AgentService.Mode.DESIGNER, "alice"));
            assertFalse(service.enabled(AgentService.Mode.COPILOT, "bob"));
            SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("bob", "", "ROLE_TEAM"));
            assertTrue(service.enabled(AgentService.Mode.COPILOT, "bob"));
            assertThrows(BusinessException.class, () -> controller.save("designer", request("http://localhost/", "env", "", true)));
            var changed = controller.save("copilot", request(url.replace("v1", "v2"), saved.revision(), "", true));
            controller.save("copilot", request("http://offline.invalid/chat/completions",
                    changed.getData().revision(), "", false));
            assertFalse(changed.getData().hasKey());
            assertFalse(service.enabled(AgentService.Mode.COPILOT, "alice"));
            assertFalse(new AgentService(mapper, env).enabled(AgentService.Mode.COPILOT, "bob"));
        } finally {
            SecurityContextHolder.clearContext();
            server.stop(0);
        }
    }
}
