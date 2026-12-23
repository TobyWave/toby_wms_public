package com.example.wms.modules.agent;

import com.example.wms.entity.SysMenu;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.example.wms.modules.system.service.LowCodeAccessService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.example.wms.modules.agent.AgentFilterController.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AgentFilterControllerTest {
    @Test
    void onlyAuthorizedMetadataReachesModel() throws Exception {
        var mapper = new ObjectMapper();
        var agent = mock(AgentService.class);
        var access = mock(LowCodeAccessService.class);
        var controller = new AgentFilterController(access, agent, mapper);
        var menu = new SysMenu();
        menu.setPageType("simple");
        menu.setSqlText("SELECT private_data FROM demo_items");
        var config = mapper.readValue("""
                {"layout":{"assistant":{"enabled":true,"description":"项目","fields":["zone","hidden"]}},
                 "columnList":[{"field":"zone","controlTypeCode":"ControlType_String","isSearchable":true},
                 {"field":"hidden","controlTypeCode":"ControlType_String","isHidden":true,"isSearchable":true},
                 {"field":"other","controlTypeCode":"ControlType_String","isSearchable":true}]}
                """, MenuConfigDO.class);
        when(agent.enabled(AgentService.Mode.COPILOT, "alice")).thenReturn(true);
        when(access.requireMenu(8L)).thenReturn(menu);
        when(access.readConfig(menu)).thenReturn(config);
        when(agent.proposeFilters(eq("alice"), eq("A"), anyString())).thenAnswer(call -> {
            String context = call.getArgument(2);
            assertTrue(context.contains("zone"));
            assertFalse(context.contains("hidden") || context.contains("other") || context.contains("private_data"));
            return """
                    {"filters":[{"field":"zone","operator":"eq","value":"A"}]}
                    """;
        });
        var request = new FilterRequest(8L, "A");
        assertEquals("A", controller.filters(() -> "alice", request).getData().filters().getFirst().value());
        config.getLayout().getAssistant().setEnabled(false);
        assertThrows(BusinessException.class, () -> controller.filters(() -> "alice", request));
        when(access.requireMenu(9L)).thenThrow(new BusinessException("denied"));
        assertThrows(BusinessException.class, () -> controller.filters(() -> "alice", new FilterRequest(9L, "B")));
        verify(agent, times(1)).proposeFilters(anyString(), anyString(), anyString());
    }

    @Test
    void staticSelectEnumsReachModelWithoutDynamicSql() throws Exception {
        var mapper = new ObjectMapper();
        var agent = mock(AgentService.class);
        var access = mock(LowCodeAccessService.class);
        var controller = new AgentFilterController(access, agent, mapper);
        var menu = new SysMenu();
        menu.setPageType("simple");
        menu.setSqlText("SELECT review_status FROM demo_items");
        var config = mapper.readValue("""
                {"layout":{"assistant":{"enabled":true,"description":"审核状态","fields":["review_status","zone","sqlSelect","dictSelect","fuzzySelect","hiddenSelect"]}},
                 "columnList":[
                   {"field":"review_status","columnName":"审核状态","controlTypeCode":"ControlType_Select","isSearchable":true,
                    "dataSource":"[{\\"value\\":\\"已审核\\",\\"label\\":\\"已审核\\"},{\\"value\\":\\"待审核\\",\\"label\\":\\"待审核\\"}]"},
                   {"field":"zone","columnName":"分组","controlTypeCode":"ControlType_String","isSearchable":true},
                   {"field":"sqlSelect","controlTypeCode":"ControlType_Select","isSearchable":true,
                    "dataSource":"SQL:SELECT id AS value, name AS label FROM secret_table"},
                   {"field":"dictSelect","controlTypeCode":"ControlType_Select","isSearchable":true,"dataSource":"DIC:12"},
                   {"field":"fuzzySelect","controlTypeCode":"ControlType_Select","isSearchable":true,"isFuzzySearchable":true,
                    "dataSource":"[{\\"value\\":\\"A\\",\\"label\\":\\"A\\"}]"},
                   {"field":"hiddenSelect","controlTypeCode":"ControlType_Select","isSearchable":true,"isHidden":true,
                    "dataSource":"[{\\"value\\":\\"B\\",\\"label\\":\\"B\\"}]"},
                   {"field":"otherSelect","controlTypeCode":"ControlType_Select","isSearchable":true,
                    "dataSource":"[{\\"value\\":\\"C\\",\\"label\\":\\"C\\"}]"}
                 ]}
                """, MenuConfigDO.class);
        when(agent.enabled(AgentService.Mode.COPILOT, "alice")).thenReturn(true);
        when(access.requireMenu(8L)).thenReturn(menu);
        when(access.readConfig(menu)).thenReturn(config);
        when(agent.proposeFilters(eq("alice"), eq("审核"), anyString())).thenAnswer(call -> {
            String context = call.getArgument(2);
            assertTrue(context.contains("review_status") && context.contains("已审核") && context.contains("待审核"));
            assertTrue(context.contains("zone"));
            assertFalse(context.contains("secret_table") || context.contains("SQL:") || context.contains("DIC:"));
            assertFalse(context.contains("sqlSelect") || context.contains("dictSelect") || context.contains("fuzzySelect")
                    || context.contains("hiddenSelect") || context.contains("otherSelect") || context.contains("review_status FROM"));
            return """
                    {"filters":[{"field":"review_status","operator":"eq","value":"已审核"}]}
                    """;
        });
        var result = controller.filters(() -> "alice", new FilterRequest(8L, "审核"));
        assertEquals("已审核", result.getData().filters().getFirst().value());
        verify(agent, times(1)).proposeFilters(anyString(), anyString(), anyString());
    }

    @Test
    void rejectWholeProposalOnAnyInvalidCondition() {
        var fields = Map.of("zone", new Field("zone", "分组", "eq"), "day", new Field("day", "日期", "date"));
        var valid = new Condition("zone", "eq", "A", null);
        for (var invalid : List.of(valid, new Condition("zone", "eq", "IN:A,B", null),
                new Condition("unknown", "eq", "B", null), new Condition("day", "eq", "1", null),
                new Condition("day", "date", "2026-02-30", "2026-03-01"),
                new Condition("day", "date", "2026-03-01", "2026-02-01"))) {
            assertThrows(BusinessException.class, () -> validate(new FilterResponse(List.of(valid, invalid)), fields));
        }
        assertFalse(validValueForZone(fields, "Fuzzy:test"));
        assertFalse(validValueForZone(fields, "IN:test"));
        assertThrows(BusinessException.class, () -> validate(new FilterResponse(List.of()), fields));
    }

    @Test
    void selectValueMustMatchStaticEnum() {
        var options = List.of(new Option("OVER", "已审核"), new Option("NEAR", "待审核"));
        var fields = Map.of(
                "review_status", new Field("review_status", "审核状态", "eq", options),
                "zone", new Field("zone", "分组", "eq"));
        var valid = new Condition("review_status", "eq", "OVER", null);
        assertEquals("OVER", validate(new FilterResponse(List.of(valid)), fields).filters().getFirst().value());
        for (var invalid : List.of(
                new Condition("review_status", "eq", "已审核", null),
                new Condition("review_status", "eq", "未知", null),
                new Condition("review_status", "contains", "OVER", null),
                new Condition("review_status", "eq", "OVER", "NEAR"))) {
            assertThrows(BusinessException.class, () -> validate(new FilterResponse(List.of(invalid)), fields));
            assertThrows(BusinessException.class,
                    () -> validate(new FilterResponse(List.of(new Condition("zone", "eq", "A", null), invalid)), fields));
        }
    }

    @Test
    void rejectUnsafeOrDynamicSelectSources() {
        var mapper = new ObjectMapper();
        assertEquals(List.of(new Option("已审核", "已审核")),
                staticSelectOptions(mapper, "[{\"value\":\"已审核\",\"label\":\"已审核\"}]"));
        assertNull(staticSelectOptions(mapper, "SQL:SELECT id AS value, name AS label FROM t"));
        assertNull(staticSelectOptions(mapper, "SELECT id AS value, name AS label FROM t"));
        assertNull(staticSelectOptions(mapper, "DIC:1"));
        assertNull(staticSelectOptions(mapper, "[]"));
        assertNull(staticSelectOptions(mapper, "[{\"value\":\"A\",\"label\":\"A\"}] trailing"));
        assertNull(staticSelectOptions(mapper, "[{\"value\":1,\"label\":\"A\"}]"));
        assertNull(staticSelectOptions(mapper, "[{\"value\":\"A\"}]"));
        assertNull(staticSelectOptions(mapper, "[{\"value\":\"\",\"label\":\"A\"}]"));
        assertNull(staticSelectOptions(mapper, "[{\"value\":\"A\",\"label\":\"\"}]"));
        assertNull(staticSelectOptions(mapper, "[{\"value\":\"Fuzzy:A\",\"label\":\"A\"}]"));
        assertNull(staticSelectOptions(mapper, "[{\"value\":\"IN:A\",\"label\":\"A\"}]"));
        assertNull(staticSelectOptions(mapper, "[{\"value\":\"A\\nB\",\"label\":\"A\"}]"));
        assertNull(staticSelectOptions(mapper, "[{\"value\":\"A\",\"label\":\"A\"},{\"value\":\"A\",\"label\":\"B\"}]"));
        String tooMany = IntStream.rangeClosed(1, 51)
                .mapToObj(i -> "{\"value\":\"v" + i + "\",\"label\":\"l" + i + "\"}")
                .collect(Collectors.joining(",", "[", "]"));
        assertNull(staticSelectOptions(mapper, tooMany));
        String fifty = IntStream.rangeClosed(1, 50)
                .mapToObj(i -> "{\"value\":\"v" + i + "\",\"label\":\"l" + i + "\"}")
                .collect(Collectors.joining(",", "[", "]"));
        assertEquals(50, staticSelectOptions(mapper, fifty).size());
    }

    @Test
    void skipInvalidSelectAndKeepCompatibleFieldConstructor() throws Exception {
        var mapper = new ObjectMapper();
        var agent = mock(AgentService.class);
        var access = mock(LowCodeAccessService.class);
        var controller = new AgentFilterController(access, agent, mapper);
        var menu = new SysMenu();
        menu.setPageType("simple");
        var onlyInvalidSelect = mapper.readValue("""
                {"layout":{"assistant":{"enabled":true,"fields":["review_status"]}},
                 "columnList":[{"field":"review_status","controlTypeCode":"ControlType_Select","isSearchable":true,
                   "dataSource":"SQL:SELECT 1"}]}
                """, MenuConfigDO.class);
        when(agent.enabled(AgentService.Mode.COPILOT, "alice")).thenReturn(true);
        when(access.requireMenu(8L)).thenReturn(menu);
        when(access.readConfig(menu)).thenReturn(onlyInvalidSelect);
        var denied = assertThrows(BusinessException.class,
                () -> controller.filters(() -> "alice", new FilterRequest(8L, "审核")));
        assertEquals("没有可用的授权筛选字段", denied.getMessage());
        verify(agent, never()).proposeFilters(anyString(), anyString(), anyString());

        var mixed = mapper.readValue("""
                {"layout":{"assistant":{"enabled":true,"fields":["zone","review_status"]}},
                 "columnList":[
                   {"field":"zone","controlTypeCode":"ControlType_String","isSearchable":true},
                   {"field":"review_status","controlTypeCode":"ControlType_Select","isSearchable":true,
                    "dataSource":"[{\\"value\\":\\"\\",\\"label\\":\\"空\\"}]"}
                 ]}
                """, MenuConfigDO.class);
        when(access.readConfig(menu)).thenReturn(mixed);
        when(agent.proposeFilters(eq("alice"), eq("A区"), anyString())).thenAnswer(call -> {
            String context = call.getArgument(2);
            assertTrue(context.contains("zone"));
            assertFalse(context.contains("review_status"));
            return """
                    {"filters":[{"field":"zone","operator":"eq","value":"A"}]}
                    """;
        });
        assertEquals("A", controller.filters(() -> "alice", new FilterRequest(8L, "A区")).getData().filters().getFirst().value());
        assertEquals(List.of(), new Field("zone", "分组", "eq").options());
    }

    private boolean validValueForZone(Map<String, Field> fields, String value) {
        try {
            validate(new FilterResponse(List.of(new Condition("zone", "eq", value, null))), fields);
            return true;
        } catch (BusinessException ex) {
            return false;
        }
    }
}
