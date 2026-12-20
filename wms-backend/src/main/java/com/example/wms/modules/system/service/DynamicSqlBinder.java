package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 把服务端 SQL 模板和查询条件绑定为命名参数。
 * 条件追加在包装后的外层 WHERE，不改写派生表内部。
 */
@Component
public class DynamicSqlBinder {

    public static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
    private static final Pattern HASH_PLACEHOLDER = Pattern.compile("#\\{([A-Za-z_][A-Za-z0-9_]*)}");

    public BoundQuery bindSelect(String serverSql, Map<String, Object> rawParams, List<ColumnConfigDO> columns) {
        Map<String, Object> source = rawParams == null ? Map.of() : rawParams;
        Map<String, Object> bound = new LinkedHashMap<>();
        Set<String> consumed = new LinkedHashSet<>();
        String sql = replaceHashPlaceholders(serverSql, source, bound, consumed);
        String where = buildWhere(source, columns, bound, consumed);
        return new BoundQuery(appendWhere(sql, where), bound);
    }

    public BoundQuery appendEqualities(BoundQuery query, Map<String, Object> relations) {
        if (relations == null || relations.isEmpty()) {
            return query;
        }
        Map<String, Object> bound = new LinkedHashMap<>(query.getParams());
        StringBuilder where = new StringBuilder();
        int index = bound.size();
        for (Map.Entry<String, Object> entry : relations.entrySet()) {
            String field = entry.getKey();
            if (!IDENTIFIER.matcher(field).matches()) {
                throw new BusinessException("非法列名");
            }
            if (where.length() > 0) {
                where.append(" AND ");
            }
            String param = "rel_" + index++;
            where.append(field).append(" = :").append(param);
            bound.put(param, entry.getValue());
        }
        return new BoundQuery(appendWhere(query.getSql(), where.toString()), bound);
    }

    public BoundQuery appendOrderBy(BoundQuery query, String sortField, String sortOrder, List<ColumnConfigDO> columns) {
        if (!StringUtils.hasText(sortField)) {
            return query;
        }
        assertColumn(sortField, columns);
        String order = StringUtils.hasText(sortOrder) ? sortOrder.trim() : "ASC";
        if (!"ASC".equalsIgnoreCase(order) && !"DESC".equalsIgnoreCase(order)) {
            throw new BusinessException("非法排序方向");
        }
        String sorting = sortField + " " + order.toUpperCase();
        boolean hasKey = columns.stream().anyMatch(c -> c != null && Boolean.TRUE.equals(c.getIsPrimaryKey()));
        for (var column : columns) {
            if (column == null || sortField.equalsIgnoreCase(column.getField())) continue;
            if (Boolean.TRUE.equals(column.getIsPrimaryKey()) || (!hasKey && "id".equals(column.getField()))) {
                assertColumn(column.getField(), columns);
                sorting += ", " + column.getField() + " ASC";
            }
        }
        return new BoundQuery(query.getSql() + " ORDER BY " + sorting, query.getParams());
    }

    public static String appendWhere(String sql, String whereClause) {
        if (!StringUtils.hasText(whereClause)) {
            return sql == null ? null : sql.replace("${params}", "");
        }
        String current = sql == null ? "" : sql;
        if (current.contains("${params}")) {
            return current.replace("${params}", "AND " + whereClause);
        }
        // 筛选、父行关联和勾选主键会依次追加，只检查派生表别名之后的外层条件。
        String upper = current.toUpperCase(java.util.Locale.ROOT);
        int outer = upper.startsWith("SELECT * FROM (") ? upper.lastIndexOf(") AS _WMS_T") : 0;
        if (outer < 0) outer = current.length();
        int whereIndex = upper.indexOf(" WHERE ", outer);
        int orderIndex = upper.indexOf(" ORDER BY ", outer);
        if (whereIndex != -1) {
            int insertAt = current.length();
            if (orderIndex > whereIndex) {
                insertAt = orderIndex;
            }
            return current.substring(0, insertAt) + " AND " + whereClause + current.substring(insertAt);
        }
        if (orderIndex != -1) {
            return current.substring(0, orderIndex) + " WHERE " + whereClause + current.substring(orderIndex);
        }
        return current + " WHERE " + whereClause;
    }

