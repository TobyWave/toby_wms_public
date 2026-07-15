package com.example.wms.modules.system.service;

import com.example.wms.modules.system.dto.SqlWithParams;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SQL 注入回归测试。
 * 验证 buildDynamicSqlParametrized 参数化后，恶意输入不会被拼入 SQL 字符串。
 *
 * 注意：此测试在 Task 3 实现 buildDynamicSqlParametrized 前会编译失败（方法不存在），
 * 这是 TDD 红阶段，预期行为。
 */
class MenuServiceSqlInjectionTest {

    private MenuService newMenuService() throws Exception {
        return MenuService.class.getDeclaredConstructor().newInstance();
    }

    @Test
    void fuzzyQuery_shouldNotConcatenateValue() throws Exception {
        MenuService service = newMenuService();
        Map<String, Object> params = new HashMap<>();
        params.put("name", "Fuzzy:' OR '1'='1");

        Method m = MenuService.class.getDeclaredMethod("buildDynamicSqlParametrized", String.class, Map.class);
        m.setAccessible(true);
        SqlWithParams result = (SqlWithParams) m.invoke(service, "SELECT * FROM t WHERE 1=1 ${params}", params);

        assertFalse(result.getSql().contains(" OR "), "SQL 不应包含 OR 注入片段");
        assertFalse(result.getSql().contains("'1'='1"), "SQL 不应包含引号注入片段");
        assertTrue(result.getParams().values().stream()
            .anyMatch(v -> v.toString().contains("' OR '1'='1")),
            "恶意值应作为参数传入而非拼入 SQL");
    }

    @Test
    void exactQuery_shouldNotConcatenateValue() throws Exception {
        MenuService service = newMenuService();
        Map<String, Object> params = new HashMap<>();
        params.put("code", "x'; DROP TABLE t;--");

        Method m = MenuService.class.getDeclaredMethod("buildDynamicSqlParametrized", String.class, Map.class);
        m.setAccessible(true);
        SqlWithParams result = (SqlWithParams) m.invoke(service, "SELECT * FROM t WHERE 1=1 ${params}", params);

        assertFalse(result.getSql().contains("DROP TABLE"), "SQL 不应包含 DROP 注入");
        assertFalse(result.getSql().contains(";--"), "SQL 不应包含注释注入");
    }

    @Test
    void inQuery_shouldNotConcatenateValues() throws Exception {
        MenuService service = newMenuService();
        Map<String, Object> params = new HashMap<>();
        params.put("status", "IN:a'),('b'),('c");

        Method m = MenuService.class.getDeclaredMethod("buildDynamicSqlParametrized", String.class, Map.class);
        m.setAccessible(true);
        SqlWithParams result = (SqlWithParams) m.invoke(service, "SELECT * FROM t WHERE 1=1 ${params}", params);

        assertFalse(result.getSql().contains("'),('"), "SQL 不应包含括号引号注入");
    }
}
