package com.example.wms.modules.system.service;

import org.springframework.dao.DataAccessException;

import java.sql.SQLException;
import java.util.regex.Pattern;

final class MenuQueryDiagnostic {
    // 只提取已知错误中的标识符，驱动原文可能包含 SQL 和参数值。
    private static final Pattern IDENTIFIER = Pattern.compile(
            "^(?:Duplicate column name|Unknown column|Column|Table|Not unique table/alias:) '([\\p{L}\\p{N}_.$-]{1,160})'");
    private static final Pattern LINE = Pattern.compile(" at line ([0-9]{1,6})$");

    static String describe(DataAccessException ex, LowCodeAccessService access) {
        if (!(ex.getMostSpecificCause() instanceof SQLException sql)) return null;
        String reason = switch (sql.getErrorCode()) {
            case 1052 -> "字段来源不明确，请加上表别名";
            case 1054 -> "字段不存在，请检查字段名和别名";
            case 1060 -> "返回列重名，请用 AS 设置不同的别名（仅大小写不同也会重名）";
            case 1064 -> "SQL 语法错误，请检查查询配置";
            case 1066 -> "表名或表别名重复";
            case 1146 -> "表不存在，请检查表名";
            case 1222 -> "联合查询的返回列数不一致";
            case 1055 -> "非聚合字段不符合 GROUP BY 要求";
            default -> null;
        };
        if (reason == null || !(access.isAdmin() || access.hasMenuGrant("menu"))) return null;
        boolean syntax = sql.getErrorCode() == 1064;
        var match = (syntax ? LINE : IDENTIFIER).matcher(String.valueOf(sql.getMessage()));
        String location = "";
        if (match.find()) {
            location = syntax ? "执行语句第 " + match.group(1) + " 行，" : "「" + match.group(1) + "」";
        }
        return "MySQL " + sql.getErrorCode() + "，" + location + reason;
    }
}
