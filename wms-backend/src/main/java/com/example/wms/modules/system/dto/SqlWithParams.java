package com.example.wms.modules.system.dto;

import java.util.Collections;
import java.util.Map;

/**
 * 承载"参数化 SQL + 命名参数 Map"的值对象。
 * 用于替代原先 String 拼接的动态 SQL，配合 NamedParameterJdbcTemplate 使用。
 * SQL 中使用 :paramName 占位符，params 提供对应值。
 */
public final class SqlWithParams {
    private final String sql;
    private final Map<String, Object> params;

    public SqlWithParams(String sql, Map<String, Object> params) {
        this.sql = sql;
        this.params = params == null ? Collections.emptyMap() : params;
    }

    /** 便捷工厂：无参数的纯 SQL */
    public static SqlWithParams of(String sql) {
        return new SqlWithParams(sql, Collections.emptyMap());
    }

    public String getSql() { return sql; }
    public Map<String, Object> getParams() { return params; }
}
