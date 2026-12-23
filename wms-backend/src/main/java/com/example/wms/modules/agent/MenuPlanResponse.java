package com.example.wms.modules.agent;

import com.example.wms.exception.BusinessException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.*;

public record MenuPlanResponse(String sql, List<Column> columns) {
    public record Column(String field, String columnName, List<Rule> colorRules) {}
    public record Rule(String scope, String field, String operator, String valueType, String value, String color) {}

    static final String INSTRUCTION = """
            你是 MySQL 8 菜单配置助手。只返回一个 JSON 对象，无说明或代码围栏。
            sql 为单条只读 SELECT，不带分号，表字段仅使用提供的结构，表达式使用英文别名。
            columns 按查询结果顺序列出全部输出字段，field 是结果字段名，columnName 为中文标题。
            仅在有明确要求时加入 colorRules，scope 为 row 或 column，operator 为 eq/ne/gt/ge/lt/le，
            valueType 为 literal 或 field，value 始终为字符串。禁止生成按钮、数据源、写入操作。
            格式示例 {"sql":"SELECT zone, COUNT(*) AS qty FROM demo_items GROUP BY zone","columns":[
            {"field":"zone","columnName":"分组"},{"field":"qty","columnName":"数量","colorRules":[
            {"scope":"row","field":"qty","operator":"gt","valueType":"literal","value":"50","color":"#cc0000"}]}]}
            """;

    static MenuPlanResponse parse(ObjectMapper mapper, String answer) {
        try {
            String json = answer.replaceFirst("(?i)^```(?:json)?\\s*", "").replaceFirst("```$", "").trim();
            MenuPlanResponse plan = mapper.readerFor(MenuPlanResponse.class)
                    .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readValue(json);
            Objects.requireNonNull(plan);
            require(plan.sql != null && plan.columns != null && !plan.columns.isEmpty() && plan.columns.size() <= 150);
            Set<String> fields = new HashSet<>();
            Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (var column : plan.columns) {
                require(column.field.matches("[a-zA-Z_][a-zA-Z0-9_]{0,63}") && names.add(column.field)
                        && !Set.of("__proto__", "prototype", "constructor").contains(column.field));
                fields.add(column.field);
                require(column.columnName == null || column.columnName.length() <= 100);
            }
            for (var column : plan.columns) {
                if (column.colorRules == null) continue;
                require(column.colorRules.size() <= 20);
                for (var rule : column.colorRules) {
                    require(Set.of("row", "column").contains(rule.scope) && fields.contains(rule.field)
                            && Set.of("gt", "ge", "eq", "ne", "lt", "le").contains(rule.operator)
                            && Set.of("literal", "field").contains(rule.valueType)
                            && !rule.value.isBlank() && rule.value.length() <= 128
                            && (!"field".equals(rule.valueType) || fields.contains(rule.value))
                            && rule.color.matches("#[a-fA-F0-9]{6}"));
                }
            }
            return new MenuPlanResponse(AgentService.validatedDraft(plan.sql), plan.columns);
        } catch (IOException | NullPointerException ex) {
            throw new BusinessException("模型返回的菜单结构不完整或包含不支持的属性");
        }
    }

    private static void require(boolean valid) {
        if (!valid) throw new BusinessException("列或颜色规则不符合配置要求，请调整需求");
    }
}
