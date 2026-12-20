package com.example.wms.modules.system.service;

import com.example.wms.common.PasswordUtil;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.config.ProcedureParamConfigDO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import org.springframework.jdbc.core.CallableStatementCallback;
import org.springframework.jdbc.core.CallableStatementCreator;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import java.util.regex.Pattern;

/**
 * 存储过程执行器
 * 支持简单模式（占位符）和高级模式（完整参数配置）
 */
@Slf4j
@Service
public class ProcedureExecutor {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public ProcedureExecutor() {
    }

    @Autowired
    public ProcedureExecutor(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 存储过程名称校验正则：只允许字母、数字、下划线
    private static final Pattern PROCEDURE_NAME_PATTERN = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*$");

    // 最大参数数量限制
    private static final int MAX_PARAMS = 50;

    // 默认执行超时时间（秒）
    private static final int DEFAULT_TIMEOUT = 30;

    // 结果集行数上限，超出则中止
    static final int MAX_RESULT_ROWS = 500;

    @Transactional(rollbackFor = Exception.class)
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<Map<String, Object>> executeBatch(
            String name, List<ProcedureParamConfigDO> params, Map<String, Object> context,
            String field, String returnType, Long menuId) {
        if (!field.matches("[a-zA-Z][a-zA-Z0-9_]*") || params == null
                || params.stream().noneMatch(p -> "IN".equalsIgnoreCase(p.getType())
                && ("#{" + field + "}").equals(p.getValue()))) {
            throw new BusinessException("批量过程主键参数配置无效");
        }
        if (!(context.get("ids") instanceof List<?> ids) || ids.isEmpty() || ids.size() > 100) {
            throw new BusinessException("请选择 1 到 100 条记录");
        }
        Set<String> keys = new LinkedHashSet<>();
        for (Object id : ids) {
            if (!(id instanceof String || id instanceof Number) || id.toString().isBlank()
                    || !keys.add(id.toString())) throw new BusinessException("主键为空或重复");
        }
        var batch = new HashMap<>(context);
        for (String key : keys) {
            batch.put(field, key);
            executeProcedure(name, params, null, batch, returnType, menuId);
        }
        return new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, keys.size(), keys.size());
    }

    /**
     * 执行存储过程（独立 Bean 的 public @Transactional 边界，避免 MenuService 自调用导致代理失效）。
     * 事务覆盖存储过程执行、结果集流式读取与 500 行超限异常回滚。
     * 契约说明：若存储过程内部未执行显式 COMMIT 或隐式提交 DDL，发生异常或结果集超过 500 行时，
     * 当前事务内已执行的 DML 将随 Spring 事务代理自动回滚；若过程内部显式 COMMIT 了事务，数据库已提交部分无法回滚。
     *
     * @param procedureName  存储过程名称
     * @param params         参数配置列表（高级模式）或null（简单模式）
     * @param simpleParams   简单模式参数字符串（如 "#{id},#{name}"）或null
     * @param context        上下文参数（前端传递的参数值）
     * @param returnType     返回类型：resultSet/outParams/both
     * @param menuId         菜单ID（用于获取列配置）
     * @return 执行结果（分页格式）
     */
    @Transactional(rollbackFor = Exception.class)
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<Map<String, Object>> executeProcedure(
            String procedureName,
            List<ProcedureParamConfigDO> params,
            String simpleParams,
            Map<String, Object> context,
            String returnType,
            Long menuId) {

        // 1. 安全校验
        validateProcedureName(procedureName);

        // 2. 解析参数配置
        List<ProcedureParamConfigDO> paramConfigs = params;
        if (paramConfigs == null && StringUtils.hasText(simpleParams)) {
            // 简单模式：解析占位符参数
            paramConfigs = parseSimpleParams(simpleParams);
        }

        if (paramConfigs == null) {
            paramConfigs = new ArrayList<>();
        }

        // 3. 参数数量限制
        if (paramConfigs.size() > MAX_PARAMS) {
            throw new BusinessException("存储过程参数数量超过限制，最多支持" + MAX_PARAMS + "个参数");
        }

        // 4. 获取密码字段配置（用于自动加密）
        Set<String> passwordFields = getPasswordFields(menuId);

        // 5. 构建调用语句
        String callStatement = buildCallStatement(procedureName, paramConfigs.size());
        log.info("执行存储过程 - 语句: {}, 参数数量: {}", callStatement, paramConfigs.size());

        // 打印参数配置详情
        for (int i = 0; i < paramConfigs.size(); i++) {
            ProcedureParamConfigDO config = paramConfigs.get(i);
            log.info("参数[{}] - 名称: {}, 类型: {}, 数据类型: {}", i + 1, config.getName(), config.getType(), config.getDataType());
        }

        // 6. 执行存储过程
        return executeCallableStatement(callStatement, paramConfigs, context, returnType, passwordFields);
    }

