package com.example.wms.utils;

import com.example.wms.exception.BusinessException;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Database;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.select.ParenthesedSelect;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.select.WithItem;
import net.sf.jsqlparser.statement.update.Update;
import net.sf.jsqlparser.util.TablesNamesFinder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 用 JSqlParser AST 判断语句类型，并用引号/注释状态机拆句。
 * 解析失败一律拒绝，不回退到关键字包含或正则黑名单。
 */
public final class SqlSafetyValidator {

    private static final int MAX_SQL_COUNT = 10;
    private static final Pattern HASH_PLACEHOLDER = Pattern.compile("^#\\{([A-Za-z_][A-Za-z0-9_]*)}");
    private static final Pattern IN_IDS_PLACEHOLDER = Pattern.compile("^(?i)IN\\s*\\(\\s*\\$\\{ids\\}\\s*\\)");
    private static final Pattern BARE_IDS_PLACEHOLDER = Pattern.compile("^(?i)\\$\\{ids\\}");
    private static final Pattern PARAMS_PLACEHOLDER = Pattern.compile("^\\$\\{params\\}");

    private SqlSafetyValidator() {
    }

    public static int getMaxSqlCount() {
        return MAX_SQL_COUNT;
    }

    /**
     * 只在代码区按分号切分。引号、反引号、注释里的分号不拆句。
     * 区分 #{...} 模板占位符与真正的 MySQL # 行注释；显式拒绝 MySQL 条件注释 /*! ... * /。
     */
    public static List<String> splitStatements(String sql) {
        if (sql == null || sql.isBlank()) {
            throw new BusinessException("SQL语句不能为空");
        }
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inBacktick = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        int len = sql.length();
        for (int i = 0; i < len; i++) {
            char c = sql.charAt(i);
            char next = i + 1 < len ? sql.charAt(i + 1) : '\0';

            if (inLineComment) {
                current.append(c);
                if (c == '\n') {
                    inLineComment = false;
                }
                continue;
            }
            if (inBlockComment) {
                current.append(c);
                if (c == '*' && next == '/') {
                    current.append(next);
                    i++;
                    inBlockComment = false;
                }
                continue;
            }

            if (c == '\'' && !inDouble && !inBacktick) {
                if (inSingle && next == '\'') {
                    current.append(c).append(next);
                    i++;
                    continue;
                }
                inSingle = !inSingle;
                current.append(c);
                continue;
            }
            if (c == '"' && !inSingle && !inBacktick) {
                if (inDouble && next == '"') {
                    current.append(c).append(next);
                    i++;
                    continue;
                }
                inDouble = !inDouble;
                current.append(c);
                continue;
            }
            if (c == '`' && !inSingle && !inDouble) {
                inBacktick = !inBacktick;
                current.append(c);
                continue;
            }
            if (!inSingle && !inDouble && !inBacktick) {
                if (c == '-' && next == '-' && (i + 2 >= len || Character.isWhitespace(sql.charAt(i + 2)))) {
                    inLineComment = true;
                    current.append(c);
                    continue;
                }
                if (c == '#' && next != '{') {
                    inLineComment = true;
                    current.append(c);
                    continue;
                }
                if (c == '/' && next == '*') {
                    if (i + 2 < len && sql.charAt(i + 2) == '!') {
                        throw new BusinessException("不允许使用MySQL条件注释");
                    }
                    inBlockComment = true;
                    current.append(c);
                    continue;
                }
                if (c == ';') {
                    push(parts, current);
                    continue;
                }
            }
            current.append(c);
        }
        if (inBlockComment || inSingle || inDouble || inBacktick) {
            throw new BusinessException("SQL语句无法解析");
        }
        push(parts, current);
        if (parts.isEmpty()) {
            throw new BusinessException("SQL语句不能为空");
        }
        if (parts.size() > MAX_SQL_COUNT) {
            throw new BusinessException(String.format(
                    "SQL语句数量超过限制,最多允许%d条,当前有%d条",
                    MAX_SQL_COUNT, parts.size()));
        }
        return parts;
    }

    /**
     * 数据源与列预览：恰好一条只读 SELECT，拒绝 UNION。
     */
    public static void assertSingleReadSelect(String sql) {
        assertReadSelect(sql, false);
    }

    /**
     * 已保存的菜单 sqlText：允许 UNION，每个臂仍拒绝文件与延时函数。
     */
    public static void assertSavedMenuSelect(String sql) {
        assertReadSelect(sql, true);
    }

    public static void assertReadSelect(String sql, boolean allowUnion) {
        List<String> parts = splitStatements(sql);
        if (parts.size() != 1) {
            throw new BusinessException("只允许单条SELECT");
        }
        Statement statement = parse(parts.get(0));
        if (!(statement instanceof Select select)) {
            throw new BusinessException("只允许SELECT查询");
        }
        inspectSelect(select, allowUnion);
        walkDanger(statement);
    }

