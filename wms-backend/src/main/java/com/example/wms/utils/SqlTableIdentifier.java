package com.example.wms.utils;

import com.example.wms.exception.BusinessException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.WithItem;
import net.sf.jsqlparser.util.TablesNamesFinder;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 表身份是无损分段列表，精确区分大小写。
 * 配置 tableName、历史 table: 备注和 SQL AST 的 (database, schema, name) 都走这里。
 * 无法无歧义解析时抛 BusinessException，禁止退回成去引号或转小写后的扁平字符串。
 */
public final class SqlTableIdentifier {

    private final List<String> segments;

    private SqlTableIdentifier(List<String> segments) {
        this.segments = List.copyOf(segments);
    }

    public List<String> segments() {
        return segments;
    }

    /**
     * 只用于同一进程内的唯一性计数，不写入历史备注。
     * 长度前缀保证单段 other_db.hist_a 与双段 other_db + hist_a 不会撞车。
     */
    public String canonical() {
        StringBuilder builder = new StringBuilder();
        builder.append(segments.size()).append(':');
        for (String segment : segments) {
            builder.append(segment.length()).append(':').append(segment);
        }
        return builder.toString();
    }

    /**
     * 空白返回 null。非空但引号未闭合、空分段、首尾或连续点、引号外非法字符时拒绝。
     */
    public static SqlTableIdentifier parse(String raw) {
        if (raw == null) {
            return null;
        }
        String text = raw.trim();
        if (text.isEmpty()) {
            return null;
        }
        return new SqlTableIdentifier(splitSegments(text));
    }

    /**
     * 从语句里收集基础物理表。CTE 名称和派生表别名不算。
     * SQL 语法无法解析或没有基础表时返回 null。分段本身有歧义时抛 BusinessException。
     */
    public static Set<SqlTableIdentifier> baseTablesOf(String sql) {
        if (sql == null) {
            return null;
        }
        String trimmed = sql.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        // 权限迁移与 SQL 校验使用相同的模板语法，避免将批量删除占位符误判为未知表。
        String parsable = SqlSafetyValidator.normalizeForParsing(trimmed);
        try {
            Statement statement = CCJSqlParserUtil.parse(parsable);
            LosslessTableFinder finder = new LosslessTableFinder();
            finder.collect(statement);
            return finder.baseTables.isEmpty() ? null : finder.baseTables;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            return null;
        }
    }

    static SqlTableIdentifier fromAst(Table table) {
        if (table == null || table.getNameParts() == null) {
            throw new BusinessException("SQL表名无法无歧义解析");
        }
        List<String> parts = table.getNameParts();
        List<String> segments = new ArrayList<>();
        for (int i = parts.size() - 1; i >= 0; i--) {
            String part = parts.get(i);
            if (part == null || part.isBlank()) {
                throw new BusinessException("SQL表名存在空分段，无法无歧义解析");
            }
            segments.add(unwrapAstPart(part));
        }
        if (segments.isEmpty()) {
            throw new BusinessException("SQL表名无法无歧义解析");
        }
        return new SqlTableIdentifier(segments);
    }

    private static List<String> splitSegments(String text) {
        List<String> segments = new ArrayList<>();
        int index = 0;
        int length = text.length();
        while (index < length) {
            index = skipWhitespace(text, index);
            if (index >= length) {
                throw invalid("表名标识符存在空分段");
            }
            if (text.charAt(index) == '.') {
                throw invalid("表名标识符存在空分段或连续点");
            }
            int[] end = new int[1];
            String segment = readSegment(text, index, end);
            if (segment.isEmpty()) {
                throw invalid("表名标识符存在空分段");
            }
            segments.add(segment);
            index = skipWhitespace(text, end[0]);
            if (index >= length) {
                break;
            }
            if (text.charAt(index) != '.') {
                throw invalid("表名标识符含引号外非法字符");
            }
            index++;
            if (index >= length || skipWhitespace(text, index) >= length) {
                throw invalid("表名标识符以点结尾");
            }
        }
        if (segments.isEmpty()) {
            throw invalid("表名标识符无法解析");
        }
        return segments;
    }

    private static String readSegment(String text, int start, int[] end) {
        char open = text.charAt(start);
        if (open == '`' || open == '"' || open == '[') {
            return readQuoted(text, start, end);
        }
        return readUnquoted(text, start, end);
    }

    private static String unwrapAstPart(String part) {
        String text = part.trim();
        if (text.isEmpty()) {
            throw new BusinessException("SQL表名存在空分段，无法无歧义解析");
        }
        char open = text.charAt(0);
        if (open == '`' || open == '"' || open == '[') {
            int[] end = new int[1];
            String segment = readQuoted(text, 0, end);
            if (end[0] != text.length() || segment.isEmpty()) {
                throw new BusinessException("SQL表名引号无法无歧义解析: " + part);
            }
            return segment;
        }
        int[] end = new int[1];
        String segment = readUnquoted(text, 0, end);
        if (end[0] != text.length()) {
            throw new BusinessException("SQL表名分段含未分隔的点或非法字符: " + part);
        }
        return segment;
    }

    private static String readQuoted(String text, int start, int[] end) {
        char open = text.charAt(start);
        char close = open == '[' ? ']' : open;
        StringBuilder value = new StringBuilder();
        int index = start + 1;
        while (index < text.length()) {
            char current = text.charAt(index);
            if (current == close) {
                if (index + 1 < text.length() && text.charAt(index + 1) == close) {
                    value.append(close);
                    index += 2;
                    continue;
                }
                end[0] = index + 1;
                return value.toString();
            }
            value.append(current);
            index++;
        }
        throw invalid("表名标识符引号未闭合");
    }

    private static String readUnquoted(String text, int start, int[] end) {
        int index = start;
        while (index < text.length()) {
            char current = text.charAt(index);
            if (current == '.' || Character.isWhitespace(current)) {
                break;
            }
            if (!isUnquotedChar(current)) {
                throw invalid("表名标识符含引号外非法字符");
            }
            index++;
        }
        if (index == start) {
            throw invalid("表名标识符存在空分段");
        }
        end[0] = index;
        return text.substring(start, index);
    }

    private static boolean isUnquotedChar(char current) {
        return current == '_' || current == '$' || Character.isLetterOrDigit(current);
    }

    private static int skipWhitespace(String text, int index) {
        while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
            index++;
        }
        return index;
    }

    private static BusinessException invalid(String reason) {
        return new BusinessException(reason + "，拒绝按表名自动迁移");
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SqlTableIdentifier that)) {
            return false;
        }
        return segments.equals(that.segments);
    }

    @Override
    public int hashCode() {
        return Objects.hash(segments);
    }

    @Override
    public String toString() {
        return segments.toString();
    }

    private static final class LosslessTableFinder extends TablesNamesFinder {
        private final Set<SqlTableIdentifier> cteNames = new LinkedHashSet<>();
        private final Set<SqlTableIdentifier> baseTables = new LinkedHashSet<>();

        void collect(Statement statement) {
            getTableList(statement);
        }

        @Override
        public void visit(WithItem withItem) {
            if (withItem != null && withItem.getAlias() != null && withItem.getAlias().getName() != null) {
                SqlTableIdentifier cte = parse(withItem.getAlias().getName());
                if (cte != null) {
                    cteNames.add(cte);
                }
            }
            super.visit(withItem);
        }

        @Override
        public void visit(Table tableName) {
            SqlTableIdentifier identifier = fromAst(tableName);
            if (!cteNames.contains(identifier)) {
                baseTables.add(identifier);
            }
        }
    }
}
