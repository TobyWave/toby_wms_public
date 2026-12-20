package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import com.example.wms.modules.system.dto.config.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.DynamicQueryRequest;
import com.example.wms.modules.system.dto.DynamicDmlCommand;
import com.example.wms.utils.SqlSafetyValidator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
final class ConfiguredButtonExecutor {
    private final LowCodeAccessService lowCodeAccessService;
    private final ProcedureExecutor procedureExecutor;
    private final DynamicDmlExecutor dynamicDmlExecutor;
    private final ObjectMapper objectMapper;

    IPage<Map<String, Object>> execute(SysMenu menu, MenuConfigDO config, DynamicQueryRequest request, String username) {
        ButtonConfigDO button = lowCodeAccessService.requireButton(
                menu, request.getButtonCode(), request.getParentButtonCode(), request.getDetailTableIndex());
        return executeAuthorized(menu, config, request, username, button);
    }

    IPage<Map<String, Object>> executeAuthorized(SysMenu menu, MenuConfigDO config, DynamicQueryRequest request,
                                                 String username, ButtonConfigDO button) {
        var audit = com.example.wms.aspect.OperationAudit.current();
        List<ColumnConfigDO> scopeColumns = lowCodeAccessService.columnsForScope(
                config, request.getParentButtonCode(), request.getDetailTableIndex());
        if (audit != null) {
            String scope = menu.getPageName();
            if (request.getDetailTableIndex() != null) {
                var detail = lowCodeAccessService.detailTableForScope(config, request.getParentButtonCode(), request.getDetailTableIndex());
                audit.target(detail.getTableLabel());
            }
            com.example.wms.aspect.OperationAudit.recordButton(scope, button, actionOf(button));
            collectAuditExclusions(audit, scopeColumns, button);
        }
        if ("procedure".equalsIgnoreCase(button.getButtonConfigType())) {
            if (audit != null) audit.unavailable();
            if (!StringUtils.hasText(button.getProcedureName())) {
                throw new BusinessException("存储过程名称不能为空");
            }
            Map<String, Object> context = new java.util.HashMap<>();
            if (request.getParams() != null) {
                context.putAll(request.getParams());
            }
            context.put("_currentUsername", username);
            context.put("_emptyString", "");
            if (StringUtils.hasText(button.getProcedureBatchField())) {
                return procedureExecutor.executeBatch(button.getProcedureName(),
                        parseProcedureParams(button.getProcedureParams()), context,
                        button.getProcedureBatchField(), button.getProcedureReturnType(), menu.getId());
            }
            return procedureExecutor.executeProcedure(
                    button.getProcedureName(),
                    parseProcedureParams(button.getProcedureParams()),
                    null,
                    context,
                    StringUtils.hasText(button.getProcedureReturnType()) ? button.getProcedureReturnType() : "resultSet",
                    menu.getId());
        }
        String sql = lowCodeAccessService.resolveSql(button);
        List<String> statements = SqlSafetyValidator.splitStatements(sql);
        SqlSafetyValidator.assertButtonScript(statements);
        DynamicDmlCommand command = new DynamicDmlCommand();
        command.setMenuId(menu.getId());
        command.setStatements(statements);
        Map<String, Object> params = new java.util.HashMap<>();
        if (request.getParams() != null) params.putAll(request.getParams());
        params.put("_currentUsername", username);
        var attributes = org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        if (attributes instanceof org.springframework.web.context.request.ServletRequestAttributes servlet) {
            params.put("_currentIp", servlet.getRequest().getRemoteAddr());
        } else {
            params.remove("_currentIp");
        }
        command.setParams(params);
        command.setAction(actionOf(button));
        command.setColumns(scopeColumns);
        if (audit != null && StringUtils.hasText(button.getFormFields())) {
            try {
                var fields = objectMapper.readTree(button.getFormFields());
                for (var field : fields) {
                    String key = field.path("field").asText("");
                    if (key.isBlank()) continue;
                    boolean isPassword = "ControlType_Password".equals(field.path("controlTypeCode").asText());
                    if (isPassword) {
                        audit.excludeField(key);
                    }
                    if (field.path("isHidden").asBoolean() || isPassword) {
                        command.getAuditExcluded().add(key);
                    } else {
                        command.getAuditLabels().put(key, field.path("columnName").asText(key));
                    }
                }
            } catch (Exception ignored) {
                audit.unavailable();
            }
        }
        command.setCurrentUser(username);
        if (request.getDetailTableIndex() != null) {
            DetailTableConfigDO detail = lowCodeAccessService.detailTableForScope(
                    config, request.getParentButtonCode(), request.getDetailTableIndex());
            command.setDataMappings(detail.getDataMapping());
            command.setParentData(request.getParentData());
        }
        return dynamicDmlExecutor.execute(command);
    }

    private void collectAuditExclusions(com.example.wms.aspect.OperationAudit audit,
                                        List<ColumnConfigDO> columns, ButtonConfigDO button) {
        if (columns != null) {
            for (ColumnConfigDO column : columns) {
                if (column != null && StringUtils.hasText(column.getField())
                        && "ControlType_Password".equals(column.getControlTypeCode())) {
                    audit.excludeField(column.getField());
                }
            }
        }
        if (StringUtils.hasText(button.getFormFields())) {
            try {
                var fields = objectMapper.readTree(button.getFormFields());
                for (var field : fields) {
                    String key = field.path("field").asText("");
                    if (!key.isBlank() && "ControlType_Password".equals(field.path("controlTypeCode").asText())) {
                        audit.excludeField(key);
                    }
                }
            } catch (Exception ignored) {
                // 解析异常在执行阶段标记 unavailable
            }
        }
    }

    private String actionOf(ButtonConfigDO button) {
        String typeCode = button.getTypeCode();
        if ("ButtonType_AddButton".equals(typeCode)) {
            return "add";
        }
        if ("ButtonType_EditButton".equals(typeCode)) {
            return "edit";
        }
        if ("ButtonType_DeleteButton".equals(typeCode)) {
            return "delete";
        }
        if ("ButtonType_ExportButton".equals(typeCode)) {
            return "export";
        }
        return "custom";
    }

    /**
     * 解析存储过程参数配置JSON字符串
     * @param procedureParams JSON格式的参数配置字符串
     * @return 参数配置列表
     */
    private List<com.example.wms.modules.system.dto.config.ProcedureParamConfigDO> parseProcedureParams(String procedureParams) {
        if (!StringUtils.hasText(procedureParams)) {
            return null;
        }

        try {
            return objectMapper.readValue(procedureParams,
                new TypeReference<List<com.example.wms.modules.system.dto.config.ProcedureParamConfigDO>>() {});
        } catch (JsonProcessingException e) {
            log.error("解析存储过程参数配置失败", e);
            throw new BusinessException("存储过程参数配置格式错误");
        }
    }
}
