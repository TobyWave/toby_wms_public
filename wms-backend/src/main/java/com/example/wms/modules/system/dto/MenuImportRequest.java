package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 菜单导入请求
 */
@Data
public class MenuImportRequest {
    private String revision;
    private boolean previewOnly;


    /**
     * 导入模式：create=新建, overwrite=覆盖
     */
    @NotBlank(message = "导入模式不能为空")
    private String mode;

    /**
     * 菜单ID（覆盖模式必填）
     */
    private Long menuId;

    /**
     * 父菜单ID（新建模式可选）
     */
    private Long parentId;

    /**
     * 导入的配置数据
     */
    @NotNull(message = "配置数据不能为空")
    private MenuExportData config;
}