    /**
     * 简单模式参数转换为高级模式参数配置
     * 将 "#{id}, #{name}" 转换为IN参数列表
     */
    private List<ProcedureParamConfigDO> parseSimpleParams(String simpleParams) {
        List<ProcedureParamConfigDO> configs = new ArrayList<>();

        // 按逗号分割，去除空格
        String[] parts = simpleParams.split(",");
        for (String part : parts) {
            part = part.trim();
            if (part.startsWith("#{") && part.endsWith("}")) {
                // 提取字段名
                String fieldName = part.substring(2, part.length() - 1);

                ProcedureParamConfigDO config = new ProcedureParamConfigDO();
                config.setName(fieldName);  // 简单模式下参数名和字段名相同
                config.setType("IN");
                config.setDataType("VARCHAR");  // 默认VARCHAR，后续会自动推断
                config.setValue(part);
                configs.add(config);
            }
        }

        return configs;
    }

    /**
     * 构建CallableStatement的调用语句
     * 生成: {call procedure_name(?, ?, ?)}
     */
    private String buildCallStatement(String procedureName, int paramCount) {
        StringBuilder sb = new StringBuilder();
        sb.append("{call ");
        sb.append(procedureName);
        sb.append("(");

        for (int i = 0; i < paramCount; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("?");
        }

        sb.append(")}");
        return sb.toString();
    }

