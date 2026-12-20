package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.example.wms.modules.system.dto.config.ButtonConfigDO;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import com.example.wms.modules.system.dto.config.ButtonPageConfigDO;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.util.StringUtils;

import java.util.List;

@lombok.RequiredArgsConstructor
final class MenuExportPlanner {
    private final LowCodeAccessService lowCodeAccessService;

    // 独立导出的字段可能只在按钮中定义，同一字段在不同报表也可以有不同列名。
    static String columnLabel(ColumnConfigDO column, JsonNode i18nRoot, Integer detailIndex) {
        String field = column.getField();
        String name = column.getColumnName();
        if (column.isExportOverride() && StringUtils.hasText(name) && !name.equals(field)) return name;
        JsonNode scope = i18nRoot;
        if (scope != null && detailIndex != null) {
            scope = scope.path("detailTables").path(detailIndex.toString());
        }
        JsonNode label = scope == null ? null : scope.path("columns").path(field).path("label");
        String chinese = label == null ? null : label.path("zh-CN").asText(null);
        if (StringUtils.hasText(chinese)) return chinese;
        if (StringUtils.hasText(name) && !name.equals(field)) return name;
        String english = label == null ? null : label.path("en-US").asText(null);
        return StringUtils.hasText(english) ? english : field;
    }

    List<DetailTableConfigDO> prepare(SysMenu menu, MenuConfigDO config, String code, String parent,
                                      Integer detail, Boolean includeDetails) {
        applyExportColumns(menu, config, code, parent, detail);
        List<DetailTableConfigDO> tables = resolveDetailTablesToExport(config, includeDetails, parent, detail);
        requireDetailTablesExportPermission(menu, tables, parent);
        return tables;
    }

    private List<DetailTableConfigDO> resolveDetailTablesToExport(MenuConfigDO config,
                                                                  Boolean includeDetailTables,
                                                                  String parentButtonCode,
                                                                  Integer detailTableIndex) {
        if (!Boolean.TRUE.equals(includeDetailTables) || detailTableIndex != null || config == null) {
            return List.of();
        }
        if (StringUtils.hasText(parentButtonCode)) {
            ButtonConfigDO parent = lowCodeAccessService.findDialogOwner(config, parentButtonCode);
            ButtonPageConfigDO page = parent.getPageConfig();
            if (page == null || page.getDetailTables() == null) {
                return List.of();
            }
            return page.getDetailTables();
        }
        return config.getDetailTables() == null ? List.of() : config.getDetailTables();
    }

    private void requireDetailTablesExportPermission(SysMenu menu,
                                                     List<DetailTableConfigDO> detailTablesToExport,
                                                     String parentButtonCode) {
        if (detailTablesToExport == null || detailTablesToExport.isEmpty()) {
            return;
        }
        for (int i = 0; i < detailTablesToExport.size(); i++) {
            if (detailTablesToExport.get(i) != null) {
                lowCodeAccessService.requireExportPermission(menu, null, parentButtonCode, i);
            }
        }
    }

    private void applyExportColumns(SysMenu menu, MenuConfigDO config, String code, String parent, Integer detail) {
        if (config == null || !StringUtils.hasText(code)) return;
        ButtonConfigDO button = lowCodeAccessService.requireButton(menu, code, parent, detail);
        ButtonPageConfigDO output = button.getPageConfig();
        if (output != null && output.getColumnList() != null && !output.getColumnList().isEmpty()) {
            config.setColumnList(output.getColumnList().stream().map(column -> {
                var copy = new ColumnConfigDO();
                org.springframework.beans.BeanUtils.copyProperties(column, copy);
                copy.setExportOverride(true);
                return copy;
            }).toList());
        } else if (detail != null || StringUtils.hasText(parent)) {
            config.setColumnList(lowCodeAccessService.columnsForScope(config, parent, detail));
        }
    }
}
