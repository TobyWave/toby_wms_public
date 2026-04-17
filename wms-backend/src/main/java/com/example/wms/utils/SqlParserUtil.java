package com.example.wms.utils;

import com.example.wms.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SQL解析工具类
 * 用于解析和验证多条SQL语句
 *
 * @author Claude Code
 * @since 2026-04-17
 */
@Slf4j
public class SqlParserUtil {

    /**
     * 最大SQL语句数量
     */
    private static final int MAX_SQL_COUNT = 10;

    /**
     * 允许的SQL操作类型
     */
    private static final Set<String> ALLOWED_SQL_TYPES = Set.of(
            "SELECT",
            "INSERT",
            "UPDATE",
            "DELETE"
    );

    /**
     * 禁止的危险SQL关键字
     */
    private static final Set<String> DANGEROUS_KEYWORDS = Set.of(
            "DROP",
            "TRUNCATE",
            "ALTER",
            "CREATE",
            "GRANT",
            "REVOKE",
            "EXEC",
            "EXECUTE"
    );

    /**
     * 参数占位符正则表达式
     */
    private static final Pattern PARAMETER_PATTERN = Pattern.compile("#\\{(\\w+)\\}");

    /**
     * 解析多条SQL语句
     *
     * @param sqlText 包含多条SQL的文本
     * @return SQL语句列表
     * @throws BusinessException 当SQL数量超过限制或解析失败时抛出
     */
    public static List<String> parseMultipleSql(String sqlText) {
        if (sqlText == null || sqlText.trim().isEmpty()) {
            throw new BusinessException("SQL语句不能为空");
        }

        List<String> sqlStatements = new ArrayList<>();

        // 按分号分割SQL语句
        String[] parts = sqlText.split(";");

        for (String part : parts) {
            String trimmedSql = part.trim();
            if (!trimmedSql.isEmpty()) {
                sqlStatements.add(trimmedSql);
            }
        }

        // 检查SQL数量
        if (sqlStatements.size() > MAX_SQL_COUNT) {
            throw new BusinessException(String.format(
                    "SQL语句数量超过限制,最多允许%d条,当前有%d条",
                    MAX_SQL_COUNT,
                    sqlStatements.size()
            ));
        }

        log.debug("解析到{}条SQL语句", sqlStatements.size());
        return sqlStatements;
    }

    /**
     * 验证SQL语句类型是否允许
     *
     * @param sql SQL语句
     * @return 是否允许
     */
    public static boolean isAllowedSqlType(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            return false;
        }

        String trimmedSql = sql.trim().toUpperCase();
        String firstWord = trimmedSql.split("\\s+")[0];

        return ALLOWED_SQL_TYPES.contains(firstWord);
    }

    /**
     * 验证SQL安全性
     *
     * @param sql SQL语句
     * @return 是否安全
     */
    public static boolean isSqlSafe(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            return false;
        }

        String upperSql = sql.toUpperCase();

        // 检查是否包含危险关键字
        for (String keyword : DANGEROUS_KEYWORDS) {
            if (upperSql.contains(keyword)) {
                log.warn("SQL包含危险关键字: {}", keyword);
                return false;
            }
        }

        return true;
    }

    /**
     * 提取SQL中的参数占位符
     *
     * @param sql SQL语句
     * @return 参数名集合
     */
    public static Set<String> extractParameters(String sql) {
        Set<String> parameters = new HashSet<>();

        if (sql == null || sql.trim().isEmpty()) {
            return parameters;
        }

        Matcher matcher = PARAMETER_PATTERN.matcher(sql);
        while (matcher.find()) {
            parameters.add(matcher.group(1));
        }

        return parameters;
    }

    /**
     * 验证多条SQL语句
     *
     * @param sqlStatements SQL语句列表
     * @throws BusinessException 当验证失败时抛出
     */
    public static void validateSqlStatements(List<String> sqlStatements) {
        if (sqlStatements == null || sqlStatements.isEmpty()) {
            throw new BusinessException("SQL语句列表不能为空");
        }

        // 检查每条SQL
        for (int i = 0; i < sqlStatements.size(); i++) {
            String sql = sqlStatements.get(i);

            // 验证SQL类型
            if (!isAllowedSqlType(sql)) {
                throw new BusinessException(String.format(
                        "第%d条SQL语句类型不允许,只支持SELECT/INSERT/UPDATE/DELETE",
                        i + 1
                ));
            }

            // 验证SQL安全性
            if (!isSqlSafe(sql)) {
                throw new BusinessException(String.format(
                        "第%d条SQL语句包含危险操作,已拒绝执行",
                        i + 1
                ));
            }
        }
    }

    /**
     * 格式化SQL文本
     *
     * @param sqlText 原始SQL文本
     * @return 格式化后的SQL文本
     */
    public static String formatSqlText(String sqlText) {
        if (sqlText == null || sqlText.trim().isEmpty()) {
            return sqlText;
        }

        List<String> sqlStatements = parseMultipleSql(sqlText);
        StringBuilder formattedSql = new StringBuilder();

        for (int i = 0; i < sqlStatements.size(); i++) {
            String sql = sqlStatements.get(i);
            formattedSql.append("-- 第").append(i + 1).append("条SQL\n");
            formattedSql.append(sql);

            // 最后一条SQL不加分号
            if (i < sqlStatements.size() - 1) {
                formattedSql.append(";\n\n");
            }
        }

        return formattedSql.toString();
    }

    /**
     * 获取最大SQL数量限制
     *
     * @return 最大SQL数量
     */
    public static int getMaxSqlCount() {
        return MAX_SQL_COUNT;
    }
}
