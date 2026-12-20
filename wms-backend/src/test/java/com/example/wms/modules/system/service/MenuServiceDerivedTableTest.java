package com.example.wms.modules.system.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MenuServiceDerivedTableTest {

    private String wrap(String sql) {
        return DerivedTableSql.wrapAsDerivedTable(sql);
    }

    @Test
    @DisplayName("简单SELECT无ORDER BY：正确包装不剥离")
    void testSimpleSelectNoOrderBy() throws Exception {
        String sql = "SELECT id, name FROM users WHERE status = 1";
        String expected = "SELECT * FROM (SELECT id, name FROM users WHERE status = 1) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("含外层ORDER BY：剥离后包装")
    void testOuterOrderByStripped() throws Exception {
        String sql = "SELECT id, name FROM users WHERE status = 1 ORDER BY name DESC";
        String expected = "SELECT * FROM (SELECT id, name FROM users WHERE status = 1) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("外层ORDER BY结尾有分号/空白：剥离干净")
    void testOuterOrderByTrailingSpaces() throws Exception {
        String sql = "SELECT id FROM users ORDER BY id   ";
        String expected = "SELECT * FROM (SELECT id FROM users) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("子查询内ORDER BY无外层ORDER BY：子查询ORDER BY保留")
    void testSubqueryOrderByPreserved() throws Exception {
        String sql = "SELECT * FROM (SELECT id, name FROM users ORDER BY id LIMIT 10) t WHERE id > 0";
        String expected = "SELECT * FROM (SELECT * FROM (SELECT id, name FROM users ORDER BY id LIMIT 10) t WHERE id > 0) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("外层和子查询都有ORDER BY：只剥离外层")
    void testOnlyOuterOrderByStripped() throws Exception {
        String sql = "SELECT * FROM (SELECT id, name FROM users ORDER BY id LIMIT 10) t ORDER BY name";
        String expected = "SELECT * FROM (SELECT * FROM (SELECT id, name FROM users ORDER BY id LIMIT 10) t) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("字符串字面量含ORDER BY：不误伤")
    void testStringLiteralOrderBy() throws Exception {
        String sql = "SELECT id, 'ORDER BY foo' AS x FROM users WHERE id = 1";
        String expected = "SELECT * FROM (SELECT id, 'ORDER BY foo' AS x FROM users WHERE id = 1) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("大小写混用Order By：正确识别剥离")
    void testCaseInsensitiveOrderBy() throws Exception {
        String sql = "SELECT id FROM users Order By id";
        String expected = "SELECT * FROM (SELECT id FROM users) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("幂等：已是包装形式不再二次包装")
    void testIdempotent() throws Exception {
        String sql = "SELECT * FROM (SELECT id FROM users) AS _wms_t";
        String expected = "SELECT * FROM (SELECT id FROM users) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("空SQL：原样返回null或blank")
    void testNullAndBlank() throws Exception {
        assertEquals(null, wrap(null));
        assertEquals("   ", wrap("   "));
    }

    @Test
    @DisplayName("JOIN场景包装：外层列名空间单一")
    void testJoinScenarioWrapped() throws Exception {
        String sql = "SELECT l.bomid, l.locationid FROM location l LEFT JOIN containerinfo c ON l.containerid = c.containerid ORDER BY l.locationnumber";
        String expected = "SELECT * FROM (SELECT l.bomid, l.locationid FROM location l LEFT JOIN containerinfo c ON l.containerid = c.containerid) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("反引号列名含order：不误伤")
    void testBacktickOrderColumn() throws Exception {
        String sql = "SELECT `order` FROM tasks";
        String expected = "SELECT * FROM (SELECT `order` FROM tasks) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("全小写order by：大小写不敏感正确剥离")
    void testLowercaseOrderBy() throws Exception {
        String sql = "select id from users order by id";
        String expected = "SELECT * FROM (select id from users) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("C1回归：appendWhereConditions 对包装形态SQL不误命中内层WHERE")
    void testAppendWhereOnWrappedSql() throws Exception {
        MenuService service = new MenuService();
        Method method = MenuService.class.getDeclaredMethod("appendWhereConditions", String.class, java.util.Map.class);
        method.setAccessible(true);

        // 包装形态：内层有 WHERE，外层（包装层）无 WHERE
        String wrappedSql = "SELECT * FROM (SELECT id, name FROM users WHERE status = 1) AS _wms_t";
        java.util.Map<String, Object> params = new java.util.HashMap<>();
        params.put("name", "test");

        String result = (String) method.invoke(service, wrappedSql, params);

        // 期望：外层末尾加 WHERE（不是 AND），产出合法 SQL
        String expected = "SELECT * FROM (SELECT id, name FROM users WHERE status = 1) AS _wms_t WHERE name = 'test'";
        assertEquals(expected, result);
    }

    @Test
    @DisplayName("C1回归：buildDynamicSql 对包装形态SQL不误命中内层WHERE")
    void testBuildDynamicSqlOnWrappedSql() throws Exception {
        MenuService service = new MenuService();
        Method method = MenuService.class.getDeclaredMethod("buildDynamicSql", String.class, java.util.Map.class);
        method.setAccessible(true);

        // 包装形态：内层有 WHERE，外层（包装层）无 WHERE，且无 ${params} 占位符
        String wrappedSql = "SELECT * FROM (SELECT id, name FROM users WHERE status = 1) AS _wms_t";
        java.util.Map<String, Object> params = new java.util.HashMap<>();
        params.put("name", "test");

        String result = (String) method.invoke(service, wrappedSql, params);

        // 期望：走"末尾添加 WHERE"分支（不是误在内层 WHERE 后加 AND），产出合法 SQL
        String expected = "SELECT * FROM (SELECT id, name FROM users WHERE status = 1) AS _wms_t WHERE name = 'test'";
        assertEquals(expected, result);
    }

    @Test
    @DisplayName("New-1：外层 ORDER BY 带 LIMIT，剥离 ORDER BY 时保留 LIMIT")
    void testOuterOrderByWithLimitPreserved() throws Exception {
        String sql = "SELECT id, name FROM users WHERE status = 1 ORDER BY id DESC LIMIT 10";
        // 剥离 ORDER BY 后 LIMIT 被保留，拼在截断 SQL 末尾（内层有 LIMIT 时语义为 Top-N，合法）
        String expected = "SELECT * FROM (SELECT id, name FROM users WHERE status = 1 LIMIT 10) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("New-1：外层 ORDER BY 带 LIMIT OFFSET，剥离后保留完整 LIMIT 子句")
    void testOuterOrderByWithLimitOffsetPreserved() throws Exception {
        String sql = "SELECT id FROM users ORDER BY id LIMIT 5 OFFSET 20";
        String expected = "SELECT * FROM (SELECT id FROM users LIMIT 5 OFFSET 20) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("New-1：外层 ORDER BY 带 MySQL LIMIT m,n 语法，剥离后保留")
    void testOuterOrderByWithMySQLLimitComma() throws Exception {
        String sql = "SELECT id FROM users ORDER BY id LIMIT 20, 10";
        String expected = "SELECT * FROM (SELECT id FROM users LIMIT 20, 10) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }

    @Test
    @DisplayName("New-1：外层 ORDER BY 不带 LIMIT，剥离后无 LIMIT（行为不变）")
    void testOuterOrderByWithoutLimitUnchanged() throws Exception {
        String sql = "SELECT id FROM users ORDER BY id DESC";
        String expected = "SELECT * FROM (SELECT id FROM users) AS _wms_t";
        assertEquals(expected, wrap(sql));
    }
}
