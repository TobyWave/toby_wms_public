package com.example.wms.modules.system.service;

final class DerivedTableSql {
    private DerivedTableSql() {}

    /**
     * 将用户配置 SQL 包装为 derived table，使外层拼接的裸字段 WHERE/ORDER BY
     * 只面对单一列名空间，消除 JOIN 字段歧义（MySQL 1052 ambiguous）。
     *
     * 行为：
     * 1. 剥离 SQL 最外层的 ORDER BY 子句（用括号深度+引号状态机精准定位，
     *    不误伤子查询内/字符串字面量内的 ORDER BY）。最外层无 LIMIT 的 ORDER BY
     *    本就会被 MySQL 优化器忽略，且剥离后由外层 orderByClause 接管排序。
     * 2. 包装为 SELECT * FROM (剥离后的SQL) AS _wms_t
     * 3. 幂等：若已是 SELECT * FROM (...) AS _wms_t 形式，原样返回。
     *
     * @param sql 原始用户配置 SQL
     * @return 包装后的 SQL
     */
    static String wrapAsDerivedTable(String sql) {
        if (sql == null || sql.isBlank()) {
            return sql;
        }

        String trimmed = sql.trim();

        // 幂等保护：已是本方法产出的包装形式，不再二次包装
        String upperTrimmed = trimmed.toUpperCase();
        if (upperTrimmed.startsWith("SELECT * FROM (") && upperTrimmed.endsWith(") AS _WMS_T")) {
            return sql;
        }

        // 剥离最外层 ORDER BY
        String inner = stripOuterOrderBy(trimmed);

        return "SELECT * FROM (" + inner + ") AS _wms_t";
    }

    /**
     * 剥离 SQL 最外层的 ORDER BY 子句。
     * 用括号深度 + 引号状态机精准定位，不误伤子查询内 / 字符串字面量 / 反引号标识符内的 ORDER BY。
     *
     * @param sql 已 trim 的 SQL
     * @return 剥离最外层 ORDER BY 后的 SQL（trim 尾部）；若无外层 ORDER BY 则原样返回
     */
    private static String stripOuterOrderBy(String sql) {
        int len = sql.length();
        String upper = sql.toUpperCase(); // 预算一次，避免循环内重复 toUpperCase
        int depth = 0;
        boolean inSingle = false;  // 单引号字符串
        boolean inDouble = false;  // 双引号字符串（ANSI 模式）
        boolean inBacktick = false; // 反引号标识符

        for (int i = 0; i < len; i++) {
            char c = sql.charAt(i);

            // 引号/反引号状态翻转
            if (c == '\'' && !inDouble && !inBacktick) {
                // 处理 '' 转义
                if (inSingle && i + 1 < len && sql.charAt(i + 1) == '\'') {
                    i++; // 跳过转义的引号
                    continue;
                }
                inSingle = !inSingle;
                continue;
            }
            if (c == '"' && !inSingle && !inBacktick) {
                if (inDouble && i + 1 < len && sql.charAt(i + 1) == '"') {
                    i++;
                    continue;
                }
                inDouble = !inDouble;
                continue;
            }
            if (c == '`' && !inSingle && !inDouble) {
                inBacktick = !inBacktick;
                continue;
            }

            // 在任何引号/反引号内，跳过内容
            if (inSingle || inDouble || inBacktick) {
                continue;
            }

            // 括号深度跟踪
            if (c == '(') {
                depth++;
                continue;
            }
            if (c == ')') {
                depth--;
                continue;
            }

            // 仅在最外层（depth == 0）且不在引号内时，寻找 ORDER BY token（大小写不敏感）
            if (depth == 0 && (c == 'O' || c == 'o')) {
                // 检查是否匹配 ORDER（大小写不敏感）
                if (matchOrderBy(upper, sql, i)) {
                    // 找到外层 ORDER BY，截断到其起始位置
                    String beforeOrderBy = sql.substring(0, i).replaceAll("\\s+$", "");
                    // 检查 ORDER BY 之后是否带 LIMIT 子句，若有则保留（避免吞掉 Top-N 语义）
                    String limitClause = extractLimitAfterOrderBy(upper, sql, i);
                    return limitClause != null ? beforeOrderBy + " " + limitClause : beforeOrderBy;
                }
            }
        }

        // 未找到外层 ORDER BY，原样返回
        return sql;
    }

