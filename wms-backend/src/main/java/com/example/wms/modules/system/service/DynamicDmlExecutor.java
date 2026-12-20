package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.common.PasswordUtil;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.DynamicDmlCommand;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import com.example.wms.utils.SqlSafetyValidator;
import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.expression.JdbcNamedParameter;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.expression.operators.relational.ParenthesedExpressionList;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.Values;
import net.sf.jsqlparser.statement.update.Update;
import net.sf.jsqlparser.statement.update.UpdateSet;
import net.sf.jsqlparser.util.TablesNamesFinder;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 按钮脚本执行器。事务加在独立 Bean 的 public 方法上，避免 MenuService 自调用。
 */
@Slf4j
@Service
public class DynamicDmlExecutor {

    private static final Pattern HASH = Pattern.compile("#\\{([A-Za-z_][A-Za-z0-9_]*)}");

    private final NamedParameterJdbcTemplate namedJdbc;

    public DynamicDmlExecutor(org.springframework.jdbc.core.JdbcTemplate jdbcTemplate) {
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
    }

    @Transactional(rollbackFor = Exception.class)
    public IPage<Map<String, Object>> execute(DynamicDmlCommand command) {
        List<String> statements = command.getStatements();
        if (statements == null || statements.isEmpty()) {
            throw new BusinessException("按钮未配置SQL");
        }
        SqlSafetyValidator.assertButtonScript(statements);

        Map<String, Object> params = new LinkedHashMap<>();
        if (command.getParams() != null) {
            params.putAll(command.getParams());
        }
        Set<String> keepOriginalFields = prepareParams(command, params);

        boolean hasDataMappings = command.getDataMappings() != null && !command.getDataMappings().isEmpty();
        if (hasDataMappings) {
            validateDataMappings(command.getDataMappings());
        }

        List<String> prepared = new ArrayList<>(statements.size());
        for (String statement : statements) {
            String sql = prepareStatement(statement, params, keepOriginalFields);
            if (hasDataMappings) {
                sql = enforceInsertDataMappings(sql, command, params);
            }
            prepared.add(sql);
        }

        try {
            if (prepared.size() == 1) {
                return executeOne(prepared.get(0), params, command);
            }
            long totalAffected = 0;
            for (int i = 0; i < prepared.size(); i++) {
                try {
                    IPage<Map<String, Object>> stepResult = executeOne(prepared.get(i), params, command);
                    if (stepResult != null && stepResult.getTotal() > 0) {
                        totalAffected += stepResult.getTotal();
                    }
                } catch (BusinessException ex) {
                    throw ex;
                } catch (RuntimeException ex) {
                    log.error("执行第{}/{}条SQL失败", i + 1, prepared.size(), ex);
                    throw new BusinessException("执行第" + (i + 1) + "条SQL失败", ex);
                }
            }
            Page<Map<String, Object>> page = new Page<>(1, 1, totalAffected);
            page.setRecords(new ArrayList<>());
            return page;
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.error("执行SQL失败", ex);
            throw new BusinessException("执行SQL失败", ex);
        }
    }

    private IPage<Map<String, Object>> executeOne(String sql, Map<String, Object> params, DynamicDmlCommand command) {
        String action = command.getAction();
        MapSqlParameterSource source = new MapSqlParameterSource(params);
        boolean select = isSelect(sql);
        String normalized = action == null ? "custom" : action;
        if ("delete".equals(normalized)) {
            int affected = update(sql, source, command);
            Page<Map<String, Object>> page = new Page<>(1, 1, affected);
            page.setRecords(new ArrayList<>());
            return page;
        }
        if ("add".equals(normalized) || "edit".equals(normalized)) {
            int affected = update(sql, source, command);
            Page<Map<String, Object>> page = new Page<>(1, 1, affected);
            page.setRecords(new ArrayList<>());
            page.setTotal(affected);
            return page;
        }
        if ("export".equals(normalized)) {
            if (!select) {
                throw new BusinessException("导出操作只支持SELECT查询");
            }
            return selectPage(sql, source);
        }
        if (select) {
            return selectPage(sql, source);
        }
        int affected = update(sql, source, command);
        Page<Map<String, Object>> page = new Page<>(1, 1, affected);
        page.setRecords(new ArrayList<>());
        return page;
    }

