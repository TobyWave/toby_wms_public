package com.example.wms.utils;

import com.example.wms.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SQL解析工具类。
 * 语句切分与安全判断委托给 {@link SqlSafetyValidator}，不再使用 contains 黑名单。
 */
@Slf4j
public class SqlParserUtil {

    private static final int MAX_SQL_COUNT = 10;

    private static final Pattern PARAMETER_PATTERN = Pattern.compile("#\\{(\\w+)}");

    public static List<String> parseMultipleSql(String sqlText) {
        List<String> sqlStatements = SqlSafetyValidator.splitStatements(sqlText);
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

    public static boolean isAllowedSqlType(String sql) {
        try {
            List<String> parts = SqlSafetyValidator.splitStatements(sql);
            if (parts.size() != 1) {
                return false;
            }
            return SqlSafetyValidator.isButtonStatement(parts.get(0));
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static boolean isSqlSafe(String sql) {
        try {
            List<String> parts = SqlSafetyValidator.splitStatements(sql);
            SqlSafetyValidator.assertButtonScript(parts);
            return true;
        } catch (RuntimeException e) {
            log.warn("SQL未通过安全校验");
            return false;
        }
    }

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

    public static void validateSqlStatements(List<String> sqlStatements) {
        SqlSafetyValidator.assertButtonScript(sqlStatements);
    }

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
            if (i < sqlStatements.size() - 1) {
                formattedSql.append(";\n\n");
            }
        }
        return formattedSql.toString();
    }

    public static int getMaxSqlCount() {
        return MAX_SQL_COUNT;
    }
}
