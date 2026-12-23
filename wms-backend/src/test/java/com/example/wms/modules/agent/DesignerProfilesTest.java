package com.example.wms.modules.agent;

import com.example.wms.exception.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.time.Clock;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DesignerProfilesTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final MockEnvironment env = new MockEnvironment()
            .withProperty("agent.settings.dir", "target/test-agent-settings/profiles")
            .withProperty("agent.designer.providers", "team=https://model.example/v1/chat/completions")
            .withProperty("agent.designer.users", "alice,bob")
            .withProperty("agent.designer.dictionary", "demo_items=zone,qty");

    @Test
    void isolatedUntilExpiry() throws Exception {
        var clock = mock(Clock.class);
        var profiles = new DesignerProfiles(env, clock);
        var request = new DesignerProfiles.ProfileRequest("team", "example", "private-token");
        profiles.save("alice", request);
        assertNull(profiles.current("bob"));
        assertEquals("example", profiles.describe("alice").model());
        assertFalse(mapper.writeValueAsString(profiles.describe("alice")).contains(request.key()));
        assertFalse(profiles.current("alice").toString().contains(request.key()));
        when(clock.millis()).thenReturn(28800000L);
        assertNull(profiles.current("alice"));
        profiles.save("alice", request);
        profiles.clear("alice");
        assertNull(profiles.current("alice"));
    }

    @Test
    void allowlistAndPurpose() {
        var service = new AgentService(mapper, env);
        assertThrows(BusinessException.class, () -> service.designer("eve"));
        var profiles = service.designer("alice");
        assertThrows(BusinessException.class, () -> profiles.save("alice",
                new DesignerProfiles.ProfileRequest("other", "example", "test")));
        profiles.save("alice", new DesignerProfiles.ProfileRequest("team", "example", "test"));
        assertThrows(IllegalStateException.class, () -> service.ask(AgentService.Mode.DESIGNER, "alice", "test", "", 0));
        assertTrue(service.enabled(AgentService.Mode.DESIGNER, "alice"));
        assertFalse(service.enabled(AgentService.Mode.COPILOT, "alice"));
        assertFalse(service.enabled(AgentService.Mode.DESIGNER, "bob"));
        assertEquals(List.of("zone", "qty"), profiles.fields("demo_items"));
        assertThrows(BusinessException.class, () -> profiles.fields("fts_sys_user"));
    }

    @Test
    void validatePlan() {
        String json = """
                {"sql":"SELECT qty FROM demo_items","columns":[{"field":"qty","columnName":"数量",
                "colorRules":[{"scope":"row","field":"qty","operator":"gt","valueType":"literal","value":"50","color":"#cc0000"}]}]}
                """;
        assertEquals("数量", MenuPlanResponse.parse(mapper, json).columns().getFirst().columnName());
        assertThrows(BusinessException.class, () -> MenuPlanResponse.parse(mapper, json.replace("#cc0000", "red")));
        assertThrows(BusinessException.class, () -> MenuPlanResponse.parse(mapper, json.replace("literal", "field")));
        assertThrows(BusinessException.class, () -> MenuPlanResponse.parse(mapper, json.replace("columnName", "dataSource")));
        assertThrows(IllegalStateException.class, () -> MenuPlanResponse.parse(mapper, json.replace("SELECT qty", "DELETE")));
    }
}