    /**
     * 从 position 开始匹配 ORDER BY token（大小写不敏感）。
     * 要求：position 处是 ORDER，后面跟空白 + BY，且 ORDER 前是词边界（空格/制表符/换行/右括号/行首）。
     *
     * @param upper sql 的大写形式（预算好传入，避免重复 toUpperCase）
     * @param sql   原始 sql（用于读取原始字符做词边界判断）
     * @param position 当前匹配起始位置
     * @return true 匹配 ORDER BY；false 不匹配
     */
    private static boolean matchOrderBy(String upper, String sql, int position) {
        int len = sql.length();

        // 检查前导词边界（position 必须是单词起始）
        if (position > 0) {
            char prev = sql.charAt(position - 1);
            if (!isWordBoundary(prev)) {
                return false;
            }
        }

        // 匹配 "ORDER"
        if (position + 5 > len) return false;
        if (!upper.startsWith("ORDER", position)) return false;

        // 跳过中间空白
        int j = position + 5;
        while (j < len && Character.isWhitespace(sql.charAt(j))) {
            j++;
        }
        if (j + 2 > len) return false;
        if (!upper.startsWith("BY", j)) return false;

        // 检查 BY 后是词边界（确保是完整 ORDER BY 而非 ORDER BYXXX）
        int afterBy = j + 2;
        if (afterBy < len) {
            char after = sql.charAt(afterBy);
            if (!isWordBoundary(after)) {
                return false;
            }
        }

        return true;
    }

    /**
     * 在 ORDER BY 子句之后扫描，提取紧随其后的 LIMIT 子句（含 LIMIT/OFFSET/逗号数字）。
     * 用于剥离 ORDER BY 时保留 Top-N 语义。LIMIT 是 SELECT 的最后一个子句，取到 SQL 末尾。
     *
     * @param upper sql 的大写形式
     * @param sql   原始 sql（取 LIMIT 的原始大小写形式）
     * @param orderByStart ORDER BY 的起始位置
     * @return LIMIT 子句原始文本（如 "LIMIT 10"、"LIMIT 5 OFFSET 0"、"LIMIT 0, 10"）；无 LIMIT 返回 null
     */
    private static String extractLimitAfterOrderBy(String upper, String sql, int orderByStart) {
        int len = sql.length();
        // 从 ORDER BY 起始往后找 LIMIT token（最外层，不在引号/括号内）
        int depth = 0;
        boolean inSingle = false, inDouble = false, inBacktick = false;

        for (int i = orderByStart; i < len; i++) {
            char c = sql.charAt(i);

            if (c == '\'' && !inDouble && !inBacktick) {
                if (inSingle && i + 1 < len && sql.charAt(i + 1) == '\'') { i++; continue; }
                inSingle = !inSingle; continue;
            }
            if (c == '"' && !inSingle && !inBacktick) {
                if (inDouble && i + 1 < len && sql.charAt(i + 1) == '"') { i++; continue; }
                inDouble = !inDouble; continue;
            }
            if (c == '`' && !inSingle && !inDouble) { inBacktick = !inBacktick; continue; }
            if (inSingle || inDouble || inBacktick) continue;
            if (c == '(') { depth++; continue; }
            if (c == ')') { depth--; continue; }

            // 仅最外层找 LIMIT token
            if (depth == 0 && (c == 'L' || c == 'l')) {
                // 检查前导词边界
                if (i > 0 && !isWordBoundary(sql.charAt(i - 1))) continue;
                if (i + 5 > len) return null;
                if (!upper.startsWith("LIMIT", i)) continue;
                // 检查 LIMIT 后是词边界
                int afterLimit = i + 5;
                if (afterLimit < len && !isWordBoundary(sql.charAt(afterLimit))) continue;
                // 找到最外层 LIMIT，取从 i 到末尾（LIMIT 是最后一个子句）
                return sql.substring(i).replaceAll("\\s+$", "");
            }
        }
        return null;
    }

    /**
     * 判断字符是否为 SQL 词边界（空白、括号、逗号、分号等非标识符字符）。
     */
    private static boolean isWordBoundary(char c) {
        return Character.isWhitespace(c) || c == ')' || c == '(' || c == ',' || c == ';';
    }

}
