package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import com.example.wms.modules.system.dto.MenuResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 验证最终用户菜单树接口（/user/tree、/tree/i18n）不再下发 sqlText / configJson / i18nJson，
 * 防止业务 SQL 暴露给前端用户。
 *
 * 覆盖 buildMenuItemSafe（单节点）与 buildMenuTreeSafe（递归树）两条安全路径。
 */
class MenuServiceSafeBuildTest {

    private MenuService newMenuService() throws Exception {
        MenuService service = MenuService.class.getDeclaredConstructor().newInstance();
        // 注入真实的 ObjectMapper，使 i18nJson 解析逻辑可执行（生产环境由 Spring 注入）
        Field om = MenuService.class.getDeclaredField("objectMapper");
        om.setAccessible(true);
        om.set(service, new ObjectMapper());
        return service;
    }

    private SysMenu sampleMenu(Long id, Long parentId, String pageName) {
        SysMenu m = new SysMenu();
        m.setId(id);
        m.setParentId(parentId);
        m.setPageName(pageName);
        m.setIcon("icon-" + id);
        m.setTypeCode("MENU");
        m.setMenuPositionCode("SIDEBAR");
        m.setSortNumber(1);
        m.setUrl("/url-" + id);
        m.setLinkType("INNER");
        m.setTableName("t_" + id);
        m.setPageType("LIST");
        m.setStatus(1);
        // 这三个字段是安全版必须屏蔽的
        m.setSqlText("SELECT * FROM secret_table WHERE id=" + id);
        m.setConfigJson("{\"columns\":[\"secret\"]}");
        m.setI18nJson("{\"menuName\":{\"zh-CN\":\"" + pageName + "-中文\"}}");
        return m;
    }

    @Test
    void buildMenuItemSafe_shouldOmitSqlAndConfigAndI18nJson() throws Exception {
        MenuService service = newMenuService();
        SysMenu menu = sampleMenu(10L, 0L, "TestPage");

        Method m = MenuService.class.getDeclaredMethod(
                "buildMenuItemSafe", SysMenu.class, String.class, boolean.class);
        m.setAccessible(true);
        MenuResponse response = (MenuResponse) m.invoke(service, menu, "zh-CN", true);

        // 必须为 null（@JsonInclude.NON_NULL 会进一步在序列化时省略）
        assertNull(response.getSqlText(), "sqlText 不应下发");
        assertNull(response.getConfigJson(), "configJson 不应下发");
        assertNull(response.getI18nJson(), "i18nJson 不应下发");

        // 渲染侧边栏必需的字段仍应保留
        assertEquals(10L, response.getId());
        assertEquals("TestPage-中文", response.getPageName(), "多语言菜单名应被解析保留");
        assertEquals("icon-10", response.getIcon());
        assertEquals("/url-10", response.getUrl());
        assertEquals("t_10", response.getTableName());
        assertEquals(1, response.getStatus());
    }

    @Test
    void buildMenuTreeSafe_shouldOmitSecretsRecursively() throws Exception {
        MenuService service = newMenuService();
        SysMenu parent = sampleMenu(1L, 0L, "Parent");
        SysMenu child = sampleMenu(2L, 1L, "Child");
        List<SysMenu> menus = List.of(parent, child);

        Method m = MenuService.class.getDeclaredMethod(
                "buildMenuTreeSafe", List.class, Long.class, String.class);
        m.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<MenuResponse> tree = (List<MenuResponse>) m.invoke(service, menus, 0L, "zh-CN");

        assertEquals(1, tree.size(), "应仅有一个根节点");
        MenuResponse root = tree.get(0);
        assertEquals(1L, root.getId());
        assertNull(root.getSqlText(), "根节点 sqlText 不应下发");
        assertNull(root.getConfigJson(), "根节点 configJson 不应下发");
        assertNull(root.getI18nJson(), "根节点 i18nJson 不应下发");
        assertNotNull(root.getChildren(), "根节点应有 children");
        assertEquals(1, root.getChildren().size(), "应有 1 个子节点");

        MenuResponse childResp = root.getChildren().get(0);
        assertEquals(2L, childResp.getId());
        assertNull(childResp.getSqlText(), "子节点 sqlText 不应下发（递归）");
        assertNull(childResp.getConfigJson(), "子节点 configJson 不应下发（递归）");
        assertNull(childResp.getI18nJson(), "子节点 i18nJson 不应下发（递归）");
        assertEquals("Child-中文", childResp.getPageName(), "子节点多语言菜单名应保留");
    }

    @Test
    void buildMenuItemSafe_jsonSerializationOmitsSecrets() throws Exception {
        MenuService service = newMenuService();
        SysMenu menu = sampleMenu(99L, 0L, "Secret");

        Method m = MenuService.class.getDeclaredMethod(
                "buildMenuItemSafe", SysMenu.class, String.class, boolean.class);
        m.setAccessible(true);
        MenuResponse response = (MenuResponse) m.invoke(service, menu, "zh-CN", true);

        String json = new ObjectMapper().writeValueAsString(response);
        assertFalse(json.contains("sqlText"), "JSON 不应包含 sqlText 字段: " + json);
        assertFalse(json.contains("configJson"), "JSON 不应包含 configJson 字段: " + json);
        assertFalse(json.contains("i18nJson"), "JSON 不应包含 i18nJson 字段: " + json);
        assertFalse(json.contains("secret_table"), "JSON 不应泄露 SQL 内容: " + json);
    }
}