    private int update(String sql, MapSqlParameterSource params, DynamicDmlCommand command) {
        var audit = com.example.wms.aspect.OperationAudit.current();
        List<Runnable> snapshots = new ArrayList<>();
        if (audit != null) {
            try {
                Statement stmt = CCJSqlParserUtil.parse(sql);
                if (stmt instanceof Update update) {
                    audit.inferType("UPDATE");
                    if (update.getStartJoins() == null) {
                        captureRows(update.getTable(), update.getWhere(), params, command, audit, snapshots, false);
                    }
                    if (snapshots.isEmpty()) audit.unavailable();
                } else if (stmt instanceof net.sf.jsqlparser.statement.delete.Delete delete) {
                    audit.inferType("DELETE");
                    captureRows(delete.getTable(), delete.getWhere(), params, command, audit, snapshots, true);
                    if (snapshots.isEmpty()) audit.unavailable();
                } else if (stmt instanceof Insert) {
                    audit.inferType("INSERT");
                }
            } catch (Exception ignored) {
                audit.unavailable();
            }
        }
        int count = namedJdbc.update(sql, params);
        if (audit != null) {
            audit.affected(count);
            if (count > 0) snapshots.forEach(Runnable::run);
        }
        return count;
    }

    private void captureRows(net.sf.jsqlparser.schema.Table table, Expression where, MapSqlParameterSource params,
                             DynamicDmlCommand command, com.example.wms.aspect.OperationAudit audit,
                             List<Runnable> snapshots, boolean delete) {
        if (table.getSchemaName() != null || where == null) return;
        String key = "id";
        Map<String, String> labels = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (command.getColumns() != null) {
            for (ColumnConfigDO column : command.getColumns()) {
                if (column == null || column.getField() == null) continue;
                String field = column.getField();
                if (Boolean.TRUE.equals(column.getIsPrimaryKey())) key = field;
                if ("ControlType_Password".equals(column.getControlTypeCode())) {
                    audit.excludeField(field);
                    command.getAuditExcluded().add(field);
                }
                if (!Boolean.TRUE.equals(column.getIsHidden())) {
                    labels.put(field, StringUtils.hasText(column.getColumnName()) ? column.getColumnName() : field);
                }
            }
        }
        labels.putAll(command.getAuditLabels());
        command.getAuditExcluded().forEach(labels::remove);
        String param = keyParameter(where, key);
        List<?> ids;
        if (param != null && params.hasValue(param)) {
            ids = List.of(params.getValue(param));
        } else if (where instanceof net.sf.jsqlparser.expression.operators.relational.InExpression in
                && !in.isNot() && in.getLeftExpression() instanceof Column column
                && in.getRightExpression() instanceof ExpressionList<?> list && list.size() == 1
                && list.get(0) instanceof JdbcNamedParameter named && "ids".equals(named.getName())
                && params.getValue("ids") instanceof List<?> values) {
            key = column.getColumnName().replace("`", "");
            ids = values;
        } else return;
        // 隐藏主键仍可定位行，密码控件禁止用于审计查询。
        if (audit.isExcluded(key)) return;
        String lookupKey = key;
        boolean hideKey = command.getAuditExcluded().contains(key) || (command.getColumns() != null
                && command.getColumns().stream().anyMatch(column -> column != null
                && lookupKey.equalsIgnoreCase(column.getField()) && Boolean.TRUE.equals(column.getIsHidden())));
        if (hideKey) labels.remove(key);
        for (Object id : new LinkedHashSet<>(ids)) {
            Runnable finish = audit.capture(namedJdbc.getJdbcOperations(), table.getName().replace("`", ""),
                    key, id, labels, delete, hideKey);
            if (finish != null) snapshots.add(finish);
            if (snapshots.size() == 50 && ids.size() > 50) {
                audit.unavailable();
                break;
            }
        }
    }

    private String keyParameter(Expression where, String key) {
        if (where instanceof net.sf.jsqlparser.expression.operators.conditional.AndExpression and) {
            String left = keyParameter(and.getLeftExpression(), key);
            return left != null ? left : keyParameter(and.getRightExpression(), key);
        }
        if (where instanceof net.sf.jsqlparser.expression.operators.relational.EqualsTo eq
                && eq.getLeftExpression() instanceof Column col
                && key.equalsIgnoreCase(col.getColumnName().replace("`", ""))
                && eq.getRightExpression() instanceof JdbcNamedParameter param) return param.getName();
        return null;
    }