    private String replaceHashPlaceholders(String sql, Map<String, Object> source, Map<String, Object> bound, Set<String> consumed) {
        if (sql == null) {
            return null;
        }
        Matcher matcher = HASH_PLACEHOLDER.matcher(sql);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String name = matcher.group(1);
            consumed.add(name);
            String param = "ph_" + name;
            bound.put(param, source.get(name));
            matcher.appendReplacement(buffer, ":" + param);
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private String buildWhere(Map<String, Object> source, List<ColumnConfigDO> columns,
                              Map<String, Object> bound, Set<String> consumed) {
        List<String> keys = new ArrayList<>(source.keySet());
        Set<String> skip = new LinkedHashSet<>();
        StringBuilder where = new StringBuilder();
        int seq = 0;
        for (String key : keys) {
            if (skip.contains(key) || consumed.contains(key) || key.startsWith("_")) {
                continue;
            }
            Object value = source.get(key);
            if (isEmpty(value)) {
                continue;
            }
            String piece = bindOne(key, value, source, columns, bound, skip, seq);
            if (!StringUtils.hasText(piece)) {
                continue;
            }
            if (where.length() > 0) {
                where.append(" AND ");
            }
            where.append(piece);
            seq++;
        }
        return where.toString();
    }

    private String bindOne(String key, Object value, Map<String, Object> source, List<ColumnConfigDO> columns,
                           Map<String, Object> bound, Set<String> skip, int seq) {
        String text = String.valueOf(value);
        if (key.endsWith("_start")) {
            String base = key.substring(0, key.length() - 6);
            assertColumn(base, columns);
            Object end = source.get(base + "_end");
            String startName = "w_" + seq + "_s";
            bound.put(startName, value);
            if (end != null && !"".equals(end)) {
                String endName = "w_" + seq + "_e";
                bound.put(endName, end);
                skip.add(base + "_end");
                return base + " >= :" + startName + " AND " + base + " <= :" + endName;
            }
            return base + " >= :" + startName;
        }
        if (key.endsWith("_end")) {
            String base = key.substring(0, key.length() - 4);
            assertColumn(base, columns);
            Object start = source.get(base + "_start");
            if (start != null && !"".equals(start)) {
                return "";
            }
            String endName = "w_" + seq + "_e";
            bound.put(endName, value);
            return base + " <= :" + endName;
        }
        assertColumn(key, columns);
        String param = "w_" + seq;
        if (text.startsWith("Fuzzy:")) {
            bound.put(param, "%" + text.substring(6) + "%");
            return key + " LIKE :" + param;
        }
        if (text.startsWith("IN:")) {
            List<String> items = new ArrayList<>();
            for (String part : text.substring(3).split(",")) {
                if (!part.isBlank()) {
                    items.add(part.trim());
                }
            }
            if (items.isEmpty()) {
                return "";
            }
            bound.put(param, items);
            return key + " IN (:" + param + ")";
        }
        if (value instanceof Collection<?> collection) {
            bound.put(param, new ArrayList<>(collection));
            return key + " IN (:" + param + ")";
        }
        bound.put(param, value);
        return key + " = :" + param;
    }

    public static void assertColumn(String field, List<ColumnConfigDO> columns) {
        if (field == null || !IDENTIFIER.matcher(field).matches()) {
            throw new BusinessException("非法列名");
        }
        boolean allowed = false;
        if (columns != null) {
            for (ColumnConfigDO column : columns) {
                if (column != null && field.equals(column.getField())) {
                    allowed = true;
                    break;
                }
            }
        }
        if (!allowed) {
            throw new BusinessException("非法列名");
        }
    }

    private static boolean isEmpty(Object value) {
        if (value == null) {
            return true;
        }
        if (value instanceof Collection<?> collection) {
            return collection.isEmpty();
        }
        if (value.getClass().isArray()) {
            return java.lang.reflect.Array.getLength(value) == 0;
        }
        String text = String.valueOf(value);
        return text.isEmpty() || "[]".equals(text);
    }

    public static final class BoundQuery {
        private final String sql;
        private final Map<String, Object> params;

        public BoundQuery(String sql, Map<String, Object> params) {
            this.sql = sql;
            this.params = params;
        }

        public String getSql() {
            return sql;
        }

        public Map<String, Object> getParams() {
            return params;
        }
    }
}
