package com.example.wms.aspect;

import com.example.wms.common.WmsTables;
import com.example.wms.entity.SysOperLog;
import com.example.wms.utils.SqlParserUtil;
import org.springframework.jdbc.core.JdbcOperations;

import java.util.*;
import java.util.regex.Pattern;

public final class OperationAudit {
    private static final ThreadLocal<OperationAudit> CURRENT = new ThreadLocal<>();
    private static final Pattern PRIVATE = Pattern.compile(
            "password|passwd|pwd|secret|token|finger|cardno|cardnumber|credential|authorization|privatekey|apikey|密码|指纹|卡号",
            Pattern.CASE_INSENSITIVE);
    private final StringJoiner before = new StringJoiner("\n");
    private final StringJoiner after = new StringJoiner("\n");
    private final Set<String> modules = new LinkedHashSet<>();
    private final Set<String> targets = new LinkedHashSet<>();
    private final Set<String> actions = new LinkedHashSet<>();
    private String type;
    private final Set<String> codes = new LinkedHashSet<>();
    private final Set<String> excludedFields = new LinkedHashSet<>();
    private int affected;

    public void target(String name) {
        if (name != null && !name.isBlank()) targets.add(name);
    }

    public void code(String code) {
        if (code != null) codes.add(code);
    }

    public void excludeField(String field) {
        if (field != null && !field.isBlank()) {
            excludedFields.add(field.toLowerCase(Locale.ROOT));
        }
    }

    public boolean isExcluded(String field) {
        return field != null && excludedFields.contains(field.toLowerCase(Locale.ROOT));
    }

    public void affected(int count) {
        affected += count;
    }

    public int affectedCount() {
        return affected;
    }

    public void inferType(String operation) {
        if ("OTHER".equals(type) && actions.size() == 1) type = operation;
    }

    public static void recordButton(String menu, com.example.wms.modules.system.dto.config.ButtonConfigDO button, String action) {
        var audit = current();
        if (audit == null) return;
        audit.code(button.getButtonCode());
        audit.button(menu, button.getButtonName() == null ? button.getButtonCode() : button.getButtonName(), action);
    }
    private int rows;
    private boolean incomplete;

    static void begin() { CURRENT.set(new OperationAudit()); }
    public static OperationAudit current() { return CURRENT.get(); }
    static void clear() { CURRENT.remove(); }

    public static boolean sensitive(String name) {
        return PRIVATE.matcher(name.replaceAll("[^a-zA-Z0-9一-龥]", "")).find();
    }

    public void button(String menu, String name, String action) {
        modules.add(menu);
        actions.add(name);
        String business = switch (action) {
            case "edit" -> "UPDATE";
            case "add" -> "INSERT";
            case "delete" -> "DELETE";
            case "export" -> "EXPORT";
            case "view" -> "QUERY";
            default -> "OTHER";
        };
        type = type == null || type.equals(business) ? business : "OTHER";
    }

    public void unavailable() { incomplete = true; }

    // 同一事务内对单行使用当前读
    public Runnable capture(JdbcOperations jdbc, String table, String key, Object id, Map<String, String> labels) {
        return capture(jdbc, table, key, id, labels, false, false);
    }

    public Runnable capture(JdbcOperations jdbc, String table, String key, Object id, Map<String, String> labels,
                            boolean delete, boolean hideKey) {
        if (id == null || sensitive(key) || !table.matches("[a-zA-Z_][a-zA-Z_0-9]*")
                || !key.matches("[a-zA-Z_][a-zA-Z_0-9]*") || rows >= 50 || before.length() + after.length() > 64000
                || WmsTables.OPER_LOG.equalsIgnoreCase(table)) {
            unavailable();
            return null;
        }
        String sql = "SELECT * FROM `" + table + "` WHERE `" + key + "` = ? LIMIT 2 FOR UPDATE";
        if (!SqlParserUtil.isSqlSafe(sql)) {
            unavailable();
            return null;
        }
        try {
            var old = jdbc.queryForList(sql, id);
            if (old.size() != 1) {
                unavailable();
                return null;
            }
            int row = ++rows;
            String target = hideKey ? table + "[第" + row + "条] "
                    : table + "[" + key + "=" + value(old.getFirst().get(key)) + "] ";
            return () -> {
                try {
                    var fresh = jdbc.queryForList(sql, id);
                    if (delete && fresh.isEmpty()) {
                        compare(table, target, old.getFirst(), Map.of(), labels);
                    } else if (fresh.size() != 1) unavailable();
                    else compare(table, target, old.getFirst(), fresh.getFirst(), labels);
                } catch (RuntimeException ignored) {
                    unavailable();
                }
            };
        } catch (RuntimeException ignored) {
            unavailable();
            return null;
        }
    }

    private void compare(String table, String target, Map<String, Object> old, Map<String, Object> fresh,
                         Map<String, String> labels) {
        if (table.equalsIgnoreCase(WmsTables.CONFIG)) {
            String name = Objects.toString(old.get("config_name"), "").trim();
            target(name.isEmpty() || name.equals(old.get("config_key")) ? "未命名配置项" : name);
        }
        StringJoiner left = new StringJoiner("，"), right = new StringJoiner("，");
        for (String field : old.keySet()) {
            String label = labels.get(field.toLowerCase(Locale.ROOT));
            if (field.matches("(?i)config_json|sql_text|method_params|oper_param|json_result|before_data|after_data")) continue;
            if (label == null || sensitive(field) || sensitive(label)
                    || Objects.deepEquals(old.get(field), fresh.get(field))) continue;
            if (field.equalsIgnoreCase("config_value") && (sensitive(String.valueOf(old.get("config_key")))
                    || sensitive(String.valueOf(fresh.get("config_key"))))) continue;
            left.add(label + "=" + value(old.get(field)));
            right.add(label + "=" + value(fresh.get(field)));
        }
        if (left.length() > 0) {
            before.add(target + left);
            after.add(target + (fresh.isEmpty() ? "已删除" : right));
        }
    }

    private String value(Object obj) {
        if (obj == null) return "NULL";
        if (obj instanceof byte[]) return "[二进制]";
        String s = obj.toString().replace('\n', ' ').replace('\r', ' ');
        if (s.length() > 512) s = s.substring(0, 512) + "…";
        return obj instanceof String ? "「" + s + "」" : s;
    }

    void apply(SysOperLog record) {
        if (!actions.isEmpty()) {
            record.setModule(String.join("、", modules));
            record.setOperationName(String.join("、", actions));
            if (type != null && (!"OTHER".equals(type) || record.getBusinessType() == null)) {
                record.setBusinessType(type);
            }
        }
        if (!targets.isEmpty()) record.setOperationTarget(String.join("、", targets));
        if (!codes.isEmpty() && record.getOperParam() == null) {
            record.setOperParam(fallbackCodesJson());
        }
        if (record.getStatus() != 1) return;
        if (affected > 0 && record.getJsonResult() == null) {
            record.setJsonResult("{\"affectedRows\":" + affected + "}");
        }
        if (incomplete) {
            before.add("部分记录未采集");
            after.add("部分记录未采集");
        }
        if (before.length() > 0) {
            record.setBeforeData(before.toString());
            record.setAfterData(after.toString());
        }
    }

    private String fallbackCodesJson() {
        StringJoiner items = new StringJoiner(",");
        for (String code : codes) {
            items.add("\"" + escapeJson(code) + "\"");
        }
        return "{\"buttonCodes\":[" + items + "]}";
    }

    private static String escapeJson(String value) {
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                }
            }
        }
        return sb.toString();
    }
}