    private IPage<Map<String, Object>> selectPage(String sql, MapSqlParameterSource source) {
        List<Map<String, Object>> results = namedJdbc.queryForList(sql, source);
        Page<Map<String, Object>> page = new Page<>(1, Math.max(results.size(), 1), results.size());
        page.setRecords(results);
        return page;
    }

    private Set<String> prepareParams(DynamicDmlCommand command, Map<String, Object> params) {
        String action = command.getAction();
        String idField = "id";
        List<String> passwordFields = new ArrayList<>();
        if (command.getColumns() != null) {
            for (ColumnConfigDO column : command.getColumns()) {
                if (column == null || column.getField() == null) {
                    continue;
                }
                if ("ControlType_Password".equals(column.getControlTypeCode())) {
                    passwordFields.add(column.getField());
                }
                if (column.getIsPrimaryKey() != null && column.getIsPrimaryKey()) {
                    idField = column.getField();
                }
            }
        }
        if ("add".equals(action)) {
            Object idValue = params.get(idField);
            if (idValue == null
                    || (idValue instanceof Number number && number.longValue() == 0L)
                    || (idValue instanceof String text && text.isEmpty())) {
                params.put(idField, IdWorker.getId());
            }
        }
        Set<String> keepOriginalFields = new LinkedHashSet<>();
        for (String field : passwordFields) {
            Object value = params.get(field);
            if ("edit".equals(action) && (value == null || (value instanceof String text && text.isEmpty()))) {
                keepOriginalFields.add(field);
                params.remove(field);
                continue;
            }
            if (value instanceof String text && !text.isEmpty()) {
                params.put(field, PasswordUtil.encode(text));
            }
        }
        List<String> keys = new ArrayList<>(params.keySet());
        for (String key : keys) {
            Object value = params.get(key);
            if (value instanceof Boolean bool) {
                params.put(key, bool ? 1 : 0);
            } else if (value instanceof String text) {
                params.put(key, normalizeTemporal(text));
            }
        }
        applyDefaults(command, params, action, keepOriginalFields);
        return keepOriginalFields;
    }

    private void applyDefaults(DynamicDmlCommand command, Map<String, Object> params, String action,
                               Set<String> keepOriginalFields) {
        String user = command.getCurrentUser() != null ? command.getCurrentUser() : "system";
        String now = java.time.LocalDateTime.now().toString().replace("T", " ");
        if (now.length() > 19) {
            now = now.substring(0, 19);
        }
        for (String statement : command.getStatements()) {
            Matcher matcher = HASH.matcher(statement);
            while (matcher.find()) {
                String name = matcher.group(1);
                if (containsIgnoreCase(keepOriginalFields, name)) {
                    continue;
                }
                if (params.containsKey(name) && params.get(name) != null && !"".equals(params.get(name))) {
                    continue;
                }
                if (!params.containsKey(name) || params.get(name) == null || "".equals(params.get(name))) {
                    Object fallback = defaultValue(action, name, user, now);
                    if (fallback != null || !params.containsKey(name)) {
                        params.put(name, fallback);
                    }
                }
            }
        }
    }

    private Object defaultValue(String action, String fieldName, String currentUser, String currentTime) {
        if ("add".equals(action)) {
            return switch (fieldName) {
                case "status" -> 1;
                case "deleted" -> 0;
                case "create_by" -> currentUser;
                case "create_time" -> currentTime;
                case "update_by", "update_time" -> null;
                default -> null;
            };
        }
        if ("edit".equals(action)) {
            return switch (fieldName) {
                case "update_by" -> currentUser;
                case "update_time" -> currentTime;
                default -> null;
            };
        }
        return null;
    }

    private String prepareStatement(String sql, Map<String, Object> params, Set<String> keepOriginalFields) {
        String processed = sql;
        if (processed.contains("${ids}") || processed.toLowerCase().contains("${ids}")) {
            Object ids = params.get("ids");
            if (!(ids instanceof List<?> list) || list.isEmpty()) {
                throw new BusinessException("ids必须是非空数组");
            }
            for (Object item : list) {
                if (!(item instanceof String) && !(item instanceof Number)) {
                    throw new BusinessException("ids必须是非空数组");
                }
            }
            processed = processed.replaceAll("(?i)IN\\s*\\(\\s*\\$\\{ids\\}\\s*\\)", "IN (:ids)");
            processed = processed.replaceAll("(?i)\\$\\{ids\\}", "IN (:ids)");
        }
        if (processed.contains("${")) {
            throw new BusinessException("不允许的SQL模板片段");
        }
        processed = HASH.matcher(processed).replaceAll(":$1");
        processed = keepOriginalPassword(processed, keepOriginalFields);
        return processed;
    }