    /**
     * 按钮脚本：每条只能是 SELECT / INSERT / UPDATE / DELETE。
     */
    public static void assertButtonScript(List<String> statements) {
        if (statements == null || statements.isEmpty()) {
            throw new BusinessException("SQL语句列表不能为空");
        }
        if (statements.size() > MAX_SQL_COUNT) {
            throw new BusinessException("SQL语句数量超过限制");
        }
        for (String sql : statements) {
            Statement statement = parse(sql);
            if (statement instanceof Select select) {
                inspectSelect(select, true);
            } else if (!(statement instanceof Insert
                    || statement instanceof Update
                    || statement instanceof Delete)) {
                throw new BusinessException("按钮脚本只允许SELECT/INSERT/UPDATE/DELETE");
            }
            walkDanger(statement);
        }
    }

    public static boolean isButtonStatement(String sql) {
        Statement statement = parse(sql);
        return statement instanceof Select
                || statement instanceof Insert
                || statement instanceof Update
                || statement instanceof Delete;
    }

    private static Statement parse(String sql) {
        if (sql == null || sql.isBlank()) {
            throw new BusinessException("SQL语句不能为空");
        }
        String normalized = normalizeForParsing(sql);
        try {
            return CCJSqlParserUtil.parse(normalized);
        } catch (Exception e) {
            throw new BusinessException("SQL语句无法解析");
        }
    }

    /**
     * 扫描 SQL 代码区：
     * 1. 显式拒绝 MySQL 条件注释 /*! ... * /；
     * 2. 仅将白名单模板占位符（#{ident}、IN (${ids})、${ids}、${params}）转换为合法命名参数或空白，
     *    避免 JSqlParser 将 #{...} 的 # 误判为 MySQL 行注释，且绝不放行其他未授权 ${...} 片段。
     */
    static String normalizeForParsing(String sql) {
        StringBuilder out = new StringBuilder(sql.length());
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inBacktick = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        int len = sql.length();
        for (int i = 0; i < len; i++) {
            char c = sql.charAt(i);
            char next = i + 1 < len ? sql.charAt(i + 1) : '\0';

            if (inLineComment) {
                out.append(c);
                if (c == '\n') {
                    inLineComment = false;
                }
                continue;
            }
            if (inBlockComment) {
                out.append(c);
                if (c == '*' && next == '/') {
                    out.append(next);
                    i++;
                    inBlockComment = false;
                }
                continue;
            }

            if (c == '\'' && !inDouble && !inBacktick) {
                if (inSingle && next == '\'') {
                    out.append(c).append(next);
                    i++;
                    continue;
                }
                inSingle = !inSingle;
                out.append(c);
                continue;
            }
            if (c == '"' && !inSingle && !inBacktick) {
                if (inDouble && next == '"') {
                    out.append(c).append(next);
                    i++;
                    continue;
                }
                inDouble = !inDouble;
                out.append(c);
                continue;
            }
            if (c == '`' && !inSingle && !inDouble) {
                inBacktick = !inBacktick;
                out.append(c);
                continue;
            }

            if (!inSingle && !inDouble && !inBacktick) {
                if (c == '-' && next == '-' && (i + 2 >= len || Character.isWhitespace(sql.charAt(i + 2)))) {
                    inLineComment = true;
                    out.append(c);
                    continue;
                }
                if (c == '/' && next == '*') {
                    if (i + 2 < len && sql.charAt(i + 2) == '!') {
                        throw new BusinessException("不允许使用MySQL条件注释");
                    }
                    inBlockComment = true;
                    out.append(c);
                    continue;
                }
                if (c == '#') {
                    if (next == '{') {
                        Matcher hashMatcher = HASH_PLACEHOLDER.matcher(sql.substring(i));
                        if (hashMatcher.find()) {
                            out.append(":").append(hashMatcher.group(1));
                            i += hashMatcher.end() - 1;
                            continue;
                        }
                        throw new BusinessException("SQL语句无法解析");
                    }
                    inLineComment = true;
                    out.append("-- ");
                    continue;
                }
                if ((c == 'I' || c == 'i') && (i == 0 || !isIdentifierChar(sql.charAt(i - 1)))) {
                    Matcher inIds = IN_IDS_PLACEHOLDER.matcher(sql.substring(i));
                    if (inIds.find()) {
                        out.append("IN (:ids)");
                        i += inIds.end() - 1;
                        continue;
                    }
                }
                if (c == '$' && next == '{') {
                    String tail = sql.substring(i);
                    Matcher bareIds = BARE_IDS_PLACEHOLDER.matcher(tail);
                    if (bareIds.find()) {
                        out.append("IN (:ids)");
                        i += bareIds.end() - 1;
                        continue;
                    }
                    Matcher paramsPh = PARAMS_PLACEHOLDER.matcher(tail);
                    if (paramsPh.find()) {
                        out.append(' ');
                        i += paramsPh.end() - 1;
                        continue;
                    }
                }
            }
            out.append(c);
        }
        if (inBlockComment || inSingle || inDouble || inBacktick) {
            throw new BusinessException("SQL语句无法解析");
        }
        return out.toString();
    }

