package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 菜单更新请求DTO
 */
@Data
public class MenuUpdateRequest {

    @NotNull(message = "菜单ID不能为空")
    private Long id;
    private String revision;

    @NotBlank(message = "页面名称不能为空")
    private String pageName;
    private String menuCode;

    private String icon;

    @NotBlank(message = "类型编码不能为空")
    private String typeCode;

    private String menuPositionCode;

    private Integer sortNumber;

    private Long parentId;

    private String url;

    private String linkType;

    private String sqlText;

    private String configJson;

    private String tableName;

    private String pageType;

    private Integer enableCheckbox;

    private Integer status;

    private String remark;

    /**
     * 国际化配置（JSON格式）
     */
    private String i18nJson;

    /**
     * 变更说明（用于归档记录）
     */
    private String changeDescription;

}
