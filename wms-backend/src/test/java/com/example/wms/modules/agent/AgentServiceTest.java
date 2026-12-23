package com.example.wms.modules.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class AgentServiceTest {
    @Test
    void onlyReadDrafts() {
        assertEquals("SELECT id FROM demo_items", AgentService.validatedDraft("```sql\nSELECT id FROM demo_items\n```"));
        for (String sql : new String[]{"DELETE FROM demo_items", "SELECT 1;", "SELECT 1; SELECT 2", "SELECT sleep(10)", "DROP TABLE demo_items"}) {
            assertThrows(IllegalStateException.class, () -> AgentService.validatedDraft(sql));
        }
    }

    @Test
    void separateProfilesAndCallLocalStub() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat", exchange -> {
            try (exchange) {
                var payload = new ObjectMapper().readTree(exchange.getRequestBody());
                if (!"test".equals(payload.path("model").asText()) ||
                        !"Bearer local".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                    exchange.sendResponseHeaders(400, -1);
                    return;
                }
                byte[] body = """
                        {"choices":[{"message":{"content":"请核实锁定状态"}}]}
                        """.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        try {
            var env = new MockEnvironment().withProperty("agent.copilot.url", "http://127.0.0.1:" + server.getAddress().getPort() + "/chat")
                    .withProperty("agent.copilot.key", "local").withProperty("agent.copilot.model", "test");
            env.setProperty("agent.settings.dir", "target/test-agent-settings/service");
            var service = new AgentService(new ObjectMapper(), env);
            assertFalse(service.enabled(AgentService.Mode.COPILOT, "alice"));
            env.setProperty("agent.copilot.users", "alice, bob");
            assertFalse(service.enabled(AgentService.Mode.DESIGNER, "alice"));
            assertThrows(IllegalArgumentException.class, () -> service.ask(AgentService.Mode.COPILOT, "eve", "查询", ""));
            assertEquals("请核实锁定状态", service.ask(AgentService.Mode.COPILOT, "bob", "查询", ""));
        } finally {
            server.stop(0);
        }
    }
}
