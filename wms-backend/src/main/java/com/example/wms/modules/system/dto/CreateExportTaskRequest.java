package com.example.wms.modules.system.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 创建导出任务请求
 */
@Data
public class CreateExportTaskRequest {

    /**
     * 任务名称
     */
    @NotBlank(message = "任务名称不能为空")
    private String taskName;

    /**
     * 菜单ID
     */
    private Long menuId;

    /**
     * 导出模式: current/selected/all
     */
    private String exportMode;

    /**
     * 选中行的主键值列表（用于selected模式）
     */
    private java.util.List<Long> selectedIds;

    /**
     * 是否包含从表数据
     */
    private Boolean includeDetailTables;

    /**
     * 导出SQL（可选）
     */
    private String exportSql;

    /**
     * 查询参数
     */
    private java.util.Map<String, Object> params;

    /**
     * 排序字段
     */
    private String sortField;

    /**
     * 排序规则
     */
    private String sortOrder;
}
