package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.PatternSyntaxException;

final class ColumnValidation {
    private ColumnValidation() {}

    static void check(List<ColumnConfigDO> columns, Map<String, Object> values) {
        if (columns == null) return;
        if (values == null) throw new BusinessException("缺少字段值");
        for (var col : columns) {
            if (Boolean.TRUE.equals(col.getIsReadonly()) || Boolean.TRUE.equals(col.getIsHidden())
                    || Boolean.TRUE.equals(col.getIsPrimaryKey()) || "ControlType_Password".equals(col.getControlTypeCode())) continue;
            String text = Objects.toString(values.get(col.getField()), "");
            String name = Objects.toString(col.getColumnName(), col.getField());
            if (col.getRules() != null) {
                for (var r : col.getRules()) checkRule(name, text, r.getType(), r.getValue(), r.getMessage());
            }
            if (col.getValidationRules() instanceof Map<?, ?> rules) {
                rules.forEach((k, v) -> {
                    if (v != null && !Boolean.FALSE.equals(v) && !v.toString().isEmpty() && !k.toString().endsWith("Message")) {
                        checkRule(name, text, k.toString(), v.toString(), rules.get(k + "Message"));
                    }
                });
            } else if (col.getValidationRules() instanceof List<?> rules) {
                for (var raw : rules) {
                    if (raw instanceof Map<?, ?> r) checkRule(name, text, Objects.toString(r.get("type"), ""),
                            Objects.toString(r.get("value"), ""), r.get("message"));
                }
            }
        }
    }

    private static void checkRule(String name, String text, String type, String limit, Object message) {
        if (type == null || (text.isBlank() && !"required".equals(type))) return;
        boolean valid;
        try {
            valid = switch (type) {
                case "required" -> !text.isBlank();
                case "email" -> text.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
                case "phone" -> text.matches("1[3-9]\\d{9}");
                case "number" -> Double.isFinite(Double.parseDouble(text));
                case "min", "minValue" -> new BigDecimal(text).compareTo(new BigDecimal(limit)) >= 0;
                case "max", "maxValue" -> new BigDecimal(text).compareTo(new BigDecimal(limit)) <= 0;
                case "minLength" -> text.length() >= Integer.parseInt(limit);
                case "maxLength" -> text.length() <= Integer.parseInt(limit);
                case "exactLength" -> text.length() == Integer.parseInt(limit);
                case "pattern" -> java.util.regex.Pattern.compile(limit).matcher(text).find();
                default -> true;
            };
        } catch (NumberFormatException | PatternSyntaxException | NullPointerException ex) {
            valid = false;
        }
        if (!valid) throw new BusinessException(message == null || message.toString().isBlank()
                ? name + "未通过校验（" + type + "）" : message.toString());
    }
}