    /**
     * 使用 JSqlParser AST 改写 UPDATE 中的密码列赋值为列自身（兼容反引号、表限定名、大小写及 COALESCE/IFNULL 回退列自身写法），
     * 确保编辑留空时原密码哈希不被覆盖；若改写后语句中仍残留未绑定的留空密码参数引用（复杂嵌套表达式），显式抛清晰业务异常。
     */
    @SuppressWarnings("unchecked")
    private String keepOriginalPassword(String sql, Set<String> keepOriginalFields) {
        if (keepOriginalFields == null || keepOriginalFields.isEmpty()) {
            return sql;
        }
        for (String field : keepOriginalFields) {
            if (!DynamicSqlBinder.IDENTIFIER.matcher(field).matches()) {
                throw new BusinessException("非法列名");
            }
        }
        try {
            Statement statement = CCJSqlParserUtil.parse(sql);
            boolean changed = false;
            if (statement instanceof Update update && update.getUpdateSets() != null) {
                for (UpdateSet updateSet : update.getUpdateSets()) {
                    ExpressionList<Column> columns = updateSet.getColumns();
                    ExpressionList<Expression> values = (ExpressionList<Expression>) updateSet.getValues();
                    if (columns == null || values == null) {
                        continue;
                    }
                    ExpressionList<Expression> targetValues = values;
                    if (columns.size() > 1 && values.size() == 1
                            && values.get(0) instanceof ParenthesedExpressionList<?> tuple) {
                        targetValues = (ExpressionList<Expression>) tuple;
                    }
                    int limit = Math.min(columns.size(), targetValues.size());
                    for (int i = 0; i < limit; i++) {
                        Column col = columns.get(i);
                        Expression val = targetValues.get(i);
                        if (col == null || val == null) {
                            continue;
                        }
                        if (shouldKeepOriginalColumnValue(col, val, keepOriginalFields)) {
                            targetValues.set(i, new Column(col.getTable(), col.getColumnName()));
                            changed = true;
                        }
                    }
                }
            }
            assertNoRemainingKeepOriginalParam(statement, keepOriginalFields);
            return changed ? statement.toString() : sql;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("SQL语句无法解析", ex);
        }
    }

    private boolean shouldKeepOriginalColumnValue(Column col, Expression val, Set<String> keepOriginalFields) {
        String colName = unquote(col.getColumnName());
        if (val instanceof JdbcNamedParameter namedParam) {
            return containsIgnoreCase(keepOriginalFields, colName)
                    || containsIgnoreCase(keepOriginalFields, namedParam.getName());
        }
        if (val instanceof Function fn && isNullCoalesceFunction(fn.getName())) {
            ExpressionList<?> args = fn.getParameters();
            if (args != null && args.size() == 2
                    && args.get(0) instanceof JdbcNamedParameter namedParam
                    && args.get(1) instanceof Column fallbackCol) {
                boolean matchesPassword = containsIgnoreCase(keepOriginalFields, colName)
                        || containsIgnoreCase(keepOriginalFields, namedParam.getName());
                boolean fallsBackToSameColumn = colName.equalsIgnoreCase(unquote(fallbackCol.getColumnName()));
                return matchesPassword && fallsBackToSameColumn;
            }
        }
        return false;
    }

    private boolean isNullCoalesceFunction(String name) {
        return "COALESCE".equalsIgnoreCase(name) || "IFNULL".equalsIgnoreCase(name);
    }

    private void assertNoRemainingKeepOriginalParam(Statement statement, Set<String> keepOriginalFields) {
        TablesNamesFinder finder = new TablesNamesFinder() {
            @Override
            public void visit(JdbcNamedParameter jdbcNamedParameter) {
                if (jdbcNamedParameter != null && containsIgnoreCase(keepOriginalFields, jdbcNamedParameter.getName())) {
                    throw new BusinessException("密码字段留空保留原值时不支持在复杂表达式中引用参数: " + jdbcNamedParameter.getName());
                }
                super.visit(jdbcNamedParameter);
            }
        };
        finder.getTableList(statement);
    }

