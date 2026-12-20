package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import com.example.wms.utils.SqlSafetyValidator;
import org.springframework.util.StringUtils;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.JdbcUtils;
import org.springframework.util.LinkedCaseInsensitiveMap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.function.BiConsumer;
import java.util.function.IntSupplier;

/** 主键按批绑定，使用数据库的比较规则关联，以主表行号恢复顺序。 */
final class ExportDetailQuery {
    static final int BATCH_SIZE = 200;
    private final NamedParameterJdbcTemplate jdbc;
    private final String detailSql;
    private final String foreignKey;

    ExportDetailQuery(NamedParameterJdbcTemplate jdbc, String validatedSql, String foreignKey) {
        if (validatedSql != null && (foreignKey == null || !DynamicSqlBinder.IDENTIFIER.matcher(foreignKey).matches())) {
            throw new BusinessException("非法列名");
        }
        this.jdbc = jdbc;
        this.detailSql = validatedSql;
        this.foreignKey = foreignKey;
    }

    static ExportDetailQuery prepare(NamedParameterJdbcTemplate jdbc, DetailTableConfigDO table) {
        if (!StringUtils.hasText(table.getSqlText())) return new ExportDetailQuery(jdbc, null, null);
        SqlSafetyValidator.assertReadSelect(table.getSqlText(), true);
        return new ExportDetailQuery(jdbc, DerivedTableSql.wrapAsDerivedTable(table.getSqlText()), table.getForeignKey());
    }

    void forEachRow(Iterable<Map<String, Object>> masters, String primaryKey, BiConsumer<String, Map<String, Object>> sink) {
        forEachRow(masters, primaryKey, null, sink);
    }

    void forEachRow(Iterable<Map<String, Object>> masters, String primaryKey, IntSupplier remaining,
                    BiConsumer<String, Map<String, Object>> sink) {
        if (detailSql == null) return;
        List<Object> keys = new ArrayList<>(BATCH_SIZE);
        for (var master : masters) {
            Object key = master.get(primaryKey);
            if (key == null) continue;
            keys.add(key);
            if (keys.size() == BATCH_SIZE) {
                queryBatch(keys, remaining, sink);
                keys.clear();
            }
        }
        if (!keys.isEmpty()) queryBatch(keys, remaining, sink);
    }

    private void queryBatch(List<Object> keys, IntSupplier remaining, BiConsumer<String, Map<String, Object>> sink) {
        Map<String, Object> params = new HashMap<>();
        StringJoiner keyRows = new StringJoiner(" UNION ALL ");
        for (int i = 0; i < keys.size(); i++) {
            String param = "master" + i;
            // 派生表需有确定的列类型，整数不能经浮点转换丢失雪花 ID 精度。
            Object key = keys.get(i);
            params.put(param, key);
            String expr = ":" + param;
            if (key instanceof Long || key instanceof Integer || key instanceof Short
                    || key instanceof Byte || key instanceof java.math.BigInteger) {
                expr = "CAST(" + expr + " AS DECIMAL(65,0))";
            } else if (key instanceof String) {
                expr = "CONCAT('', " + expr + ")";
            }
            keyRows.add("SELECT " + i + " AS seq_no, " + expr + " AS master_key");
        }
        String sql = "SELECT k.seq_no, d.* FROM (" + keyRows + ") k JOIN (" + detailSql
                + ") d ON d." + foreignKey + " = k.master_key ORDER BY k.seq_no";
        // 多取一行用于判断超限，避免驱动先缓存整个从表结果。
        if (remaining != null) {
            sql += " LIMIT :detailLimit";
            params.put("detailLimit", (long) remaining.getAsInt() + 1);
        }
        jdbc.query(sql, params, (RowCallbackHandler) rs -> {
            var meta = rs.getMetaData();
            Map<String, Object> row = new LinkedCaseInsensitiveMap<>();
            for (int i = 2; i <= meta.getColumnCount(); i++) {
                row.putIfAbsent(JdbcUtils.lookupColumnName(meta, i), JdbcUtils.getResultSetValue(rs, i));
            }
            sink.accept(String.valueOf(keys.get(rs.getInt(1))), row);
        });
    }
}
