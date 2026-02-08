package com.example.wms.modules.system.dto;

import lombok.Data;

import java.util.List;

/**
 * 数据导出请求DTO
 */
@Data
public class DataExportRequest {

    /**
     * 菜单ID
     */
    private Long menuId;

    /**
     * 导出模式: current(当前页), selected(选中行), all(全部)
     */
    private String exportMode;

    /**
     * 选中行的主键值列表（用于selected模式）
     */
    private List<Long> selectedIds;

    /**
     * 是否包含从表数据
     */
    private Boolean includeDetailTables;

    /**
     * 导出SQL（可选，如果不提供则使用菜单配置的SQL）
     */
    private String exportSql;

    /**
     * 查询参数（用于构建查询条件）
     */
    private java.util.Map<String, Object> params;

    /**
     * 排序字段
     */
    private String sortField;

    /**
     * 排序规则: ASC/DESC
     */
    private String sortOrder;
}
