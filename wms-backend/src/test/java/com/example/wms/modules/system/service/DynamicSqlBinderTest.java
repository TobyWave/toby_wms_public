package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DynamicSqlBinderTest {
    @Test
    void usesPrimaryKeyForEqualSortValues() {
        var id = new ColumnConfigDO();
        id.setField("id");
        id.setIsPrimaryKey(true);
        var name = new ColumnConfigDO();
        name.setField("name");
        var sql = new DynamicSqlBinder.BoundQuery("SELECT id,name FROM t", Map.of());
        assertTrue(binder.appendOrderBy(sql, "name", "desc", List.of(id, name))
                .getSql().endsWith("ORDER BY name DESC, id ASC"));
    }


    private final DynamicSqlBinder binder = new DynamicSqlBinder();

    @Test
    void rangeConditionsDoNotModifyMapDuringIteration() {
        Map<String, Object> params = new HashMap<>();
        params.put("create_time_start", "2020-01-01");
        params.put("create_time_end", "2020-12-31");
        ColumnConfigDO column = new ColumnConfigDO();
        column.setField("create_time");
        String wrapped = "SELECT * FROM (SELECT create_time FROM t WHERE status = 1) AS _wms_t";
        DynamicSqlBinder.BoundQuery bound = assertDoesNotThrow(() ->
                binder.bindSelect(wrapped, params, List.of(column)));
        assertTrue(bound.getSql().contains(") AS _wms_t WHERE create_time >= :"));
        assertTrue(bound.getSql().contains("create_time <= :"));
        assertFalse(bound.getSql().contains("status = 1 AND"));
    }

    @Test
    void wrappedSqlPutsPredicateOnOuterWhere() {
        ColumnConfigDO column = new ColumnConfigDO();
        column.setField("name");
        String wrapped = "SELECT * FROM (SELECT id, name FROM users WHERE status = 1) AS _wms_t";
        DynamicSqlBinder.BoundQuery bound = binder.bindSelect(wrapped, Map.of("name", "test"), List.of(column));
        assertTrue(bound.getSql().contains(") AS _wms_t WHERE name = :"));
        assertFalse(bound.getSql().contains("status = 1 AND"));
        assertTrue(bound.getParams().containsValue("test"));
    }

    @Test
    void rejectsIllegalColumnAndSortOrder() {
        ColumnConfigDO column = new ColumnConfigDO();
        column.setField("name");
        String wrapped = "SELECT * FROM (SELECT name FROM users) AS _wms_t";
        assertThrows(BusinessException.class,
                () -> binder.bindSelect(wrapped, Map.of("name;drop", "x"), List.of(column)));
        DynamicSqlBinder.BoundQuery bound = binder.bindSelect(wrapped, Map.of(), List.of(column));
        assertThrows(BusinessException.class,
                () -> binder.appendOrderBy(bound, "name", "ASC; DROP TABLE t", List.of(column)));
        assertThrows(BusinessException.class,
                () -> binder.appendOrderBy(bound, "1name", "ASC", List.of(column)));
    }

    @Test
    void preservesDateFormatLiteralWithoutMisinterpretingColonsAsNamedParams() {
        ColumnConfigDO column = new ColumnConfigDO();
        column.setField("id");
        String wrapped = "SELECT * FROM (SELECT id, DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s') AS ts FROM orders WHERE tenant_id = #{tenantId}) AS _wms_t";
        DynamicSqlBinder.BoundQuery bound = binder.bindSelect(wrapped, Map.of("tenantId", 7, "id", 99), List.of(column));
        assertTrue(bound.getSql().contains("DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s')"));
        var parsed = org.springframework.jdbc.core.namedparam.NamedParameterUtils.parseSqlStatement(bound.getSql());
        var source = new org.springframework.jdbc.core.namedparam.MapSqlParameterSource(bound.getParams());
        String substituted = org.springframework.jdbc.core.namedparam.NamedParameterUtils.substituteNamedParameters(parsed, source);
        Object[] values = org.springframework.jdbc.core.namedparam.NamedParameterUtils.buildValueArray(parsed, source, null);
        assertTrue(substituted.contains("DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s')"));
        assertTrue(values.length == 2);
    }
}
