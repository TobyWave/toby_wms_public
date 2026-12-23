package com.example.wms.modules.agent;

import com.example.wms.common.Result;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import com.example.wms.modules.system.service.LowCodeAccessService;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "agent.enabled", havingValue = "true")
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentFilterController {
    private final LowCodeAccessService access;
    private final AgentService agent;
    private final ObjectMapper mapper;

    public record FilterRequest(Long menuId, String prompt) {}
    public record Option(String value, String label) {}
    public record Field(String field, String label, String operator, List<Option> options) {
        public Field {
            options = options == null ? List.of() : List.copyOf(options);
        }

        public Field(String field, String label, String operator) {
            this(field, label, operator, List.of());
        }
    }
    public record Condition(String field, String operator, String value, String end) {}
    public record FilterResponse(List<Condition> filters) {}

    @PostMapping("/filters")
    @PreAuthorize("isAuthenticated()")
    public Result<FilterResponse> filters(Principal principal, @RequestBody FilterRequest request) {
        String user = principal.getName();
        if (request.menuId() == null || !agent.enabled(AgentService.Mode.COPILOT, user)) {
            throw new BusinessException("未启用业务副驾驶");
        }
        var menu = access.requireMenu(request.menuId());
        var config = access.readConfig(menu);
        var settings = config.getLayout() == null ? null : config.getLayout().getAssistant();
        if (!"simple".equals(menu.getPageType()) || settings == null || !Boolean.TRUE.equals(settings.getEnabled())
                || settings.getFields() == null || settings.getFields().size() > 30 || config.getColumnList() == null) {
            throw new BusinessException("此菜单未启用自然语言筛选");
        }
        Map<String, Field> fields = new LinkedHashMap<>();
        for (var column : config.getColumnList()) {
            String operator = operator(column);
            String name = column.getField();
            if (operator != null && settings.getFields().contains(name)) {
                List<Option> options = List.of();
                if ("ControlType_Select".equals(Objects.toString(column.getControlTypeCode(), ""))) {
                    options = staticSelectOptions(mapper, column.getDataSource());
                    if (options == null) continue;
                }
                fields.put(name, new Field(name, column.getColumnName(), operator, options));
            }
        }
        if (fields.isEmpty()) throw new BusinessException("没有可用的授权筛选字段");
        String description = Objects.toString(settings.getDescription(), "");
        if (description.length() > 500) throw new BusinessException("菜单业务描述过长");
        try {
            String context = mapper.writeValueAsString(Map.of("description", description, "fields", fields.values(),
                    "today", LocalDate.now().toString()));
            String answer = agent.proposeFilters(user, request.prompt(), context);
            FilterResponse result = mapper.readerFor(FilterResponse.class)
                    .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readValue(answer.replaceFirst("(?i)^```(?:json)?\\s*", "").replaceFirst("```$", ""));
            return Result.success(validate(result, fields));
        } catch (IOException ex) {
            return Result.error("模型未返回有效筛选条件，请换一种表述");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return Result.error(ex.getMessage());
        }
    }

    static String operator(ColumnConfigDO column) {
        String name = column.getField();
        if (!Boolean.TRUE.equals(column.getIsSearchable()) || Boolean.TRUE.equals(column.getIsHidden())
                || name == null || !name.matches("[a-zA-Z_][a-zA-Z0-9_]{0,63}")
                || name.matches("(?i).*(password|fingerprint|secret|token|card_no).*|.*_(start|end)|__proto__|constructor|prototype")) {
            return null;
        }
        return switch (Objects.toString(column.getControlTypeCode(), "")) {
            case "ControlType_String", "ControlType_TextBox" -> Boolean.TRUE.equals(column.getIsFuzzySearchable()) ? "contains" : "eq";
            case "ControlType_Number" -> Boolean.TRUE.equals(column.getIsFuzzySearchable()) ? null : "number";
            case "ControlType_Date" -> "date";
            case "ControlType_DateTime" -> "datetime";
            case "ControlType_Select" -> Boolean.TRUE.equals(column.getIsFuzzySearchable()) ? null : "eq";
            default -> null;
        };
    }

    static List<Option> staticSelectOptions(ObjectMapper mapper, String dataSource) {
        if (dataSource == null) return null;
        String trimmed = dataSource.trim();
        if (!trimmed.startsWith("[")) return null;
        try {
            JsonNode node = mapper.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(trimmed);
            if (node == null || !node.isArray() || node.size() < 1 || node.size() > 50) return null;
            List<Option> options = new ArrayList<>();
            Set<String> values = new HashSet<>();
            for (JsonNode item : node) {
                if (item == null || !item.isObject()) return null;
                JsonNode valueNode = item.get("value");
                JsonNode labelNode = item.get("label");
                if (valueNode == null || labelNode == null || !valueNode.isTextual() || !labelNode.isTextual()) return null;
                String value = valueNode.asText();
                String label = labelNode.asText();
                if (!safeEnumText(value) || !safeEnumText(label) || !values.add(value)) return null;
                options.add(new Option(value, label));
            }
            return List.copyOf(options);
        } catch (IOException ex) {
            return null;
        }
    }

    private static boolean safeEnumText(String text) {
        return text != null && !text.isBlank() && text.length() <= 200
                && !text.startsWith("Fuzzy:") && !text.startsWith("IN:")
                && text.chars().noneMatch(Character::isISOControl);
    }

    static FilterResponse validate(FilterResponse response, Map<String, Field> fields) {
        if (response == null || response.filters() == null || response.filters().isEmpty()) {
            throw new BusinessException("无法完整表达这些条件，请使用授权字段和支持的匹配方式");
        }
        Set<String> used = new HashSet<>();
        for (var c : response.filters()) {
            var field = c == null || c.field() == null ? null : fields.get(c.field());
            if (field == null || !used.add(c.field()) || !field.operator().equals(c.operator()) || !validValue(c)
                    || !allowedEnumValue(field, c.value())) {
                throw new BusinessException("条件超出授权范围或格式有误，请重新描述");
            }
        }
        return response;
    }

    private static boolean allowedEnumValue(Field field, String value) {
        return field.options().isEmpty() || field.options().stream().anyMatch(option -> option.value().equals(value));
    }

    private static boolean validValue(Condition c) {
        String value = c.value();
        if (value == null || value.isBlank() || value.length() > 200 || value.startsWith("Fuzzy:")
                || value.startsWith("IN:") || value.chars().anyMatch(Character::isISOControl)) return false;
        if (c.operator().equals("date") || c.operator().equals("datetime")) {
            if (c.end() == null || c.end().length() > 19 || value.compareTo(c.end()) > 0) return false;
            try {
                for (String part : List.of(value, c.end())) {
                    if (c.operator().equals("date")) {
                        if (part.length() != 10) return false;
                        LocalDate.parse(part);
                    } else {
                        if (!part.matches("[0-9-]{10} [0-9:]{8}")) return false;
                        LocalDateTime.parse(part.replace(' ', 'T'));
                    }
                }
                return true;
            } catch (DateTimeParseException e) {
                return false;
            }
        }
        if (c.end() != null) return false;
        return switch (c.operator()) {
            case "number" -> value.matches("-?[0-9]{1,12}(\\.[0-9]{1,6})?");
            case "contains" -> !value.contains("%") && !value.contains("_") && !value.contains("\\");
            case "eq" -> true;
            default -> false;
        };
    }
}