    /**
     * 对存在 dataMappings 的所有 INSERT 语句（单语句与多语句统一）闭合校验并绑定父表外键：
     * 1. 父值严格仅取自 parentData（含 parentData.data），缺失或为空直接拒绝；
     * 2. INSERT 未含目标列时通过 AST 补列并绑定父值；
     * 3. INSERT 已含目标列时要求值表达式为命名参数：未传值绑定父值，传入值不一致直接拒绝，字面量或复杂表达式直接拒绝。
     */
    private String enforceInsertDataMappings(String sql, DynamicDmlCommand command, Map<String, Object> params) {
        try {
            Statement statement = CCJSqlParserUtil.parse(sql);
            if (!(statement instanceof Insert insert)) {
                return sql;
            }
            if (insert.getColumns() == null || insert.getColumns().isEmpty() || insert.getValues() == null) {
                throw new BusinessException("从表INSERT语句必须显式指定列清单与VALUES");
            }
            Values values = insert.getValues();
            if (!(values.getExpressions() instanceof ExpressionList<?> expressionList)) {
                throw new BusinessException("从表INSERT语句无法解析VALUES");
            }
            List<ExpressionList<Expression>> rows = extractValueRows(expressionList, insert.getColumns().size());
            for (ExpressionList<Expression> row : rows) {
                if (row.size() != insert.getColumns().size()) {
                    throw new BusinessException("从表INSERT语句列清单与VALUES数量不匹配");
                }
            }

            boolean changed = false;
            for (DetailTableConfigDO.DataMappingDO mapping : command.getDataMappings()) {
                String target = mapping.getTargetField().trim();
                Object parentValue = normalizeParamValue(resolveParentMappingValue(mapping, command));

                List<Integer> targetColumnIndices = new ArrayList<>();
                for (int colIdx = 0; colIdx < insert.getColumns().size(); colIdx++) {
                    Column col = insert.getColumns().get(colIdx);
                    if (col != null && target.equalsIgnoreCase(unquote(col.getColumnName()))) {
                        targetColumnIndices.add(colIdx);
                    }
                }

                if (targetColumnIndices.isEmpty()) {
                    String bindParamName = resolveAppendParamName(target, parentValue, params);
                    insert.getColumns().add(new Column(target));
                    for (ExpressionList<Expression> row : rows) {
                        row.add(new JdbcNamedParameter(bindParamName));
                    }
                    params.put(bindParamName, parentValue);
                    changed = true;
                } else {
                    for (ExpressionList<Expression> row : rows) {
                        for (int colIdx : targetColumnIndices) {
                            Expression valueExpr = row.get(colIdx);
                            if (!(valueExpr instanceof JdbcNamedParameter namedParam)) {
                                throw new BusinessException("从表INSERT关联列必须使用命名参数绑定: " + target);
                            }
                            String paramName = namedParam.getName();
                            Object provided = params.get(paramName);
                            if (provided == null || (provided instanceof String text && text.isEmpty())) {
                                params.put(paramName, parentValue);
                            } else if (!valuesMatch(provided, parentValue)) {
                                throw new BusinessException("从表关联字段值与父表记录不一致: " + target);
                            } else {
                                params.put(paramName, parentValue);
                            }
                        }
                    }
                }
            }
            return changed ? insert.toString() : sql;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("从表INSERT补列解析失败", ex);
        }
    }

    private String resolveAppendParamName(String target, Object parentValue, Map<String, Object> params) {
        Object existing = params.get(target);
        if (existing == null || (existing instanceof String text && text.isEmpty()) || valuesMatch(existing, parentValue)) {
            return target;
        }
        String candidate = "_parent_fk_" + target;
        int seq = 1;
        while (params.containsKey(candidate) && !valuesMatch(params.get(candidate), parentValue)) {
            candidate = "_parent_fk_" + target + "_" + seq++;
        }
        return candidate;
    }