    private static boolean isIdentifierChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static void inspectSelect(Select select, boolean allowUnion) {
        if (select.getWithItemsList() != null) {
            for (WithItem withItem : select.getWithItemsList()) {
                if (withItem != null && withItem.getSelect() != null) {
                    inspectSelect(withItem.getSelect(), allowUnion);
                }
            }
        }
        if (select instanceof SetOperationList setOperationList) {
            if (!allowUnion) {
                throw new BusinessException("不允许使用UNION");
            }
            if (setOperationList.getSelects() == null) {
                throw new BusinessException("SQL语句无法解析");
            }
            for (Select child : setOperationList.getSelects()) {
                inspectSelect(child, true);
            }
            return;
        }
        if (select instanceof ParenthesedSelect parenthesedSelect) {
            if (parenthesedSelect.getSelect() == null) {
                throw new BusinessException("SQL语句无法解析");
            }
            inspectSelect(parenthesedSelect.getSelect(), allowUnion);
            return;
        }
        if (select instanceof PlainSelect plainSelect) {
            if (plainSelect.getIntoTables() != null && !plainSelect.getIntoTables().isEmpty()) {
                throw new BusinessException("不允许使用INTO导出");
            }
            return;
        }
        throw new BusinessException("只允许SELECT查询");
    }

    private static void walkDanger(Statement statement) {
        DangerFinder finder = new DangerFinder();
        finder.getTableList(statement);
    }

    private static void push(List<String> parts, StringBuilder current) {
        String text = current.toString().trim();
        current.setLength(0);
        if (!text.isEmpty()) {
            parts.add(text);
        }
    }

    /**
     * TablesNamesFinder 会遍历表、子查询、CTE 与函数节点。危险语义只看 AST，不看原文包含。
     */
    private static final class DangerFinder extends TablesNamesFinder {
        @Override
        public void visit(PlainSelect plainSelect) {
            if (plainSelect.getIntoTables() != null && !plainSelect.getIntoTables().isEmpty()) {
                throw new BusinessException("不允许使用INTO导出");
            }
            super.visit(plainSelect);
        }

        @Override
        public void visit(Table table) {
            Database database = table.getDatabase();
            String dbName = database == null ? null : unquote(database.getDatabaseName());
            String schema = unquote(table.getSchemaName());
            String name = unquote(table.getName());
            checkForbiddenSystemSchema(dbName, schema, name);
            super.visit(table);
        }

        @Override
        public void visit(Function function) {
            String name = unquote(function.getName());
            if ("LOAD_FILE".equals(name) || "SLEEP".equals(name) || "BENCHMARK".equals(name)) {
                throw new BusinessException("不允许使用函数" + name);
            }
            if (function.getMultipartName() != null) {
                for (String part : function.getMultipartName()) {
                    String normalized = unquote(part);
                    if ("LOAD_FILE".equals(normalized) || "SLEEP".equals(normalized) || "BENCHMARK".equals(normalized)) {
                        throw new BusinessException("不允许使用函数" + normalized);
                    }
                }
            }
            super.visit(function);
        }

        private void checkForbiddenSystemSchema(String dbName, String schema, String name) {
            if ("INFORMATION_SCHEMA".equals(dbName)
                    || "INFORMATION_SCHEMA".equals(schema)
                    || "INFORMATION_SCHEMA".equals(name)) {
                throw new BusinessException("不允许访问INFORMATION_SCHEMA");
            }
            if ("PERFORMANCE_SCHEMA".equals(dbName)
                    || "PERFORMANCE_SCHEMA".equals(schema)
                    || "PERFORMANCE_SCHEMA".equals(name)) {
                throw new BusinessException("不允许访问PERFORMANCE_SCHEMA");
            }
            if ("MYSQL".equals(dbName) || "MYSQL".equals(schema)) {
                throw new BusinessException("不允许访问MYSQL系统库");
            }
        }

        private String unquote(String raw) {
            if (raw == null) {
                return null;
            }
            String text = raw.trim();
            if (text.length() >= 2) {
                char first = text.charAt(0);
                char last = text.charAt(text.length() - 1);
                if ((first == '`' && last == '`') || (first == '"' && last == '"')) {
                    text = text.substring(1, text.length() - 1);
                }
            }
            return text.toUpperCase(Locale.ROOT);
        }
    }
}
