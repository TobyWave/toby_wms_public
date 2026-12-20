package com.example.wms.utils;

import com.example.wms.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqlSafetyValidatorTest {

    @Test
    void allowsAuditColumnNames() {
        SqlSafetyValidator.assertButtonScript(List.of(
                "SELECT create_time, create_by, update_time, update_by FROM t"));
        SqlSafetyValidator.assertButtonScript(List.of(
                "UPDATE t SET create_time = :create_time, update_by = :update_by WHERE id = :id"));
    }

    @Test
    void rejectsMultiStatementDdl() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> SqlSafetyValidator.assertButtonScript(SqlSafetyValidator.splitStatements(
                        "SELECT * FROM t; DROP TABLE t")));
        assertMessageContains(ex, "按钮脚本只允许SELECT/INSERT/UPDATE/DELETE", "DROP TABLE");
    }

    @Test
    void rejectsFileAndDelayConstructs() {
        BusinessException intoTableEx = assertThrows(BusinessException.class,
                () -> SqlSafetyValidator.assertSingleReadSelect("SELECT * INTO t_backup FROM t"));
        assertMessageContains(intoTableEx, "不允许使用INTO导出", "INTO table");

        BusinessException outfileEx = assertThrows(BusinessException.class,
                () -> SqlSafetyValidator.assertSingleReadSelect("SELECT 1 INTO OUTFILE '/tmp/x'"));
        assertMessageContainsAny(outfileEx, List.of("不允许使用INTO导出", "SQL语句无法解析"), "INTO OUTFILE");

        BusinessException dumpfileEx = assertThrows(BusinessException.class,
                () -> SqlSafetyValidator.assertSingleReadSelect("SELECT 1 INTO DUMPFILE '/tmp/x'"));
        assertMessageContainsAny(dumpfileEx, List.of("不允许使用INTO导出", "SQL语句无法解析"), "INTO DUMPFILE");

        BusinessException loadDataEx = assertThrows(BusinessException.class,
                () -> SqlSafetyValidator.assertSingleReadSelect("LOAD DATA INFILE '/tmp/x' INTO TABLE t"));
        assertMessageContainsAny(loadDataEx, List.of("只允许SELECT查询", "SQL语句无法解析"), "LOAD DATA");

        BusinessException loadFileEx = assertThrows(BusinessException.class,
                () -> SqlSafetyValidator.assertSingleReadSelect("SELECT LOAD_FILE('/etc/passwd')"));
        assertMessageContains(loadFileEx, "不允许使用函数LOAD_FILE", "LOAD_FILE");

        BusinessException sleepEx = assertThrows(BusinessException.class,
                () -> SqlSafetyValidator.assertSingleReadSelect("SELECT SLEEP(5)"));
        assertMessageContains(sleepEx, "不允许使用函数SLEEP", "SLEEP");

        BusinessException benchmarkEx = assertThrows(BusinessException.class,
                () -> SqlSafetyValidator.assertSingleReadSelect("SELECT BENCHMARK(10, MD5('a'))"));
        assertMessageContains(benchmarkEx, "不允许使用函数BENCHMARK", "BENCHMARK");
    }

    @Test
    void previewRejectsUnionAndInformationSchema() {
        BusinessException unionEx = assertThrows(BusinessException.class,
                () -> SqlSafetyValidator.assertSingleReadSelect(
                        "SELECT create_time FROM t UNION SELECT update_by FROM t"));
        assertMessageContains(unionEx, "不允许使用UNION", "UNION");

        BusinessException infoSchemaEx = assertThrows(BusinessException.class,
                () -> SqlSafetyValidator.assertSingleReadSelect(
                        "SELECT table_name FROM information_schema.tables"));
        assertMessageContains(infoSchemaEx, "不允许访问INFORMATION_SCHEMA", "INFORMATION_SCHEMA");

        SqlSafetyValidator.assertSavedMenuSelect(
                "SELECT create_time FROM t UNION SELECT update_by FROM t2");
    }

    @Test
    void semicolonInsideStringDoesNotSplit() {
        String sql = "UPDATE t SET name = 'a;b' WHERE id = :id";
        List<String> parts = SqlSafetyValidator.splitStatements(sql);
        assertEquals(1, parts.size());
        SqlSafetyValidator.assertButtonScript(parts);
    }

    @Test
    void hashPlaceholderOnSameLineSplitsMultiStatements() {
        String sql = "UPDATE t SET name = #{name} WHERE id = #{id}; DELETE FROM t2 WHERE id = #{id}";
        List<String> parts = SqlSafetyValidator.splitStatements(sql);
        assertEquals(2, parts.size());
        assertTrue(parts.get(0).startsWith("UPDATE t"));
        assertTrue(parts.get(1).startsWith("DELETE FROM t2"));
        SqlSafetyValidator.assertButtonScript(parts);
    }

    @Test
    void mysqlHashLineCommentDoesNotSplitOnSemicolon() {
        String sql = "SELECT id, name FROM t # comment with ; semicolon\nWHERE id = #{id}";
        List<String> parts = SqlSafetyValidator.splitStatements(sql);
        assertEquals(1, parts.size());
        SqlSafetyValidator.assertSingleReadSelect(sql);
    }

    @Test
    void rejectsMysqlConditionalCommentsEverywhere() {
        List<String> payloads = List.of(
                "SELECT /*! 1 */ FROM t",
                "SELECT /*!50000 SLEEP(1) */ FROM t",
                "SELECT * FROM t /*!50000 UNION SELECT * FROM t */",
                "UPDATE t SET name = 'ok' /*!50000 , role = 'admin' */ WHERE id = #{id}"
        );
        for (String payload : payloads) {
            BusinessException splitEx = assertThrows(BusinessException.class,
                    () -> SqlSafetyValidator.splitStatements(payload), payload);
            assertMessageContains(splitEx, "不允许使用MySQL条件注释", payload);

            BusinessException scriptEx = assertThrows(BusinessException.class,
                    () -> SqlSafetyValidator.assertButtonScript(List.of(payload)), payload);
            assertMessageContains(scriptEx, "不允许使用MySQL条件注释", payload);
        }
        // 单引号字符串字面量中出现条件注释文本不属于SQL注释，应允许
        SqlSafetyValidator.assertSingleReadSelect("SELECT '/*!50000 literal */' AS note FROM t");
    }

    @Test
    void rejectsDangerConstructsInSubqueryCteAndUnionArms() {
        Map<String, String> expectedRuleBySql = new LinkedHashMap<>();
        // Subquery
        expectedRuleBySql.put("SELECT * FROM (SELECT * INTO t_out FROM t) sub", "不允许使用INTO导出");
        expectedRuleBySql.put("SELECT * FROM (SELECT LOAD_FILE('/etc/passwd') AS f) sub", "不允许使用函数LOAD_FILE");
        expectedRuleBySql.put("SELECT * FROM t WHERE EXISTS (SELECT SLEEP(2))", "不允许使用函数SLEEP");
        expectedRuleBySql.put("SELECT * FROM t WHERE id = (SELECT BENCHMARK(100, MD5('a')))", "不允许使用函数BENCHMARK");
        expectedRuleBySql.put("SELECT * FROM (SELECT table_name FROM information_schema.tables) sub", "不允许访问INFORMATION_SCHEMA");
        expectedRuleBySql.put("SELECT * FROM (SELECT user FROM mysql.user) sub", "不允许访问MYSQL系统库");
        expectedRuleBySql.put("SELECT * FROM (SELECT * FROM `mysql`.`db`) sub", "不允许访问MYSQL系统库");
        expectedRuleBySql.put("SELECT * FROM (SELECT * FROM performance_schema.threads) sub", "不允许访问PERFORMANCE_SCHEMA");
        // CTE
        expectedRuleBySql.put("WITH c AS (SELECT * INTO t_out FROM t) SELECT * FROM c", "不允许使用INTO导出");
        expectedRuleBySql.put("WITH c AS (SELECT LOAD_FILE('/etc/passwd') AS f) SELECT * FROM c", "不允许使用函数LOAD_FILE");
        expectedRuleBySql.put("WITH c AS (SELECT SLEEP(3) AS s) SELECT * FROM c", "不允许使用函数SLEEP");
        expectedRuleBySql.put("WITH c AS (SELECT BENCHMARK(10, MD5('x')) AS b) SELECT * FROM c", "不允许使用函数BENCHMARK");
        expectedRuleBySql.put("WITH c AS (SELECT table_name FROM INFORMATION_SCHEMA.TABLES) SELECT * FROM c", "不允许访问INFORMATION_SCHEMA");
        expectedRuleBySql.put("WITH c AS (SELECT user FROM mysql.user) SELECT * FROM c", "不允许访问MYSQL系统库");
        expectedRuleBySql.put("WITH c AS (SELECT * FROM performance_schema.events_statements_current) SELECT * FROM c", "不允许访问PERFORMANCE_SCHEMA");
        // UNION arms
        expectedRuleBySql.put("SELECT id FROM t UNION SELECT * INTO t_out FROM t", "不允许使用INTO导出");
        expectedRuleBySql.put("SELECT id FROM t UNION SELECT LOAD_FILE('/etc/passwd')", "不允许使用函数LOAD_FILE");
        expectedRuleBySql.put("SELECT id FROM t UNION SELECT SLEEP(1)", "不允许使用函数SLEEP");
        expectedRuleBySql.put("SELECT id FROM t UNION SELECT BENCHMARK(5, MD5('a'))", "不允许使用函数BENCHMARK");
        expectedRuleBySql.put("SELECT id FROM t UNION SELECT table_name FROM information_schema.tables", "不允许访问INFORMATION_SCHEMA");
        expectedRuleBySql.put("SELECT id FROM t UNION SELECT user FROM mysql.user", "不允许访问MYSQL系统库");
        expectedRuleBySql.put("SELECT id FROM t UNION SELECT object_name FROM performance_schema.table_io_waits_summary_by_table", "不允许访问PERFORMANCE_SCHEMA");

        for (Map.Entry<String, String> entry : expectedRuleBySql.entrySet()) {
            String sql = entry.getKey();
            String expectedRule = entry.getValue();
            BusinessException selectEx = assertThrows(BusinessException.class,
                    () -> SqlSafetyValidator.assertSavedMenuSelect(sql), sql);
            assertMessageContains(selectEx, expectedRule, sql);

            BusinessException scriptEx = assertThrows(BusinessException.class,
                    () -> SqlSafetyValidator.assertButtonScript(List.of(sql)), sql);
            assertMessageContains(scriptEx, expectedRule, sql);
        }

        // MySQL INTO OUTFILE/DUMPFILE 在子查询/CTE/UNION 中同样被拦截
        List<String> intoFileSqls = List.of(
                "SELECT * FROM (SELECT 1 INTO OUTFILE '/tmp/a') sub",
                "SELECT * FROM (SELECT 1 INTO DUMPFILE '/tmp/a') sub",
                "WITH c AS (SELECT 1 INTO OUTFILE '/tmp/b') SELECT * FROM c",
                "WITH c AS (SELECT 1 INTO DUMPFILE '/tmp/b') SELECT * FROM c",
                "SELECT id FROM t UNION SELECT 1 INTO OUTFILE '/tmp/c'",
                "SELECT id FROM t UNION SELECT 1 INTO DUMPFILE '/tmp/c'"
        );
        for (String sql : intoFileSqls) {
            BusinessException selectEx = assertThrows(BusinessException.class,
                    () -> SqlSafetyValidator.assertSavedMenuSelect(sql), sql);
            assertMessageContainsAny(selectEx, List.of("不允许使用INTO导出", "SQL语句无法解析"), sql);

            BusinessException scriptEx = assertThrows(BusinessException.class,
                    () -> SqlSafetyValidator.assertButtonScript(List.of(sql)), sql);
            assertMessageContainsAny(scriptEx, List.of("不允许使用INTO导出", "SQL语句无法解析"), sql);
        }
    }

    @Test
    void rejectsDangerousButtonScriptStatements() {
        List<String> disallowedStatementTypes = List.of(
                "CREATE TABLE evil (id INT)",
                "ALTER TABLE fts_sys_user ADD COLUMN evil VARCHAR(10)",
                "DROP TABLE fts_sys_user",
                "TRUNCATE TABLE fts_sys_user",
                "SET @x = 1",
                "EXECUTE stmt"
        );
        for (String sql : disallowedStatementTypes) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> SqlSafetyValidator.assertButtonScript(List.of(sql)), sql);
            assertMessageContains(ex, "按钮脚本只允许SELECT/INSERT/UPDATE/DELETE", sql);
        }

        List<String> disallowedOrUnparseable = List.of(
                "CALL sp_update_user_status(1, 0)",
                "LOAD DATA INFILE '/tmp/x' INTO TABLE fts_sys_user",
                "PREPARE stmt FROM 'SELECT 1'"
        );
        for (String sql : disallowedOrUnparseable) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> SqlSafetyValidator.assertButtonScript(List.of(sql)), sql);
            assertMessageContainsAny(ex, List.of("按钮脚本只允许SELECT/INSERT/UPDATE/DELETE", "SQL语句无法解析"), sql);
        }
    }

    private void assertMessageContains(BusinessException ex, String expectedFragment, String context) {
        assertNotNull(ex.getMessage(), "异常消息为空: " + context);
        assertTrue(ex.getMessage().contains(expectedFragment),
                "期望异常消息包含 [" + expectedFragment + "]，实际为 [" + ex.getMessage() + "]，SQL: " + context);
    }

    private void assertMessageContainsAny(BusinessException ex, List<String> expectedFragments, String context) {
        assertNotNull(ex.getMessage(), "异常消息为空: " + context);
        boolean matched = expectedFragments.stream().anyMatch(f -> ex.getMessage().contains(f));
        assertTrue(matched,
                "期望异常消息命中 " + expectedFragments + "，实际为 [" + ex.getMessage() + "]，SQL: " + context);
    }
}