    /**
     * 执行CallableStatement
     */
    private com.baomidou.mybatisplus.extension.plugins.pagination.Page<Map<String, Object>> executeCallableStatement(
            String callStatement,
            List<ProcedureParamConfigDO> paramConfigs,
            Map<String, Object> context,
            String returnType,
            Set<String> passwordFields) {

        CallableStatementCreator creator = connection -> {
            CallableStatement statement = connection.prepareCall(callStatement);
            statement.setQueryTimeout(DEFAULT_TIMEOUT);
            return statement;
        };
        CallableStatementCallback<com.baomidou.mybatisplus.extension.plugins.pagination.Page<Map<String, Object>>> callback = cs -> {
            ResultSet rs = null;
            try {
                setInParameters(cs, paramConfigs, context, passwordFields);
                registerOutParameters(cs, paramConfigs);
                cs.execute();

                com.baomidou.mybatisplus.extension.plugins.pagination.Page<Map<String, Object>> resultPage =
                    new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, MAX_RESULT_ROWS);

                if ("resultSet".equals(returnType) || "both".equals(returnType)) {
                    rs = cs.getResultSet();
                    if (rs != null) {
                        List<Map<String, Object>> records = new ArrayList<>();
                        int rowCount = 0;
                        while (rs.next()) {
                            rowCount++;
                            if (rowCount > MAX_RESULT_ROWS) {
                                throw new BusinessException("存储过程结果集超过500行");
                            }
                            records.add(resultSetToMap(rs));
                        }
                        resultPage.setRecords(records);
                        resultPage.setTotal(records.size());
                    }
                }

                if ("outParams".equals(returnType) || "both".equals(returnType)) {
                    Map<String, Object> outParams = extractOutParameters(cs, paramConfigs);
                    // 仅显式映射到约定输出字段的过程使用 1 表示成功。
                    if (outParams.containsKey("_successFlag") && !"1".equals(String.valueOf(outParams.get("_successFlag")))) {
                        Object message = outParams.get("_resultMessage");
                        throw new BusinessException(message == null ? "存储过程未返回成功标志" : message.toString());
                    }
                    if ("outParams".equals(returnType)) {
                        List<Map<String, Object>> records = new ArrayList<>();
                        records.add(outParams);
                        resultPage.setRecords(records);
                        resultPage.setTotal(1);
                    } else if ("both".equals(returnType) && !outParams.isEmpty() && resultPage.getRecords() != null) {
                        for (Map<String, Object> record : resultPage.getRecords()) {
                            record.putAll(outParams);
                        }
                    }
                }

                if (resultPage.getRecords() == null || resultPage.getRecords().isEmpty()) {
                    resultPage.setRecords(new ArrayList<>());
                    resultPage.setTotal(0);
                }
                log.info("存储过程执行成功 - 返回记录数: {}", resultPage.getRecords().size());
                return resultPage;
            } catch (BusinessException ex) {
                throw ex;
            } catch (SQLException ex) {
                log.error("执行存储过程失败", ex);
                throw new BusinessException("执行存储过程失败", ex);
            } finally {
                if (rs != null) {
                    try {
                        rs.close();
                    } catch (SQLException ex) {
                        log.warn("关闭ResultSet失败");
                    }
                }
            }
        };
        try {
            return jdbcTemplate.execute(creator, callback);
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.error("执行存储过程失败", ex);
            throw new BusinessException("执行存储过程失败", ex);
        }
    }

    /**
     * 设置IN参数值
     * 参数索引按照paramConfigs的整体顺序计算（从1开始），每个参数占据一个索引位置
     */
    private void setInParameters(
            CallableStatement cs,
            List<ProcedureParamConfigDO> paramConfigs,
            Map<String, Object> context,
            Set<String> passwordFields) throws SQLException {

        if (paramConfigs == null) {
            return;
        }

        // 参数索引从1开始，按整体顺序递增（每个参数都占一个位置，包括OUT参数）
        int paramIndex = 1;
        for (ProcedureParamConfigDO config : paramConfigs) {
            String paramType = config.getType();
            // 空类型默认为IN
            if (paramType == null || paramType.trim().isEmpty()) {
                paramType = "IN";
            }

            if ("IN".equals(paramType) || "INOUT".equals(paramType)) {
                Object value = getParameterValue(config, context, passwordFields);
                log.debug("设置IN参数 - 索引: {}, 名称: {}", paramIndex, config.getName());
                setParameterValue(cs, paramIndex, value, config.getDataType());
            }
            // 无论是什么类型的参数，索引都要递增
            paramIndex++;
        }
    }

    /**
     * 获取参数值（处理占位符、默认值等）
     */
    private Object getParameterValue(
            ProcedureParamConfigDO config,
            Map<String, Object> context,
            Set<String> passwordFields) {

        String valueStr = config.getValue();

        // 处理占位符 #{fieldName}
        if (valueStr != null && valueStr.startsWith("#{") && valueStr.endsWith("}")) {
            String fieldName = valueStr.substring(2, valueStr.length() - 1);
            Object value = context.get(fieldName);

            if (value == null) {
                return null;
            }

            // 密码字段加密
            if (passwordFields.contains(fieldName)) {
                if (value instanceof String) {
                    return PasswordUtil.encode((String) value);
                }
            }

            // 布尔值转换
            if (value instanceof Boolean) {
                return ((Boolean) value) ? 1 : 0;
            }

            // 日期时间格式转换
            if (value instanceof String) {
                String strValue = (String) value;
                if (strValue.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.*")) {
                    // ISO 8601格式转换为MySQL格式
                    String timePart = strValue.substring(11, 19);
                    if ("00:00:00".equals(timePart)) {
                        return strValue.substring(0, 10);  // DATE
                    } else {
                        if (strValue.length() > 19) {
                            return strValue.substring(0, 19).replace("T", " ");  // DATETIME
                        } else {
                            return strValue.replace("T", " ");
                        }
                    }
                }
            }

            return value;
        }

        // 固定值：直接返回配置的字符串（空串仅对字符类型保留，非字符类型视为 null）
        if (valueStr == null) {
            return null;
        }
        String dataType = config.getDataType();
        if (valueStr.isEmpty() && dataType != null && !"VARCHAR".equalsIgnoreCase(dataType)
                && !"CHAR".equalsIgnoreCase(dataType) && !"TEXT".equalsIgnoreCase(dataType)) {
            return null;
        }
        return valueStr;
    }

    /**
     * 根据数据类型设置参数值
     */
    private void setParameterValue(CallableStatement cs, int index, Object value, String dataType) throws SQLException {
        if (value == null) {
            cs.setNull(index, getSqlType(dataType));
            return;
        }

        if (dataType == null) {
            dataType = "VARCHAR";
        }

        switch (dataType.toUpperCase()) {
            case "INT":
            case "INTEGER":
                if (value instanceof Number) {
                    cs.setInt(index, ((Number) value).intValue());
                } else {
                    cs.setInt(index, Integer.parseInt(value.toString()));
                }
                break;

            case "BIGINT":
            case "LONG":
                if (value instanceof Number) {
                    cs.setLong(index, ((Number) value).longValue());
                } else {
                    cs.setLong(index, Long.parseLong(value.toString()));
                }
                break;

            case "DECIMAL":
                if (value instanceof BigDecimal decimal) {
                    cs.setBigDecimal(index, decimal);
                } else {
                    cs.setBigDecimal(index, new BigDecimal(value.toString()));
                }
                break;

            case "DOUBLE":
                if (value instanceof Number) {
                    cs.setDouble(index, ((Number) value).doubleValue());
                } else {
                    cs.setDouble(index, Double.parseDouble(value.toString()));
                }
                break;

            case "DATE":
                if (value instanceof String) {
                    cs.setDate(index, java.sql.Date.valueOf((String) value));
                } else if (value instanceof java.util.Date) {
                    cs.setDate(index, new java.sql.Date(((java.util.Date) value).getTime()));
                }
                break;

            case "DATETIME":
            case "TIMESTAMP":
                if (value instanceof String) {
                    cs.setTimestamp(index, Timestamp.valueOf((String) value));
                } else if (value instanceof java.util.Date) {
                    cs.setTimestamp(index, new Timestamp(((java.util.Date) value).getTime()));
                }
                break;

            case "TIME":
                if (value instanceof String) {
                    cs.setTime(index, Time.valueOf((String) value));
                }
                break;

            case "BOOLEAN":
            case "BOOL":
                if (value instanceof Boolean) {
                    cs.setBoolean(index, (Boolean) value);
                } else if (value instanceof Number) {
                    cs.setBoolean(index, ((Number) value).intValue() != 0);
                } else {
                    cs.setBoolean(index, Boolean.parseBoolean(value.toString()));
                }
                break;

            default:
                // 默认为字符串
                cs.setString(index, value.toString());
                break;
        }
    }

    /**
     * 注册OUT参数
     * 注意：JDBC CallableStatement使用问号占位符时，必须使用参数索引（1-based），而不是参数名
     */
    private void registerOutParameters(CallableStatement cs, List<ProcedureParamConfigDO> paramConfigs) throws SQLException {
        if (paramConfigs == null) {
            return;
        }

        // 按顺序遍历所有参数，为OUT和INOUT参数注册
        // 索引从1开始，对应参数在paramConfigs中的位置
        int paramIndex = 1;
        for (ProcedureParamConfigDO config : paramConfigs) {
            String paramType = config.getType();
            // 空类型默认为IN
            if (paramType == null || paramType.trim().isEmpty()) {
                paramType = "IN";
            }

            if ("OUT".equals(paramType) || "INOUT".equals(paramType)) {
                int sqlType = getSqlType(config.getDataType());
                try {
                    cs.registerOutParameter(paramIndex, sqlType);
                    log.info("注册OUT参数 - 索引: {}, 名称: {}, 类型: {}, SQL类型: {}", paramIndex, config.getName(), paramType, sqlType);
                } catch (SQLException e) {
                    log.error("注册OUT参数失败 - 索引: {}, 名称: {}, 类型: {}, SQL类型: {}",
                        paramIndex, config.getName(), paramType, sqlType, e);
                    throw e;
                }
            }
            paramIndex++;
        }
    }

    /**
     * 获取JDBC的SQL类型
     */
    private int getSqlType(String dataType) {
        if (dataType == null) {
            return Types.VARCHAR;
        }

        switch (dataType.toUpperCase()) {
            case "INT":
            case "INTEGER":
                return Types.INTEGER;
            case "BIGINT":
            case "LONG":
                return Types.BIGINT;
            case "DECIMAL":
                return Types.DECIMAL;
            case "DOUBLE":
                return Types.DOUBLE;
            case "FLOAT":
                return Types.FLOAT;
            case "DATE":
                return Types.DATE;
            case "DATETIME":
            case "TIMESTAMP":
                return Types.TIMESTAMP;
            case "TIME":
                return Types.TIME;
            case "BOOLEAN":
            case "BOOL":
                return Types.BOOLEAN;
            default:
                return Types.VARCHAR;
        }
    }

    /**
     * 提取OUT参数值
     * 注意：JDBC CallableStatement使用问号占位符时，必须使用参数索引（1-based），而不是参数名
     */
    private Map<String, Object> extractOutParameters(CallableStatement cs, List<ProcedureParamConfigDO> paramConfigs) throws SQLException {
        Map<String, Object> result = new HashMap<>();

        if (paramConfigs == null) {
            return result;
        }

        // 按顺序遍历所有参数，提取OUT和INOUT参数的值
        int paramIndex = 1;
        for (ProcedureParamConfigDO config : paramConfigs) {
            String paramType = config.getType();
            if (paramType == null || paramType.trim().isEmpty()) {
                paramType = "IN";
            }

            if ("OUT".equals(paramType) || "INOUT".equals(paramType)) {
                // 获取返回字段名（优先使用outField，否则使用参数名）
                String outField = config.getOutField();
                if (!StringUtils.hasText(outField)) {
                    outField = config.getName();
                }

                Object value = cs.getObject(paramIndex);
                result.put(outField, value);

                log.info("提取OUT参数 - 索引: {}, 名称: {}", paramIndex, outField);
            }
            paramIndex++;
        }

        return result;
    }

    /**
     * ResultSet转换为Map
     */
    private Map<String, Object> resultSetToMap(ResultSet rs) throws SQLException {
        Map<String, Object> map = new LinkedHashMap<>();
        ResultSetMetaData metaData = rs.getMetaData();
        int columnCount = metaData.getColumnCount();

        for (int i = 1; i <= columnCount; i++) {
            String columnName = metaData.getColumnName(i);
            Object value = rs.getObject(i);
            map.put(columnName, value);
        }

        return map;
    }

    /**
     * 获取密码字段配置
     */
    private Set<String> getPasswordFields(Long menuId) {
        Set<String> passwordFields = new HashSet<>();

        try {
            // 这里可以从菜单配置中获取密码字段列表
            // 暂时返回空集合，后续可以根据menuId查询配置
        } catch (Exception e) {
            log.warn("获取密码字段配置失败: {}", e.getMessage());
        }

        return passwordFields;
    }

    /**
     * 校验存储过程名称
     */
    private void validateProcedureName(String procedureName) {
        if (!StringUtils.hasText(procedureName)) {
            throw new BusinessException("存储过程名称不能为空");
        }

        if (!PROCEDURE_NAME_PATTERN.matcher(procedureName).matches()) {
            throw new BusinessException("存储过程名称格式不正确，只允许字母、数字、下划线");
        }

        // 禁止调用系统存储过程
        if (procedureName.toLowerCase().startsWith("mysql.")) {
            throw new BusinessException("禁止调用系统存储过程");
        }
    }

}
