package com.example.wms.modules.agent;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.common.WmsTables;
import com.example.wms.entity.SysMenu;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.DynamicQueryRequest;
import com.example.wms.modules.system.dto.config.*;
import com.example.wms.modules.system.service.LowCodeAccessService;
import com.example.wms.modules.system.service.MenuService;
import com.example.wms.modules.system.service.DynamicDmlExecutor;
import com.example.wms.modules.system.service.DynamicSqlBinder;
import org.springframework.test.util.ReflectionTestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AgentActionServiceTest {
    private final LowCodeAccessService access = mock(LowCodeAccessService.class);
    private final MenuService menus = mock(MenuService.class);
    private final SysMenu menu = new SysMenu();
    private final ButtonConfigDO button = new ButtonConfigDO();
    private final AgentActionService.PreviewRequest input = new AgentActionService.PreviewRequest(8L, "review", 7L);
    private JdbcTemplate jdbc;
    private TransactionTemplate tx;
    private AgentActionService service;
    private int affected = 1;

    @BeforeEach
    void setup() {
        var db = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        jdbc = new JdbcTemplate(db);
        tx = new TransactionTemplate(new DataSourceTransactionManager(db));
        jdbc.execute("CREATE TABLE " + WmsTables.MENU + " (id BIGINT PRIMARY KEY)");
        jdbc.execute("INSERT INTO " + WmsTables.MENU + " VALUES (8)");
        jdbc.execute("CREATE TABLE demo_items(id BIGINT PRIMARY KEY, review_flag INT, locked INT, update_time INT)");
        jdbc.execute("INSERT INTO demo_items VALUES (7,0,0,1)");
        var agent = mock(AgentService.class);
        when(agent.enabled(AgentService.Mode.COPILOT, "alice")).thenReturn(true);
        service = new AgentActionService(agent, access, menus, jdbc, "item-list:review:demo_items:review_flag:locked");
        menu.setId(8L);
        menu.setPageName("项目");
        menu.setPageType("simple");
        menu.setMenuCode("item-list");
        menu.setTableName("demo_items");
        menu.setStatus(1);
        var config = new MenuConfigDO();
        var id = new ColumnConfigDO();
        id.setField("id");
        id.setIsPrimaryKey(true);
        config.setColumnList(List.of(id));
        button.setButtonCode("review");
        button.setButtonName("待复核");
        button.setTypeCode("ButtonType_OperationButton");
        button.setButtonConfigType("sql");
        button.setSelectionMode("single");
        button.setSqlText("UPDATE demo_items SET review_flag = 1 WHERE id = #{id}");
        when(access.requireMenu(8L)).thenReturn(menu);
        when(access.readConfig(menu)).thenReturn(config);
        when(access.requireButton(menu, "review", null, null)).thenReturn(button);
        when(menus.queryDynamicData(any())).thenAnswer(invocation -> {
            DynamicQueryRequest request = invocation.getArgument(0);
            assertEquals(Map.of("id", 7L), request.getParams());
            var page = new Page<Map<String, Object>>(1, 1, 1);
            if (request.getButtonCode() == null) page.setRecords(List.of(Map.of("id", 7L)));
            else {
                assertEquals("review", request.getButtonCode());
                jdbc.update("UPDATE demo_items SET review_flag=1 WHERE id=?", request.getParams().get("id"));
                page.setTotal(affected);
            }
            return page;
        });
    }

    private String preview() { return service.preview("alice", input).ticket(); }
    private void confirm(String ticket) { tx.executeWithoutResult(s -> service.confirm("alice", ticket)); }
    private int flag() { return jdbc.queryForObject("SELECT review_flag FROM demo_items", Integer.class); }

    @Test
    void realMenuQueryAndButtonExecution() {
        var engine = new MenuService();
        ReflectionTestUtils.setField(engine, "jdbcTemplate", jdbc);
        ReflectionTestUtils.setField(engine, "lowCodeAccessService", access);
        ReflectionTestUtils.setField(engine, "dynamicSqlBinder", new DynamicSqlBinder());
        ReflectionTestUtils.setField(engine, "dynamicDmlExecutor", new DynamicDmlExecutor(jdbc));
        ReflectionTestUtils.setField(engine, "objectMapper", new com.fasterxml.jackson.databind.ObjectMapper());
        var agent = mock(AgentService.class);
        when(agent.enabled(AgentService.Mode.COPILOT, "alice")).thenReturn(true);
        service = new AgentActionService(agent, access, engine, jdbc, "item-list:review:demo_items:review_flag:locked");
        menu.setConfigJson("{}");
        menu.setSqlText("SELECT id, review_flag FROM demo_items WHERE id > 10");
        when(access.resolveSql(button)).thenReturn(button.getSqlText());
        var columns = access.readConfig(menu).getColumnList();
        when(access.columnsForScope(any(), isNull(), isNull())).thenReturn(columns);
        assertThrows(BusinessException.class, this::preview);
        menu.setSqlText("SELECT id, review_flag FROM demo_items");
        confirm(preview());
        assertEquals(1, flag());
    }

    @Test
    void onlyLastTicketForSameUserCanRunOnce() {
        assertEquals(1, service.options("alice", 8L).size());
        var old = preview();
        var ticket = preview();
        assertEquals(0, flag());
        assertThrows(BusinessException.class, () -> service.confirm("bob", ticket));
        assertThrows(BusinessException.class, () -> confirm(old));
        confirm(ticket);
        assertEquals(1, flag());
        assertThrows(BusinessException.class, () -> confirm(ticket));
        assertThrows(BusinessException.class, this::preview);
    }

    @Test
    void rejectChangesAndLocks() {
        var first = preview();
        jdbc.update("UPDATE demo_items SET update_time=2");
        assertThrows(BusinessException.class, () -> confirm(first));
        var second = preview();
        jdbc.update("UPDATE demo_items SET locked=1");
        assertThrows(BusinessException.class, () -> confirm(second));
        assertEquals(0, flag());
    }

    @Test
    void revisionAndPermissionAreRechecked() {
        var first = preview();
        menu.setConfigJson("{}");
        assertThrows(BusinessException.class, () -> confirm(first));
        var second = preview();
        when(access.requireButton(menu, "review", null, null)).thenThrow(new BusinessException("denied"));
        assertThrows(BusinessException.class, () -> confirm(second));
        assertTrue(service.options("alice", 8L).isEmpty());
        assertEquals(0, flag());
    }

    @Test
    void noOtherSqlOrProcedure() {
        button.setButtonConfigType("procedure");
        assertThrows(BusinessException.class, this::preview);
        button.setButtonConfigType("sql");
        button.setSqlText("UPDATE demo_items SET review_flag=1 WHERE id=#{id} OR 1=1");
        assertThrows(BusinessException.class, this::preview);
    }

    @Test
    void unexpectedAffectedCountRollsBackAndConsumesTicket() {
        var ticket = preview();
        affected = 2;
        assertThrows(BusinessException.class, () -> confirm(ticket));
        assertEquals(0, flag());
        assertThrows(BusinessException.class, () -> confirm(ticket));
    }
}