    private void validateDataMappings(List<DetailTableConfigDO.DataMappingDO> dataMappings) {
        for (DetailTableConfigDO.DataMappingDO mapping : dataMappings) {
            if (mapping == null) {
                throw new BusinessException("从表字段映射配置无效");
            }
            String target = mapping.getTargetField();
            if (!StringUtils.hasText(target) || !DynamicSqlBinder.IDENTIFIER.matcher(target.trim()).matches()) {
                throw new BusinessException("非法映射目标列名");
            }
            String source = mapping.getSourceField();
            if (!StringUtils.hasText(source) || !DynamicSqlBinder.IDENTIFIER.matcher(source.trim()).matches()) {
                throw new BusinessException("非法映射源列名");
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<ExpressionList<Expression>> extractValueRows(ExpressionList<?> rawExpressions, int columnCount) {
        if (rawExpressions == null || rawExpressions.isEmpty()) {
            throw new BusinessException("从表INSERT语句无法解析VALUES");
        }
        boolean allParenthesed = true;
        for (Object expr : rawExpressions) {
            if (!(expr instanceof ParenthesedExpressionList<?>)) {
                allParenthesed = false;
                break;
            }
        }
        if (allParenthesed) {
            if (rawExpressions.size() == 1) {
                ExpressionList<?> inner = (ParenthesedExpressionList<?>) rawExpressions.get(0);
                if (inner.size() == columnCount) {
                    return List.of((ExpressionList<Expression>) inner);
                }
                if (inner.size() == 1 && inner.get(0) instanceof ParenthesedExpressionList<?>) {
                    return extractValueRows(inner, columnCount);
                }
                return List.of((ExpressionList<Expression>) inner);
            }
            List<ExpressionList<Expression>> rows = new ArrayList<>(rawExpressions.size());
            for (Object expr : rawExpressions) {
                rows.add((ExpressionList<Expression>) expr);
            }
            return rows;
        }
        return List.of((ExpressionList<Expression>) rawExpressions);
    }

    private Object resolveParentMappingValue(DetailTableConfigDO.DataMappingDO mapping, DynamicDmlCommand command) {
        String sourceField = mapping.getSourceField().trim();
        Map<String, Object> parent = command.getParentData();
        Object value = null;
        if (parent != null) {
            value = getIgnoreCase(parent, sourceField);
            if (value == null) {
                Object nested = parent.get("data");
                if (nested instanceof Map<?, ?> data) {
                    value = getIgnoreCase(data, sourceField);
                }
            }
        }
        if (value == null || (value instanceof String text && !StringUtils.hasText(text))) {
            throw new BusinessException("缺少父表关联字段值: " + sourceField);
        }
        return value;
    }

    private Object normalizeParamValue(Object value) {
        if (value instanceof Boolean bool) {
            return bool ? 1 : 0;
        }
        if (value instanceof String text) {
            return normalizeTemporal(text);
        }
        return value;
    }

    private boolean valuesMatch(Object provided, Object expected) {
        if (Objects.equals(provided, expected)) {
            return true;
        }
        if (provided == null || expected == null) {
            return false;
        }
        if (provided instanceof Number leftNum && expected instanceof Number rightNum) {
            try {
                return new BigDecimal(leftNum.toString()).compareTo(new BigDecimal(rightNum.toString())) == 0;
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        if ((provided instanceof Number && expected instanceof String)
                || (provided instanceof String && expected instanceof Number)) {
            return String.valueOf(provided).equals(String.valueOf(expected));
        }
        return false;
    }

    private Object getIgnoreCase(Map<?, ?> map, String key) {
        if (map == null || key == null) {
            return null;
        }
        if (map.containsKey(key)) {
            return map.get(key);
        }
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() != null && key.equalsIgnoreCase(String.valueOf(entry.getKey()))) {
                return entry.getValue();
            }
        }
        return null;
    }

    private boolean containsIgnoreCase(Set<String> set, String candidate) {
        if (set == null || candidate == null) {
            return false;
        }
        for (String item : set) {
            if (candidate.equalsIgnoreCase(item)) {
                return true;
            }
        }
        return false;
    }

    private boolean isSelect(String sql) {
        try {
            return CCJSqlParserUtil.parse(sql) instanceof Select;
        } catch (Exception ex) {
            throw new BusinessException("SQL语句无法解析");
        }
    }

    private String normalizeTemporal(String value) {
        if (value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.*")) {
            String timePart = value.substring(11, 19);
            if ("00:00:00".equals(timePart)) {
                return value.substring(0, 10);
            }
            String trimmed = value.length() > 19 ? value.substring(0, 19) : value;
            return trimmed.replace("T", " ");
        }
        return value;
    }

    private String unquote(String name) {
        if (name == null) {
            return "";
        }
        String text = name.trim();
        if (text.length() >= 2) {
            char first = text.charAt(0);
            char last = text.charAt(text.length() - 1);
            if ((first == '`' && last == '`') || (first == '"' && last == '"')) {
                return text.substring(1, text.length() - 1);
            }
        }
        return text;
    }
}
